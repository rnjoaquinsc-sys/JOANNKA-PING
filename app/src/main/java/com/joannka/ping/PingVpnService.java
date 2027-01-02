package com.joannka.ping;
import android.content.*;import android.net.*;import android.os.*;
import org.json.*;
import java.io.*;import java.net.*;import java.nio.*;import java.util.*;import java.util.concurrent.*;
public class PingVpnService extends VpnService{
 ParcelFileDescriptor tun;Thread reader;volatile boolean running=false;
 ExecutorService pool=Executors.newCachedThreadPool();
 ExecutorService tcpPool=Executors.newSingleThreadExecutor();
 ExecutorService udpPool=Executors.newSingleThreadExecutor();
 ScheduledExecutorService sched=Executors.newSingleThreadScheduledExecutor();
 Map<String,DatagramSocket> sockets=new ConcurrentHashMap<>();
 Map<String,Conn> conns=new ConcurrentHashMap<>();
 Map<String,Long> upNext=new ConcurrentHashMap<>();
 Map<String,Long> downNext=new ConcurrentHashMap<>();
 int[] vals={0,0,60,60,25,25,1,1,0,0,0,0};
 String activeProto="ALL";
 Random rnd=new Random();
 long startAt=0;volatile boolean active=false;
 long nextUpAt=0,nextDownAt=0;
 int[][] sceneVals={
  {128,256,180,180,40,40,2,2,0,0,0,0},
  {0,0,60,60,25,25,1,1,0,0,0,0},
  {0,0,220,220,30,30,0,0,0,0,0,0},
  {0,0,120,120,70,70,3,3,0,0,0,0},
  {0,0,140,140,60,60,4,4,0,0,0,0},
  {0,0,150,150,90,90,6,6,300,2000,300,2000},
  {32,64,260,260,110,110,10,10,500,3000,500,3000},
  {64,128,90,90,35,35,1,1,0,0,0,0}};
 String[] sceneProtos={"ALL","UDP","UDP","UDP","UDP","UDP","ALL","UDP"};
 class Conn{
  Socket sock;OutputStream out;
  byte[] clientIp,dstIp;int clientPort,dstPort,ver;
  long clientSeq,serverSeq;volatile long clientAck=0;
  volatile int clientWindow=65535,windowScale=0;
  boolean connected=false,closed=false;
  long upBytes=0,downBytes=0;
  BlockingQueue<byte[]> queue=new LinkedBlockingQueue<>();
  TreeMap<Long,byte[]> pending=new TreeMap<>();
 }
 String ipStr(byte[] ip){
  return (ip[0]&0xFF)+"."+(ip[1]&0xFF)+"."+(ip[2]&0xFF)+"."+(ip[3]&0xFF);
 }
 synchronized void debug(String s){
  SharedPreferences sp=getSharedPreferences("float",MODE_PRIVATE);
  String log=sp.getString("debugLog","")+s+"\n";
  if(log.length()>6000)log=log.substring(log.length()-6000);
  sp.edit().putString("debugLog",log).apply();
 }
 void loadVals(){
  SharedPreferences sp=getSharedPreferences("float",MODE_PRIVATE);
  String custom=sp.getString("activeVals","");
  if(!custom.isEmpty()){
   String[] p=custom.split(",");int[] v=new int[12];
   for(int i=0;i<12&&i<p.length;i++)try{v[i]=Integer.parseInt(p[i].trim());}catch(Exception e){}
   vals=v;
   activeProto="ALL";
   try{
    JSONArray arr=new JSONArray(sp.getString("customScenes","[]"));
    for(int i=0;i<arr.length();i++){
     JSONObject o=arr.getJSONObject(i);
     JSONArray a=o.optJSONArray("vals");
     if(a!=null){
      StringBuilder sb=new StringBuilder();
      for(int j=0;j<12;j++){if(j>0)sb.append(",");sb.append(j<a.length()?a.optInt(j):0);}
      if(sb.toString().equals(custom)){activeProto=o.optString("protocol","ALL");break;}
     }
    }
   }catch(Exception e){}
  }else{
   int sel=sp.getInt("selectedScene",0);
   if(sel>=0&&sel<sceneVals.length){
    vals=sceneVals[sel].clone();
    activeProto=sceneProtos[sel];
   }
  }
 }
 boolean matchProto(String proto){
  return activeProto.equals("ALL")||activeProto.equalsIgnoreCase(proto);
 }
 long delayMs(boolean up){
  if(!active)return 0;
  int lat=up?vals[2]:vals[3];int jit=up?vals[4]:vals[5];
  long d=lat+(jit>0?rnd.nextInt(jit*2+1)-jit:0);
  return Math.max(0,d);
 }
 boolean lost(boolean up){
  if(!active)return false;
  int dropMs=up?vals[8]:vals[10];
  int relMs=up?vals[9]:vals[11];
  if(dropMs>0){
   if(relMs<=0)return true;
   long cycle=(long)dropMs+relMs;
   long t=(System.currentTimeMillis()-startAt)%cycle;
   if(t<dropMs)return true;
  }
  int pct=up?vals[6]:vals[7];
  return pct>0&&rnd.nextInt(100)<pct;
 }
 synchronized long throttle(boolean up,int bytes){
  if(!active)return 0;
  int kbps=up?vals[0]:vals[1];
  if(kbps<=0)return 0;
  long now=System.currentTimeMillis();
  long slot=(long)bytes*8/kbps;
  if(up){long at=Math.max(now,nextUpAt);nextUpAt=at+slot;return at-now;}
  long at=Math.max(now,nextDownAt);nextDownAt=at+slot;return at-now;
 }
 boolean bypassUdp(int serverPort){
  return serverPort==53||serverPort==443;
 }
 long orderedAt(Map<String,Long> map,String key,long wait){
  long now=System.currentTimeMillis();
  synchronized(map){
   long prev=map.containsKey(key)?map.get(key):0;
   long at=Math.max(now+wait,prev);
   map.put(key,at);
   return at-now;
  }
 }
 public int onStartCommand(Intent intent,int flags,int startId){
  if(intent!=null&&intent.getBooleanExtra("stop",false)){stopVpn();return START_NOT_STICKY;}
  if(intent!=null&&intent.getBooleanExtra("snapshot",false)){
   debug("--- OPEN ---");
   for(Conn c:conns.values())
    debug("OPEN "+ipStr(c.dstIp)+":"+c.dstPort
     +" up="+c.upBytes+" down="+c.downBytes
     +" sinAck="+(c.serverSeq-c.clientAck));
   debug("UDP sockets="+sockets.size());
   return running?START_STICKY:START_NOT_STICKY;}
  if(intent!=null&&intent.getBooleanExtra("reload",false)){
   if(running)loadVals();
   return running?START_STICKY:START_NOT_STICKY;}
  boolean wantActive=intent!=null&&intent.getBooleanExtra("active",false);
  if(intent!=null&&intent.hasExtra("active")&&running){
   active=wantActive;
   nextUpAt=0;nextDownAt=0;
   upNext.clear();downNext.clear();
   if(active){loadVals();startAt=System.currentTimeMillis();}
   return START_STICKY;}
  if(running){loadVals();return START_STICKY;}
  if(intent!=null&&intent.hasExtra("active")&&!wantActive&&!running
   &&!intent.getBooleanExtra("startVpn",false))return START_NOT_STICKY;
  active=wantActive;
  loadVals();startAt=System.currentTimeMillis();nextUpAt=0;nextDownAt=0;
  upNext.clear();downNext.clear();
  getSharedPreferences("float",MODE_PRIVATE).edit()
   .putString("debugLog","").apply();
  Builder b=new Builder();
  b.setSession("JOANNKA PING");
  b.addAddress("10.0.0.2",32);
  b.addDnsServer("8.8.8.8");
  b.addRoute("0.0.0.0",0);
  try{
   b.addAddress("fd00:1::2",128);
   b.addRoute("::",0);
  }catch(Exception e){}
  b.setMtu(1280);
  b.setBlocking(true);
  String game=getSharedPreferences("float",MODE_PRIVATE)
   .getString("gamePackage","");
  boolean onlyGame=false;
  try{
   if(!game.isEmpty()&&!game.equals(getPackageName())){
    b.addAllowedApplication(game);onlyGame=true;
   }
  }catch(Exception e){}
  if(!onlyGame)
   try{b.addDisallowedApplication(getPackageName());}catch(Exception e){}
  debug("VPN game="+game+" only="+onlyGame);
  tun=b.establish();
  if(tun==null){debug("VPN establish NULL");return START_NOT_STICKY;}
  running=true;
  reader=new Thread(this::readLoop);reader.start();
  return START_STICKY;
 }
 void stopVpn(){
  running=false;active=false;
  for(DatagramSocket s:sockets.values())s.close();
  sockets.clear();upNext.clear();downNext.clear();
  for(Conn c:conns.values()){c.closed=true;try{if(c.sock!=null)c.sock.close();}catch(Exception e){}}
  conns.clear();
  try{if(tun!=null)tun.close();}catch(Exception e){}
  tun=null;stopSelf();
 }
 int protoOf(byte[] p){
  if(p.length<20)return 0;
  int ver=(p[0]>>4)&0xF;
  if(ver==4)return p[9]&0xFF;
  return 0;
 }
 void readLoop(){
  ParcelFileDescriptor t=tun;if(t==null)return;
  FileInputStream in=new FileInputStream(t.getFileDescriptor());
  byte[] buf=new byte[32767];
  while(running){
   try{
    int len=in.read(buf);
    if(len<=0)continue;
    byte[] packet=Arrays.copyOf(buf,len);
    int proto=protoOf(packet);
    if(proto==6)tcpPool.execute(()->handle(packet));
    else if(proto==17)udpPool.execute(()->handle(packet));
    else pool.execute(()->handle(packet));
   }catch(Exception e){break;}
  }
 }
  void rejectV6(byte[] p){
  if(p.length<40)return;
  int next=p[6]&0xFF;
  if(next==58)return;
  byte[] src=Arrays.copyOfRange(p,8,24);
  byte[] dst=Arrays.copyOfRange(p,24,40);
  int orig=Math.min(p.length,48);
  int icmpLen=8+orig;
  ByteBuffer bb=ByteBuffer.allocate(40+icmpLen);
  bb.put((byte)0x60);bb.put((byte)0);bb.putShort((short)0);
  bb.putShort((short)icmpLen);
  bb.put((byte)58);bb.put((byte)64);
  bb.put(dst);bb.put(src);
  bb.put((byte)1);bb.put((byte)0);bb.putShort((short)0);
  bb.putInt(0);
  bb.put(p,0,orig);
  byte[] packet=bb.array();
  ByteBuffer pseudo=ByteBuffer.allocate(40+icmpLen);
  pseudo.put(dst);pseudo.put(src);
  pseudo.putInt(icmpLen);
  pseudo.put((byte)0);pseudo.put((byte)0);pseudo.put((byte)0);pseudo.put((byte)58);
  pseudo.put(packet,40,icmpLen);
  int cs=checksum(pseudo.array(),0,pseudo.array().length);
  packet[42]=(byte)(cs>>8);packet[43]=(byte)cs;
  writeTun(packet);
 }
 void handle(byte[] p){
  if(p.length<20)return;
  int ver=(p[0]>>4)&0xF;
  if(ver==6){rejectV6(p);return;}
  if(ver!=4)return;
  int off=(p[0]&0xF)*4;int protocol=p[9]&0xFF;
  byte[] srcIp=Arrays.copyOfRange(p,12,16);
  byte[] dstIp=Arrays.copyOfRange(p,16,20);
  int total=((p[2]&0xFF)<<8)|(p[3]&0xFF);
  if(total>0&&total<p.length)p=Arrays.copyOf(p,total);
  if(p.length<off)return;
  if(protocol==17)handleUdp(p,off,srcIp,dstIp,ver);
  else if(protocol==6)handleTcp(p,off,srcIp,dstIp,ver);
  else if(protocol==1)handleIcmp(p,off,srcIp,dstIp,ver);
 }
 void handleIcmp(byte[] p,int off,byte[] srcIp,byte[] dstIp,int ver){
  if(p.length<off+8)return;
  if((p[off]&0xFF)!=8)return;
  boolean apply=matchProto("ICMP");
  if(apply&&lost(true))return;
  byte[] seg=Arrays.copyOfRange(p,off,p.length);
  seg[0]=0;seg[2]=0;seg[3]=0;
  int cs=checksum(seg,0,seg.length);
  seg[2]=(byte)(cs>>8);seg[3]=(byte)cs;
  byte[] outPkt=buildIp(dstIp,srcIp,1,seg,ver);
  if(!apply||!active){writeTun(outPkt);return;}
  long delay=delayMs(true)+delayMs(false);
  final boolean wasActive=active;
  sched.schedule(()->{
   if(running&&(!wasActive||active))writeTun(outPkt);
  },delay,TimeUnit.MILLISECONDS);
 }
 byte[] normalizeIp(byte[] ip,int ver){
  if(ip.length==16)return Arrays.copyOfRange(ip,12,16);
  return ip;
 }
 void handleUdp(byte[] p,int ihl,byte[] srcIp,byte[] dstIp,int ver){
  if(p.length<ihl+8)return;
  int srcPort=((p[ihl]&0xFF)<<8)|(p[ihl+1]&0xFF);
  int dstPort=((p[ihl+2]&0xFF)<<8)|(p[ihl+3]&0xFF);
  byte[] data=Arrays.copyOfRange(p,ihl+8,p.length);
  String key=srcPort+"-"+Arrays.toString(dstIp)+"-"+dstPort;
  try{
   DatagramSocket sock=sockets.get(key);
   if(sock==null||sock.isClosed()){
    sock=new DatagramSocket();
    try{sock.setReceiveBufferSize(1024*1024);}catch(Exception e){}
    try{sock.setSendBufferSize(1024*1024);}catch(Exception e){}
    protect(sock);
    sockets.put(key,sock);
    debug("UDP "+ipStr(dstIp)+":"+dstPort);
    final DatagramSocket fs=sock;
    final byte[] cip=srcIp.clone(),dip=dstIp.clone();
    pool.execute(()->receiveLoop(fs,cip,srcPort,dip,dstPort,key,ver));
   }
   boolean bypass=bypassUdp(dstPort)||!matchProto("UDP");
   if(!bypass&&lost(true))return;
   long wait=bypass?0:delayMs(true)+throttle(true,data.length);
   long delay=orderedAt(upNext,key,wait);
   final DatagramSocket fs=sock;
   final byte[] fd=data,fdst=dstIp.clone();
   final boolean wasActive=active;
   sched.schedule(()->{
    try{
     if(running&&!fs.isClosed()&&(!wasActive||active))
      fs.send(new DatagramPacket(fd,fd.length,InetAddress.getByAddress(fdst),dstPort));
    }catch(Exception e){}
   },delay,TimeUnit.MILLISECONDS);
  }catch(Exception e){}
 }
 void receiveLoop(DatagramSocket sock,byte[] clientIp,int clientPort,
  byte[] dstIp,int dstPort,String key,int ver){
  byte[] buf=new byte[32767];
  while(running&&!sock.isClosed()){
   try{
    DatagramPacket dp=new DatagramPacket(buf,buf.length);
    sock.receive(dp);
    boolean bypass=bypassUdp(dstPort)||!matchProto("UDP");
    if(!bypass&&lost(false))continue;
    byte[] data=Arrays.copyOf(dp.getData(),dp.getLength());
    byte[] fromIp=normalizeIp(dp.getAddress().getAddress(),ver);
    int fromPort=dp.getPort();
    long wait=bypass?0:delayMs(false)+throttle(false,data.length);
    long delay=orderedAt(downNext,key,wait);
    final boolean wasActive=active;
    sched.schedule(()->{
     if(running&&(!wasActive||active))
      writeTun(buildUdp(fromIp,clientIp,fromPort,clientPort,data,ver));
    },delay,TimeUnit.MILLISECONDS);
   }catch(Exception e){break;}
  }
  sockets.remove(key,sock);
 }
  int parseWindowScale(byte[] p,int ihl,int dataOff){
  int i=ihl+20,end=ihl+dataOff;
  while(i<end){
   int kind=p[i]&0xFF;
   if(kind==0)break;
   if(kind==1){i++;continue;}
   if(i+1>=end)break;
   int len=p[i+1]&0xFF;
   if(len<2)break;
   if(kind==3&&len==3&&i+2<end)return Math.min(14,p[i+2]&0xFF);
   i+=len;
  }
  return 0;
 }
 void handleTcp(byte[] p,int ihl,byte[] srcIp,byte[] dstIp,int ver){
  if(p.length<ihl+20)return;
  int srcPort=((p[ihl]&0xFF)<<8)|(p[ihl+1]&0xFF);
  int dstPort=((p[ihl+2]&0xFF)<<8)|(p[ihl+3]&0xFF);
  long seq=ByteBuffer.wrap(p,ihl+4,4).getInt()&0xFFFFFFFFL;
  long ackNum=ByteBuffer.wrap(p,ihl+8,4).getInt()&0xFFFFFFFFL;
  int dataOff=((p[ihl+12]>>4)&0xF)*4;
  int flags=p[ihl+13]&0xFF;
  int window=((p[ihl+14]&0xFF)<<8)|(p[ihl+15]&0xFF);
  int payloadOff=ihl+dataOff;
  int payloadLen=p.length-payloadOff;
  if(payloadLen<0)return;
  byte[] payload=Arrays.copyOfRange(p,payloadOff,p.length);
  String key=Arrays.toString(srcIp)+":"+srcPort+"->"+Arrays.toString(dstIp)+":"+dstPort;
  boolean syn=(flags&0x02)!=0,ack=(flags&0x10)!=0;
  boolean fin=(flags&0x01)!=0,rst=(flags&0x04)!=0;
  if(rst){
   Conn c=conns.remove(key);
   if(c!=null){c.closed=true;try{if(c.sock!=null)c.sock.close();}catch(Exception e){}}
   return;
  }
  if(syn&&!ack){
   Conn old=conns.get(key);
   if(old!=null&&old.clientSeq==seq+1){
    writeTun(buildTcp(dstIp,srcIp,dstPort,srcPort,old.serverSeq-1,old.clientSeq,0x12,new byte[0],ver));
    return;
   }
   if(old!=null){conns.remove(key);old.closed=true;try{if(old.sock!=null)old.sock.close();}catch(Exception e){}}
   Conn c=new Conn();
   c.clientIp=srcIp;c.dstIp=dstIp;c.clientPort=srcPort;c.dstPort=dstPort;c.ver=ver;
   c.clientWindow=window;
   c.windowScale=parseWindowScale(p,ihl,dataOff);
   c.clientSeq=seq+1;
   if(payloadLen>0){c.queue.offer(payload);c.clientSeq+=payloadLen;}
   c.serverSeq=rnd.nextInt(100000000);
   c.clientAck=c.serverSeq+1;
   conns.put(key,c);
   debug("TCP "+ipStr(dstIp)+":"+dstPort);
   long isn=c.serverSeq;c.serverSeq=isn+1;
   writeTun(buildTcp(dstIp,srcIp,dstPort,srcPort,isn,c.clientSeq,0x12,new byte[0],ver));
   pool.execute(()->{
    try{
     Socket s=new Socket();protect(s);
     s.connect(new InetSocketAddress(InetAddress.getByAddress(dstIp),dstPort),10000);
     s.setTcpNoDelay(true);
     c.sock=s;c.out=s.getOutputStream();c.connected=true;
     pool.execute(()->tcpSend(c));
     tcpReceive(c,key);
    }catch(Exception e){
     debug("TCP FAIL "+ipStr(dstIp)+":"+dstPort+" "+e);
     conns.remove(key,c);
     writeTun(buildTcp(dstIp,srcIp,dstPort,srcPort,c.serverSeq,c.clientSeq,0x14,new byte[0],ver));
    }
   });
   return;
  }
  Conn c=conns.get(key);
  if(c==null)return;
  c.clientWindow=window;
  if(ack&&ackNum>c.clientAck)c.clientAck=ackNum;
  if(payloadLen>0){
   boolean applyTcp=matchProto("TCP");
   if(applyTcp&&lost(true))return;
   synchronized(c){
    if(seq+payloadLen>c.clientSeq){
     int skip=(int)Math.max(0,c.clientSeq-seq);
     if(skip<payloadLen)
      c.pending.put(seq+skip,Arrays.copyOfRange(payload,skip,payloadLen));
     while(!c.pending.isEmpty()&&c.pending.firstKey()<=c.clientSeq){
      long s=c.pending.firstKey();
      byte[] d=c.pending.remove(s);
      if(s+d.length<=c.clientSeq)continue;
      int cut=(int)(c.clientSeq-s);
      if(cut>0)d=Arrays.copyOfRange(d,cut,d.length);
      c.clientSeq+=d.length;
      c.queue.offer(d);
     }
    }
   }
   writeTun(buildTcp(dstIp,srcIp,dstPort,srcPort,c.serverSeq,c.clientSeq,0x10,new byte[0],ver));
  }
  if(fin){
   c.clientSeq=Math.max(c.clientSeq,seq+payloadLen+1);
   writeTun(buildTcp(dstIp,srcIp,dstPort,srcPort,c.serverSeq,c.clientSeq,0x11,new byte[0],ver));
   c.serverSeq++;
   c.queue.offer(new byte[0]);
  }
 }
 void tcpSend(Conn c){
  try{
   while(running&&!c.closed){
    byte[] data=c.queue.take();
    if(data.length==0){try{c.sock.shutdownOutput();}catch(Exception e){}break;}
    if(active&&matchProto("TCP")){
     long wait=delayMs(true)+throttle(true,data.length);
     if(wait>0)Thread.sleep(wait);
    }
    c.out.write(data);c.out.flush();c.upBytes+=data.length;
   }
  }catch(Exception e){}
 }
 void tcpReceive(Conn c,String key){
  byte[] buf=new byte[8192];
  try{
   InputStream in=c.sock.getInputStream();
   int n;
   while(running&&!c.closed&&(n=in.read(buf))>0){
    boolean applyTcp=matchProto("TCP");
    if(applyTcp&&lost(false))continue;
    if(active&&applyTcp){
     long wait=delayMs(false)+throttle(false,n);
     if(wait>0)Thread.sleep(wait);
    }
    c.downBytes+=n;
    byte[] data=Arrays.copyOf(buf,n);
    int off=0;
    while(off<data.length){
     int chunk=Math.min(1000,data.length-off);
     long limit=System.currentTimeMillis()+15000;
     while(running&&!c.closed&&System.currentTimeMillis()<limit){
      long effWin=(long)c.clientWindow<<c.windowScale;
      long unacked=c.serverSeq-c.clientAck;
      if(unacked+chunk<=Math.max(1000,effWin))break;
      Thread.sleep(5);
     }
     byte[] part=Arrays.copyOfRange(data,off,off+chunk);
     long s;
     synchronized(c){s=c.serverSeq;c.serverSeq+=chunk;}
     writeTun(buildTcp(c.dstIp,c.clientIp,c.dstPort,c.clientPort,s,c.clientSeq,0x18,part,c.ver));
     off+=chunk;
    }
   }
  }catch(Exception e){}
  debug("TCP END "+ipStr(c.dstIp)+":"+c.dstPort
   +" up="+c.upBytes+" down="+c.downBytes);
  if(!c.closed){
   long s;
   synchronized(c){s=c.serverSeq;c.serverSeq++;}
   writeTun(buildTcp(c.dstIp,c.clientIp,c.dstPort,c.clientPort,s,c.clientSeq,0x11,new byte[0],c.ver));
  }
  conns.remove(key,c);
  try{if(c.sock!=null)c.sock.close();}catch(Exception e){}
 }
  synchronized void writeTun(byte[] packet){
  try{
   ParcelFileDescriptor t=tun;
   if(!running||t==null)return;
   new FileOutputStream(t.getFileDescriptor()).write(packet);
  }catch(Exception e){}
 }
 byte[] buildIp(byte[] src,byte[] dst,int protocol,byte[] payload,int ver){
  int total=20+payload.length;
  ByteBuffer bb=ByteBuffer.allocate(total);
  bb.put((byte)0x45);bb.put((byte)0);
  bb.putShort((short)total);
  bb.putShort((short)rnd.nextInt(65535));
  bb.putShort((short)0x4000);
  bb.put((byte)64);bb.put((byte)protocol);
  bb.putShort((short)0);
  bb.put(src);bb.put(dst);bb.put(payload);
  byte[] packet=bb.array();
  int cs=checksum(packet,0,20);
  packet[10]=(byte)(cs>>8);packet[11]=(byte)cs;
  return packet;
 }
 byte[] buildUdp(byte[] src,byte[] dst,int srcPort,int dstPort,byte[] data,int ver){
  ByteBuffer bb=ByteBuffer.allocate(8+data.length);
  bb.putShort((short)srcPort);bb.putShort((short)dstPort);
  bb.putShort((short)(8+data.length));bb.putShort((short)0);
  bb.put(data);
  return buildIp(src,dst,17,bb.array(),ver);
 }
 byte[] buildTcp(byte[] src,byte[] dst,int srcPort,int dstPort,
  long seq,long ack,int flags,byte[] data,int ver){
  boolean syn=(flags&0x02)!=0;
  int head=syn?24:20;
  ByteBuffer bb=ByteBuffer.allocate(head+data.length);
  bb.putShort((short)srcPort);bb.putShort((short)dstPort);
  bb.putInt((int)seq);bb.putInt((int)ack);
  bb.put((byte)(syn?0x60:0x50));bb.put((byte)flags);
  bb.putShort((short)65535);
  bb.putShort((short)0);bb.putShort((short)0);
  if(syn){bb.put((byte)2);bb.put((byte)4);bb.putShort((short)1000);}
  bb.put(data);
  byte[] seg=bb.array();
  int cs=pseudoChecksum(src,dst,6,seg,ver);
  seg[16]=(byte)(cs>>8);seg[17]=(byte)cs;
  return buildIp(src,dst,6,seg,ver);
 }
 int pseudoChecksum(byte[] src,byte[] dst,int protocol,byte[] seg,int ver){
  ByteBuffer bb=ByteBuffer.allocate(12+seg.length+(seg.length%2));
  bb.put(src);bb.put(dst);
  bb.put((byte)0);bb.put((byte)protocol);
  bb.putShort((short)seg.length);
  bb.put(seg);
  return checksum(bb.array(),0,bb.array().length);
 }
 int checksum(byte[] data,int off,int len){
  long sum=0;
  for(int i=0;i<len;i+=2){
   int word=((data[off+i]&0xFF)<<8)+(i+1<len?(data[off+i+1]&0xFF):0);
   sum+=word;
  }
  while((sum>>16)>0)sum=(sum&0xFFFF)+(sum>>16);
  return (int)(~sum&0xFFFF);
 }
 public void onDestroy(){stopVpn();super.onDestroy();}
 public void onRevoke(){stopVpn();super.onRevoke();}
}
