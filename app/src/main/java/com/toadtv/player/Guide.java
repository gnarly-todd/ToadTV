package com.toadtv.player;
import java.util.*;import java.text.*;import java.io.*;import javax.xml.parsers.*;import org.xml.sax.*;import org.xml.sax.helpers.DefaultHandler;
public final class Guide {
 public static final String DEFAULT_URL="https://epgshare01.online/epgshare01/epg_ripper_US2.xml.gz";
 public static final String LOCAL_URL=DEFAULT_URL.replace("US2","US_LOCALS1");
 public static final int LOCAL_DOWNLOAD_SECONDS=480,LOCAL_PARSE_SECONDS=300;
 public static final long LOCAL_CACHE_TTL=6*60*60*1000L,LOCAL_MAX_COMPRESSED=128L*1024*1024,LOCAL_MAX_XML=2L*1024*1024*1024;
 public interface Progress {void update(String phase,long bytes,long total);}
 public static int refreshBudgetSeconds(String[] feeds){int seconds=30;for(String feed:feeds)seconds+=LOCAL_URL.equals(feed)?LOCAL_DOWNLOAD_SECONDS+LOCAL_PARSE_SECONDS+30:feeds.length==1?110:55;return seconds;}
 public static String[] feeds(String configured){
  String url=configured==null||configured.isEmpty()?DEFAULT_URL:configured;
  if(url.equals(DEFAULT_URL)||url.endsWith("/epg_ripper_US1.xml.gz"))return new String[]{DEFAULT_URL.replace("US2","US_SPORTS1"),DEFAULT_URL,LOCAL_URL};
  return new String[]{url};
 }
 public static String[] feedNames(String[] feeds){return feeds.length==3?new String[]{"Sports","National","Local"}:new String[]{LOCAL_URL.equals(feeds[0])?"Local":"Custom"};}
 static String key(String s){return s==null?"":s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]","");}
 static int digits(String s,int at,int count){int n=0;for(int i=at;i<at+count;i++){int d=s.charAt(i)-'0';if(d<0||d>9)throw new IllegalArgumentException();n=n*10+d;}return n;}
 static long timestamp(String s){try{if(s==null||s.length()<14)return -1;int y=digits(s,0,4),m=digits(s,4,2),d=digits(s,6,2),hour=digits(s,8,2),minute=digits(s,10,2),sec=digits(s,12,2);if(m<1||m>12||d<1||d>31||hour>23||minute>59||sec>60)return -1;
  int yy=y-(m<=2?1:0),era=(yy>=0?yy:yy-399)/400,yoe=yy-era*400,mp=m+(m>2?-3:9),doy=(153*mp+2)/5+d-1;long days=era*146097L+yoe*365L+yoe/4-yoe/100+doy-719468L;
  int p=14;while(p<s.length()&&Character.isWhitespace(s.charAt(p)))p++;int offset=0;if(p<s.length()&&(s.charAt(p)=='+'||s.charAt(p)=='-'))offset=(digits(s,p+1,2)*60+digits(s,p+3,2))*(s.charAt(p)=='-'?-1:1);
  return (days*86400L+hour*3600L+minute*60L+sec-offset*60L)*1000L;
 }catch(Exception e){return -1;}}
 static String matchKey(String s){if(s==null)return "";return key(s.replaceFirst("(?i)\\.us\\d*$","").replaceAll("(?i)[\\s._-]+(?:HD|FHD|UHD|SD|4K|[0-9]{3,4}[pi])(?=$|[\\s._-])","").replaceAll("(?i)[\\s._-]+(?:East)(?=$|[\\s._-])",""));}
 static final class BoundedInput extends FilterInputStream {
  final long deadline,max;long count,lastReport;final Progress progress;final String phase;final long total;
  BoundedInput(InputStream in,long deadline,long max){this(in,deadline,max,null,"",-1);}
  BoundedInput(InputStream in,long deadline,long max,Progress progress,String phase,long total){super(in);this.deadline=deadline;this.max=max;this.progress=progress;this.phase=phase;this.total=total;}
  void check()throws IOException{if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("Guide canceled");long now=System.nanoTime();if(now>deadline)throw new IOException("Guide deadline exceeded");if(count>max)throw new IOException("Guide size limit exceeded");if(progress!=null&&now-lastReport>=3000000000L){lastReport=now;progress.update(phase,count,total);}}
  @Override public int read()throws IOException{check();int n=super.read();if(n>=0)count++;check();return n;}
  @Override public int read(byte[] b,int off,int len)throws IOException{check();int n=super.read(b,off,len);if(n>0)count+=n;check();return n;}
 }
 // Download large local feed to disk first; do not discard a complete download
 // simply because decompression or XML parsing is slower than the network.
 static void fetchLocal(File cache,Progress progress)throws Exception{
  if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("Guide canceled");
  File dir=cache.getAbsoluteFile().getParentFile();
  if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("Guide cache directory unavailable");
  File temp=File.createTempFile("local-guide-",".part",dir);
  java.net.HttpURLConnection connection=null;
  try{
   connection=(java.net.HttpURLConnection)new java.net.URL(LOCAL_URL).openConnection();
   connection.setConnectTimeout(15000);connection.setReadTimeout(30000);
   connection.setRequestProperty("User-Agent","ToadTV XMLTV");connection.setRequestProperty("Accept-Encoding","identity");
   long deadline=System.nanoTime()+java.util.concurrent.TimeUnit.SECONDS.toNanos(LOCAL_DOWNLOAD_SECONDS);
   int status=connection.getResponseCode();if(status!=200)throw new IOException("HTTP "+status);
   long total=connection.getContentLength();if(total>LOCAL_MAX_COMPRESSED)throw new IOException("Local guide compressed size limit exceeded");
   if(total>0&&dir.getUsableSpace()<total+8L*1024*1024)throw new IOException("Not enough space for local guide");
   if(progress!=null)progress.update("Downloading",0,total);
   long copied=0;
   try(InputStream in=new BoundedInput(connection.getInputStream(),deadline,LOCAL_MAX_COMPRESSED,progress,"Downloading",total);
       OutputStream out=new BufferedOutputStream(new FileOutputStream(temp),65536)){
    byte[] buf=new byte[65536];int n;while((n=in.read(buf))!=-1){out.write(buf,0,n);copied+=n;}
   }
   if(copied==0||(total>0&&copied!=total))throw new IOException("Incomplete local guide download");
   try(InputStream in=new FileInputStream(temp)){if(in.read()!=31||in.read()!=139)throw new IOException("Local guide is not a gzip file");}
   if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("Guide canceled");
   if(!temp.renameTo(cache))throw new IOException("Cannot save downloaded local guide");
   cache.setLastModified(System.currentTimeMillis());
  }finally{if(connection!=null)connection.disconnect();if(temp.exists())temp.delete();}
 }
 static Map<String,String> parseLocalFile(File cache,Progress progress)throws Exception{
  long deadline=System.nanoTime()+java.util.concurrent.TimeUnit.SECONDS.toNanos(LOCAL_PARSE_SECONDS);
  if(progress!=null)progress.update("Processing saved XML",0,-1);
  try(InputStream file=new BufferedInputStream(new FileInputStream(cache),65536);
      InputStream raw=new java.util.zip.GZIPInputStream(file,65536);
      InputStream xml=new BoundedInput(raw,deadline,LOCAL_MAX_XML,progress,"Processing saved XML",-1)){
   return parseInput(new InputSource(xml),System.currentTimeMillis());
  }
 }
 public static Map<String,String> loadLocal(File cache,Progress progress)throws Exception{
  long now=System.currentTimeMillis(),age=now-cache.lastModified();
  boolean fresh=cache.isFile()&&cache.length()>0&&age>=0&&age<LOCAL_CACHE_TTL;
  if(!fresh)fetchLocal(cache,progress);else if(progress!=null)progress.update("Using saved download",cache.length(),cache.length());
  try{return parseLocalFile(cache,progress);}
  catch(org.xml.sax.SAXException|java.util.zip.ZipException|java.io.EOFException invalid){cache.delete();throw invalid;}
 }
 public static Map<String,String> download(String url,long now)throws Exception{return download(url,now,90);}
 public static Map<String,String> download(String url,long now,int seconds)throws Exception {
  java.net.HttpURLConnection h=(java.net.HttpURLConnection)new java.net.URL(url).openConnection();long deadline=System.nanoTime()+java.util.concurrent.TimeUnit.SECONDS.toNanos(seconds);h.setConnectTimeout(6000);h.setReadTimeout(8000);h.setRequestProperty("User-Agent","ToadTV XMLTV");try{int status=h.getResponseCode();if(status!=200)throw new IOException("HTTP "+status);
  try(InputStream raw=new BoundedInput(h.getInputStream(),deadline,96L*1024*1024);java.io.BufferedInputStream buf=new java.io.BufferedInputStream(raw)){buf.mark(2);int first=buf.read(),second=buf.read();buf.reset();try(InputStream in=new BoundedInput(first==31&&second==139?new java.util.zip.GZIPInputStream(buf,65536):buf,deadline,768L*1024*1024)){return parseInput(new InputSource(in),now);}}}finally{h.disconnect();}
 }
 public static Map<String,String> parse(String xml,long now)throws Exception {if(xml.toUpperCase(Locale.ROOT).contains("<!ENTITY"))throw new IOException("XML entities not allowed");return parseInput(new InputSource(new StringReader(xml)),now);}
 private static Map<String,String> parseInput(InputSource input,long now)throws Exception {Map<String,String> current=new HashMap<>(),next=new HashMap<>();Map<String,Long> nextTime=new HashMap<>();Map<String,String> aliases=new HashMap<>();SAXParserFactory f=SAXParserFactory.newInstance();try{f.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);}catch(Exception ignored){}try{f.setFeature("http://xml.org/sax/features/external-general-entities",false);}catch(Exception ignored){}try{f.setFeature("http://xml.org/sax/features/external-parameter-entities",false);}catch(Exception ignored){}try{f.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd",false);}catch(Exception ignored){}SAXParser p=f.newSAXParser();XMLReader reader=p.getXMLReader();reader.setEntityResolver((a,b)->new InputSource(new StringReader("")));reader.setContentHandler(new DefaultHandler(){String channelId="";boolean display=false;StringBuilder alias=new StringBuilder();String id="";long start=-1,stop=-1;boolean title=false;StringBuilder text=new StringBuilder();public void startElement(String u,String l,String q,Attributes a){if(q.equals("channel"))channelId=a.getValue("id");if(q.equals("display-name")&&channelId!=null&&!channelId.isEmpty()){display=true;alias.setLength(0);}if(q.equals("programme")){id=a.getValue("channel");start=timestamp(a.getValue("start"));stop=timestamp(a.getValue("stop"));text.setLength(0);}if(q.equals("title")&&id!=null&&!id.isEmpty()&&text.length()==0&&start>=0&&((start<=now&&stop>now)||(start>now&&start<now+86400000L)))title=true;}public void characters(char[] c,int s,int n){if(display&&alias.length()<300)alias.append(c,s,Math.min(n,300-alias.length()));if(title&&text.length()<500)text.append(c,s,Math.min(n,500-text.length()));}public void endElement(String u,String l,String q){if(q.equals("display-name")){display=false;String k=key(alias.toString());if(!k.isEmpty()&&channelId!=null&&(aliases.size()<24000||aliases.containsKey(k)))aliases.merge(k,channelId,(a,b)->a.equals(b)?a:"");}if(q.equals("channel"))channelId="";if(q.equals("title"))title=false;if(q.equals("programme")){String t=text.toString().trim();if(id!=null&&!t.isEmpty()){if(start<=now&&stop>now&&start>=0&&(current.size()<16000||current.containsKey(id)))current.put(id,"Now: "+t);else if(start>now&&start<now+86400000L&&(nextTime.size()<16000||nextTime.containsKey(id))&&(!nextTime.containsKey(id)||nextTime.get(id)>start)){nextTime.put(id,start);next.put(id,"Next: "+t);}}id="";}}});reader.parse(input);for(String k:next.keySet())current.put(k,current.containsKey(k)?current.get(k)+" • "+next.get(k):next.get(k));Map<String,String> result=new HashMap<>(),normalized=new HashMap<>();for(String k:current.keySet()){result.put(key(k),current.get(k));String nk=matchKey(k);if(!nk.isEmpty())normalized.merge(nk,k,(a,b)->a.equals(b)?a:"");String call=k.replaceFirst("(?i)\\.us$","").replaceFirst("(?i)(?:DT|TV)(?:[.-]?1)?$","");if(call.matches("(?i)[WK][A-Z]{2,3}"))result.putIfAbsent(key(call),current.get(k));}for(String k:aliases.keySet()){String v=current.get(aliases.get(k));if(v!=null)result.putIfAbsent(k,v);}for(Map.Entry<String,String> e:normalized.entrySet()){String v=current.get(e.getValue());if(v!=null)result.putIfAbsent(e.getKey(),v);}return result;}
}
