package com.joannka.ping;
import android.content.*;import android.net.*;import android.os.*;
import java.io.*;import java.net.*;import java.nio.*;import java.util.*;import java.util.concurrent.*;
public class PingVpnService extends VpnService{
 ParcelFileDescriptor tun;Thread reader;volatile boolean running=false;
 ExecutorService pool=Executors.newCachedThreadPool();
 ExecutorService tcpPool=Executors.newSingleThreadExecutor();
 Map<String,DatagramSocket> sockets=new ConcurrentHashMap<>();
 Map<String,Conn> conns=new ConcurrentHashMap<>();
 int[] vals={0,0,60,60,25,25,1,1,0,0,0,0};
 Random rnd=new Random();
 long startAt=0;volatile boolean active=false;
 long nextUpAt=0,nextDownAt=0;
 int[][] sceneVals={
  {128,256,180,180,40,40,2,2,0,0,0,0},
  {0,0,60,60,25,25,1,1,0,0,0,0},
  {0,0,220,220,30,30,0,0,0,0,0,0},
  {0,0,120,120,70,70,3,3,0,0,0,0},
  {0,0,150,150,90,90,6,6,300,2000,300,2000},
  {64,128,90,90,35,35,1,1,0,0,0,0},
  {32,64,260,260,110,110,10,10,500,3000,500,3000},
  {0,0,140,140,60,60,4,4,0,0,0,0}};
 class Conn{
  Socket sock;OutputStream out;
  byte[] clientIp,dstIp;int clientPort,dstPort,ver;
  long clientSeq,serverSeq;volatile long clientAck=0;
  boolean connected=false,closed=false;
  BlockingQueue<byte[]> queue=new LinkedBlockingQueue<>();
 }
 void loadVals(){
  SharedPreferences sp=getSharedPreferences("float",MODE_PRIVATE);
  String custom=sp.getString("activeVals","");
  if(!custom.isEmpty()){
   String[] p=custom.split(",");int[] v=new int[12];
   for(int i=0;i<12&&i<p.length;i++)try{v[i]=Integer.parseInt(p[i].trim());}catch(Exception e){}
   vals=v;
  }else{
   int sel=sp.getInt("selectedScene",0);
   if(sel>=0&&sel<sceneVals.length)vals=sceneVals[sel].clone();
  }
 }
 long spikeExtra(boolean up){
  int spikeMs=up?vals[8]:vals[10];int every=up?vals[9]:vals[11];
  if(spikeMs<=0||every<=0)return 0;
  long t=(System.currentTimeMillis()-startAt)%every;
  return t<spikeMs?spikeMs:0;
 }
 long delayMs(boolean up){
  if(!active)return 0;
  int lat=up?vals[2]:vals[3];int jit=up?vals[4]:vals[5];
  long d=lat+(jit>0?rnd.nextInt(jit*2+1)-jit:0)+spikeExtra(up);
  return Math.max(0,d);
 }
 boolean lost(boolean up){
  if(!active)return false;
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
 public int onStartCommand(Intent intent,int flags,int startId){
  if(intent!=null&&intent.getBooleanExtra("stop",false)){stopVpn();return START_NOT_STICKY;}
  if(intent!=null&&intent.getBooleanExtra("reload",false)){
   if(!running){stopSelf();return START_NOT_STICKY;}
   loadVals();return START_STICKY;}
  if(intent!=null&&intent.hasExtra("active")){
   if(!running){active=false;stopSelf();return START_NOT_STICKY;}
   active=intent.getBooleanExtra("active",false);
   if(active){loadVals();startAt=System.currentTimeMillis();nextUpAt=0;nextDownAt=0;}
   return START_STICKY;}
  if(running){loadVals();return START_STICKY;}
  active=false;
  loadVals();startAt=System.currentTimeMillis();nextUpAt=0;nextDownAt=0;
  Builder b=new Builder();
  b.setSession("JOANNKA PING");
  b.addAddress("10.8.0.2",32);
  b.addRoute("0.0.0.0",0);
  b.addAddress("fd00::2",128);
  b.addRoute("::",0);
  b.addDnsServer("8.8.8.8");
  b.addDnsServer("1.1.1.1");
  b.setMtu(1280);
  try{b.addDisallowedApplication(getPackageName());}catch(Exception e){}
  tun=b.establish();
  if(tun==null)return START_NOT_STICKY;
  running=true;
  reader=new Thread(this::readLoop);reader.start();
  return START_STICKY;
 }
 void stopVpn(){
  running=false;active=false;
  for(DatagramSocket s:sockets.values())s.close();
  sockets.clear();
  for(Conn c:conns.values()){c.closed=true;try{if(c.sock!=null)c.sock.close();}catch(Exception e){}}
  conns.clear();
  try{if(tun!=null)tun.close();}catch(Exception e){}
  tun=null;stopSelf();
 }
 int protoOf(byte[] p){
  if(p.length<20)return 0;
  int ver=(p[0]>>4)&0xF;
  if(ver==4)return p[9]&0xFF;
  if(ver==6&&p.length>=40)return p[6]&0xFF;
  return 0;
 }
 boolean isAckOnly(byte[] p){
  if(protoOf(p)!=6)return false;
  int ver=(p[0]>>4)&0xF;
  int off=ver==4?(p[0]&0xF)*4:40;
  if(p.length<off+20)return false;
  int dataOff=((p[off+12]>>4)&0xF)*4;
  int flags=p[off+13]&0xFF;
  return p.length<=off+dataOff&&(flags&0x07)==0;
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
    if(proto==6&&isAckOnly(packet))handle(packet);
    else if(proto==6)tcpPool.execute(()->handle(packet));
    else pool.execute(()->handle(packet));
   }catch(Exception e){break;}
  }
 }
 void handle(byte[] p){
  if(p.length<20)return;
  int ver=(p[0]>>4)&0xF;
  byte[] srcIp,dstIp;int off,protocol;
  if(ver==4){
   off=(p[0]&0xF)*4;protocol=p[9]&0xFF;
   srcIp=Arrays.copyOfRange(p,12,16);
   dstIp=Arrays.copyOfRange(p,16,20);
  }else if(ver==6&&p.length>=40){
   off=40;protocol=p[6]&0xFF;
   srcIp=Arrays.copyOfRange(p,8,24);
   dstIp=Arrays.copyOfRange(p,24,40);
  }else return;
  if(p.length<off)return;
  if(protocol==17)handleUdp(p,off,srcIp,dstIp,ver);
  else if(protocol==6)handleTcp(p,off,srcIp,dstIp,ver);
  else if(protocol==1||protocol==58)handleIcmp(p,off,srcIp,dstIp,ver,protocol);
 }
 void handleIcmp(byte[] p,int off,byte[] srcIp,byte[] dstIp,int ver,int protocol){
  if(p.length<off+8)return;
  int type=p[off]&0xFF;
  boolean echo=(ver==4&&type==8)||(ver==6&&type==128);
  if(!echo)return;
  if(lost(true)||lost(false))return;
  byte[] seg=Arrays.copyOfRange(p,off,p.length);
  seg[0]=(byte)(ver==4?0:129);
  seg[1]=0;seg[2]=0;seg[3]=0;
  int cs=ver==6?pseudoChecksum(dstIp,srcIp,58,seg,ver)
               :checksum(seg,0,seg.length);
  seg[2]=(byte)(cs>>8);seg[3]=(byte)cs;
  try{
   String ip=InetAddress.getByAddress(dstIp).getHostAddress();
   String cmd=ver==6?"/system/bin/ping6":"/system/bin/ping";
   Process proc=new ProcessBuilder(cmd,"-c","1","-W","2",ip)
    .redirectErrorStream(true).start();
   proc.getInputStream().close();
   if(proc.waitFor()!=0)return;
   long wait=delayMs(true)+delayMs(false);
   if(wait>0)Thread.sleep(wait);
   writeTun(buildIp(dstIp,srcIp,protocol,seg,ver));
  }catch(Exception e){}
 }
 byte[] normalizeIp(byte[] ip,int ver){
  if(ver==4&&ip.length==16)return Arrays.copyOfRange(ip,12,16);
  if(ver==6&&ip.length==4){
   byte[] out=new byte[16];
   out[10]=(byte)0xFF;out[11]=(byte)0xFF;
   System.arraycopy(ip,0,out,12,4);
   return out;
  }
  return ip;
 }
 void handleUdp(byte[] p,int ihl,byte[] srcIp,byte[] dstIp,int ver){
  if(p.length<ihl+8)return;
  int srcPort=((p[ihl]&0xFF)<<8)|(p[ihl+1]&0xFF);
  int dstPort=((p[ihl+2]&0xFF)<<8)|(p[ihl+3]&0xFF);
  int udpLen=((p[ihl+4]&0xFF)<<8)|(p[ihl+5]&0xFF);
  int dataLen=Math.min(udpLen-8,p.length-ihl-8);
  if(dataLen<0)return;
  byte[] data=Arrays.copyOfRange(p,ihl+8,ihl+8+dataLen);
  String key=Arrays.toString(srcIp)+":"+srcPort;
  try{
   DatagramSocket sock=sockets.get(key);
   if(sock==null||sock.isClosed()){
    synchronized(sockets){
     sock=sockets.get(key);
     if(sock==null||sock.isClosed()){
      sock=new DatagramSocket(null);
      sock.bind(new InetSocketAddress(
       InetAddress.getByName(ver==6?"::":"0.0.0.0"),0));
      protect(sock);
      sockets.put(key,sock);
      final DatagramSocket fs=sock;final byte[] cip=srcIp.clone();
      pool.execute(()->receiveLoop(fs,cip,srcPort,key,ver));
     }
    }
   }
   if(lost(true))return;
   long wait=delayMs(true)+throttle(true,data.length);
   if(wait>0)Thread.sleep(wait);
   if(!running)return;
   sock.send(new DatagramPacket(data,data.length,InetAddress.getByAddress(dstIp),dstPort));
  }catch(Exception e){}
 }
 void receiveLoop(DatagramSocket sock,byte[] clientIp,int clientPort,String key,int ver){
  byte[] buf=new byte[32767];
  while(running&&!sock.isClosed()){
   try{
    DatagramPacket dp=new DatagramPacket(buf,buf.length);
    sock.receive(dp);
    if(lost(false))continue;
    byte[] data=Arrays.copyOf(dp.getData(),dp.getLength());
    byte[] fromIp=normalizeIp(dp.getAddress().getAddress(),ver);
    int fromPort=dp.getPort();
    long wait=delayMs(false)+throttle(false,data.length);
    pool.execute(()->{
     try{
      if(wait>0)Thread.sleep(wait);
      writeTun(buildUdp(fromIp,clientIp,fromPort,clientPort,data,ver));
     }catch(Exception e){}
    });
   }catch(Exception e){break;}
  }
  sockets.remove(key,sock);
 }
 void handleTcp(byte[] p,int ihl,byte[] srcIp,byte[] dstIp,int ver){
  if(p.length<ihl+20)return;
  int srcPort=((p[ihl]&0xFF)<<8)|(p[ihl+1]&0xFF);
  int dstPort=((p[ihl+2]&0xFF)<<8)|(p[ihl+3]&0xFF);
  long seq=ByteBuffer.wrap(p,ihl+4,4).getInt()&0xFFFFFFFFL;
  long ackNum=ByteBuffer.wrap(p,ihl+8,4).getInt()&0xFFFFFFFFL;
  int dataOff=((p[ihl+12]>>4)&0xF)*4;
  int flags=p[ihl+13]&0xFF;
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
   c.clientSeq=seq+1;
   c.serverSeq=rnd.nextInt(100000000);
   c.clientAck=c.serverSeq+1;
   conns.put(key,c);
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
     conns.remove(key,c);
     writeTun(buildTcp(dstIp,srcIp,dstPort,srcPort,c.serverSeq,c.clientSeq,0x14,new byte[0],ver));
    }
   });
   return;
  }
  Conn c=conns.get(key);
  if(c==null)return;
  if(ack&&ackNum>c.clientAck)c.clientAck=ackNum;
  if(payloadLen>0){
   if(seq+payloadLen>c.clientSeq){
    int skip=(int)Math.max(0,c.clientSeq-seq);
    if(skip<payloadLen){
     byte[] data=Arrays.copyOfRange(payload,skip,payloadLen);
     c.clientSeq=seq+payloadLen;
     try{
      long wait=delayMs(true)+throttle(true,data.length);
      if(wait>0)Thread.sleep(wait);
      c.queue.offer(data);
     }catch(Exception e){}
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
    c.out.write(data);c.out.flush();
   }
  }catch(Exception e){}
 }
 void tcpReceive(Conn c,String key){
  byte[] buf=new byte[8192];
  try{
   InputStream in=c.sock.getInputStream();
   int n;
   while(running&&!c.closed&&(n=in.read(buf))>0){
    byte[] data=Arrays.copyOf(buf,n);
    long wait=delayMs(false)+throttle(false,data.length);
    if(wait>0)Thread.sleep(wait);
    int off=0;
    while(off<data.length){
     int chunk=Math.min(1000,data.length-off);
     long limit=System.currentTimeMillis()+3000;
     while(running&&!c.closed&&c.serverSeq-c.clientAck>30000
      &&System.currentTimeMillis()<limit)Thread.sleep(10);
     byte[] part=Arrays.copyOfRange(data,off,off+chunk);
     long s;
     synchronized(c){s=c.serverSeq;c.serverSeq+=chunk;}
     writeTun(buildTcp(c.dstIp,c.clientIp,c.dstPort,c.clientPort,s,c.clientSeq,0x18,part,c.ver));
     off+=chunk;
    }
   }
  }catch(Exception e){}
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
  if(ver==6){
   ByteBuffer bb=ByteBuffer.allocate(40+payload.length);
   bb.putInt(0x60000000);
   bb.putShort((short)payload.length);
   bb.put((byte)protocol);bb.put((byte)64);
   bb.put(src);bb.put(dst);bb.put(payload);
   return bb.array();
  }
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
  byte[] seg=bb.array();
  if(ver==6){
   int cs=pseudoChecksum(src,dst,17,seg,ver);
   if(cs==0)cs=0xFFFF;
   seg[6]=(byte)(cs>>8);seg[7]=(byte)cs;
  }
  return buildIp(src,dst,17,seg,ver);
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
  ByteBuffer bb;
  if(ver==6){
   bb=ByteBuffer.allocate(40+seg.length+(seg.length%2));
   bb.put(src);bb.put(dst);
   bb.putInt(seg.length);
   bb.put((byte)0);bb.put((byte)0);bb.put((byte)0);bb.put((byte)protocol);
  }else{
   bb=ByteBuffer.allocate(12+seg.length+(seg.length%2));
   bb.put(src);bb.put(dst);
   bb.put((byte)0);bb.put((byte)protocol);
   bb.putShort((short)seg.length);
  }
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
