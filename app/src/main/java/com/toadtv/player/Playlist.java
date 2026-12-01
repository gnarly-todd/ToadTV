package com.toadtv.player;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.regex.*;
import java.nio.charset.StandardCharsets;

public final class Playlist {
 public static final class Channel {
  public String name,id,group,logo; public final ArrayList<String> urls=new ArrayList<>();
  Channel(String n,String i,String g,String l){name=n;id=i;group=g;logo=l;}
  public String key(){return id.isEmpty()?name.toLowerCase(Locale.ROOT)+"|"+group.toLowerCase(Locale.ROOT):id.toLowerCase(Locale.ROOT);}
 }
 static final Pattern ATTR=Pattern.compile("([\\w-]+)=\"([^\"]*)\"");
 static Map<String,String> attrs(String line){Map<String,String> a=new HashMap<>();Matcher m=ATTR.matcher(line);while(m.find())a.put(m.group(1),m.group(2));return a;}
 static String attr(Map<String,String> a,String key){String v=a.get(key);return v==null?"":v;}
 static int comma(String line){boolean q=false;for(int i=0;i<line.length();i++){char c=line.charAt(i);if(c=='\"')q=!q;if(c==','&&!q)return i;}return -1;}
 public static boolean valid(String s){try{URI u=new URI(s);return ("https".equalsIgnoreCase(u.getScheme())||"http".equalsIgnoreCase(u.getScheme()))&&u.getHost()!=null&&u.getUserInfo()==null;}catch(Exception e){return false;}}
 public static List<Channel> parse(String text) throws IOException {
  ArrayList<Channel> out=new ArrayList<>(); BufferedReader r=new BufferedReader(new StringReader(text));String l;Channel c=null;while((l=r.readLine())!=null){l=l.trim();if(l.startsWith("#EXTINF:")){int p=comma(l);Map<String,String>a=attrs(p<0?l:l.substring(0,p));String n=p<0?attr(a,"tvg-name"):l.substring(p+1).trim();String g=attr(a,"group-title");c=new Channel(n.isEmpty()?"Unnamed":n,attr(a,"tvg-id"),g.isEmpty()?"Other":g,attr(a,"tvg-logo"));}else if(c!=null&&!l.isEmpty()&&!l.startsWith("#")){if(valid(l)){c.urls.add(l);out.add(c);}c=null;}}return out;
 }
 public static List<Channel> merge(List<Channel> input){Map<String,Channel> m=new LinkedHashMap<>();for(Channel c:input){Channel old=m.get(c.key());if(old==null)m.put(c.key(),c);else{for(String u:c.urls)if(!old.urls.contains(u))old.urls.add(u);if(old.logo.isEmpty())old.logo=c.logo;}}ArrayList<Channel> a=new ArrayList<>(m.values());Collections.sort(a,(x,y)->x.name.compareToIgnoreCase(y.name));return a;}
 public static String download(String address,int max) throws IOException {if(!valid(address))throw new IOException("Invalid HTTP(S) URL");HttpURLConnection h=(HttpURLConnection)new URL(address).openConnection();h.setConnectTimeout(12000);h.setReadTimeout(18000);h.setInstanceFollowRedirects(true);h.setRequestProperty("User-Agent","ToadTV/0.1.1");try{int code=h.getResponseCode();if(code!=200)throw new IOException("HTTP "+code);try(InputStream raw=h.getInputStream();InputStream in=address.endsWith(".gz")?new java.util.zip.GZIPInputStream(raw):raw;ByteArrayOutputStream o=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(o.size()+n>max)throw new IOException("Download too large");o.write(b,0,n);}return new String(o.toByteArray(),StandardCharsets.UTF_8);}}finally{h.disconnect();}}
 public static String redact(String address){try{URI u=new URI(address);return u.getScheme()+"://"+u.getHost()+(u.getPort()==-1?"":":"+u.getPort())+"/[path hidden]";}catch(Exception e){return "[URL hidden]";}}
}
