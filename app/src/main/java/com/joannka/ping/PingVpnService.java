package com.joannka.ping;
import android.content.*;import android.net.*;import android.os.*;
import java.io.*;import java.net.*;import java.nio.*;import java.util.*;import java.util.concurrent.*;
public class PingVpnService extends VpnService{
 ParcelFileDescriptor tun;Thread reader;volatile boolean running=false;
 ExecutorService pool=Executors.newCachedThreadPool();
 Map<String,DatagramSocket> sockets=new ConcurrentHashMap<>();
 int[] vals={0,0,60,60,25,25,1,1,0,0,0,0};
 Random rnd=new Random();
 long startAt=0;boolean active=false;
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
 void loadVals(){
  SharedPreferences sp=getSharedPreferences("float",MODE_PRIVATE);
  String custom=sp.getString("activeVals","");
  if(!custom.isEmpty()){
   String[] p=custom.split(",");
   int[] v=new int[12];
   for(int i=0;i<12&&i<p.length;i++)try{v[i]=Integer.parseInt(p[i].trim());}catch(Exception e){}
   vals=v;
  }else{
   int sel=sp.getInt("selectedScene",0);
   if(sel>=0&&sel<sceneVals.length)vals=sceneVals[sel].clone();
  }
 }
 long spikeExtra(boolean up){
  int spikeMs=up?vals[8]:vals[10];
  int every=up?vals[9]:vals[11];
  if(spikeMs<=0||every<=0)return 0;
  long t=(System.currentTimeMillis()-startAt)%every;
  return t<spikeMs?spikeMs:0;
 }
 long delayMs(boolean up){
  if(!active)return 0;
  int lat=up?vals[2]:vals[3];
  int jit=up?vals[4]:vals[5];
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
  if(up){
   long at=Math.max(now,nextUpAt);nextUpAt=at+slot;return at-now;
  }else{
   long at=Math.max(now,nextDownAt);nextDownAt=at+slot;return at-now;
  }
 }
 public int onStartCommand(Intent intent,int flags,int startId){
  if(intent!=null&&intent.getBooleanExtra("stop",false)){stopVpn();return START_NOT_STICKY;}
  if(intent!=null&&intent.getBooleanExtra("reload",false)){loadVals();return START_STICKY;}
  if(intent!=null&&intent.hasExtra("active")){
   active=intent.getBooleanExtra("active",false);
   if(active){loadVals();startAt=System.currentTimeMillis();nextUpAt=0;nextDownAt=0;}
   return START_STICKY;}
  if(running){loadVals();return START_STICKY;}
  loadVals();startAt=System.currentTimeMillis();nextUpAt=0;nextDownAt=0;
  Builder b=new Builder();
  b.setSession("JOANNKA PING");
  b.addAddress("10.8.0.2",32);
  b.addRoute("0.0.0.0",0);
  b.addDnsServer("8.8.8.8");
  b.setMtu(1500);
  SharedPreferences sp=getSharedPreferences("float",MODE_PRIVATE);
  String game=sp.getString("gamePackage","");
  boolean onlyGame=false;
  try{
   if(!game.isEmpty()&&!game.equals(getPackageName())){
    b.addAllowedApplication(game);onlyGame=true;
   }
  }catch(Exception e){onlyGame=false;}
  if(!onlyGame){
   try{b.addDisallowedApplication(getPackageName());}catch(Exception e){}
  }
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
  try{if(tun!=null)tun.close();}catch(Exception e){}
  tun=null;stopSelf();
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
    pool.execute(()->handle(packet));
   }catch(Exception e){break;}
  }
 }
 void handle(byte[] p){
  if(p.length<28)return;
  int version=(p[0]>>4)&0xF;
  if(version!=4)return;
  int ihl=(p[0]&0xF)*4;
  if(p.length<ihl+8)return;
  int protocol=p[9]&0xFF;
  if(protocol!=17)return;
  byte[] srcIp=Arrays.copyOfRange(p,12,16);
  byte[] dstIp=Arrays.copyOfRange(p,16,20);
  int srcPort=((p[ihl]&0xFF)<<8)|(p[ihl+1]&0xFF);
  int dstPort=((p[ihl+2]&0xFF)<<8)|(p[ihl+3]&0xFF);
  int udpLen=((p[ihl+4]&0xFF)<<8)|(p[ihl+5]&0xFF);
  int dataLen=Math.min(udpLen-8,p.length-ihl-8);
  if(dataLen<0)return;
  byte[] data=Arrays.copyOfRange(p,ihl+8,ihl+8+dataLen);
  String key;
  try{key=InetAddress.getByAddress(srcIp).getHostAddress()+":"+srcPort;}
  catch(Exception e){return;}
  try{
   DatagramSocket sock=sockets.get(key);
   if(sock==null||sock.isClosed()){
    synchronized(sockets){
     sock=sockets.get(key);
     if(sock==null||sock.isClosed()){
      sock=new DatagramSocket();
      protect(sock);
      sockets.put(key,sock);
      final DatagramSocket fs=sock;
      final byte[] cip=srcIp.clone();
      pool.execute(()->receiveLoop(fs,cip,srcPort,key));
     }
    }
   }
   if(lost(true))return;
   long wait=delayMs(true)+throttle(true,data.length);
   if(wait>0)Thread.sleep(wait);
   if(!running)return;
   sock.send(new DatagramPacket(data,data.length,
    InetAddress.getByAddress(dstIp),dstPort));
  }catch(Exception e){}
 }
 void receiveLoop(DatagramSocket sock,byte[] clientIp,int clientPort,String key){
  byte[] buf=new byte[32767];
  while(running&&!sock.isClosed()){
   try{
    DatagramPacket dp=new DatagramPacket(buf,buf.length);
    sock.receive(dp);
    if(lost(false))continue;
    byte[] data=Arrays.copyOf(dp.getData(),dp.getLength());
    byte[] fromIp=dp.getAddress().getAddress();
    int fromPort=dp.getPort();
    long wait=delayMs(false)+throttle(false,data.length);
    pool.execute(()->{
     try{
      if(wait>0)Thread.sleep(wait);
      ParcelFileDescriptor t=tun;
      if(!running||t==null)return;
      byte[] packet=buildUdp(fromIp,clientIp,fromPort,clientPort,data);
      FileOutputStream out=new FileOutputStream(t.getFileDescriptor());
      synchronized(PingVpnService.this){out.write(packet);}
     }catch(Exception e){}
    });
   }catch(Exception e){break;}
  }
  sockets.remove(key,sock);
 }
 byte[] buildUdp(byte[] src,byte[] dst,int srcPort,int dstPort,byte[] data){
  int total=20+8+data.length;
  ByteBuffer bb=ByteBuffer.allocate(total);
  bb.put((byte)0x45);bb.put((byte)0);
  bb.putShort((short)total);
  bb.putShort((short)rnd.nextInt(65535));
  bb.putShort((short)0x4000);
  bb.put((byte)64);bb.put((byte)17);
  bb.putShort((short)0);
  bb.put(src);bb.put(dst);
  bb.putShort((short)srcPort);bb.putShort((short)dstPort);
  bb.putShort((short)(8+data.length));
  bb.putShort((short)0);
  bb.put(data);
  byte[] packet=bb.array();
  int cs=checksum(packet,0,20);
  packet[10]=(byte)(cs>>8);packet[11]=(byte)cs;
  return packet;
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
