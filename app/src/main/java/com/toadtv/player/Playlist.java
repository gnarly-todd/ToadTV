package com.toadtv.player;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.regex.*;
import java.nio.charset.StandardCharsets;

public final class Playlist {
 public static final class Channel {
  public String name,id,group,logo,category; public boolean geoTagged; public final ArrayList<String> urls=new ArrayList<>();
  Channel(String n,String i,String g,String l){name=n;id=i;group=g;logo=l;category=classify(g,n);geoTagged=GeoAvailability.tagged(n);}
  public String key(){return id.isEmpty()?name.toLowerCase(Locale.ROOT)+"|"+group.toLowerCase(Locale.ROOT):id.toLowerCase(Locale.ROOT);}
 }
 public static final String[] CATEGORIES={"General & Entertainment","News & Weather","Sports","Movies & Series","Kids & Family","Documentaries & Education","Music & Radio","Lifestyle & Culture","Faith & Community","Other"};
 private static final String[][] CATEGORY_WORDS={
  {"general","entertainment","variety","comedy","reality","game show","talk show","animation","classic tv"},
  {"news","weather","business news","finance","legislative","politics"},
  {"sport","sports","football","soccer","basketball","baseball","cricket","tennis","motorsport","racing","wrestling","hockey","golf","rugby","mma","ufc"},
  {"movie","movies","cinema","film","films","series","drama","sitcom","soap","telenovela","fiction"},
  {"kids","children","family","cartoon","cartoons","preschool","junior"},
  {"documentary","documentaries","education","educational","science","nature","history","wildlife","learning"},
  {"music","radio","concert","concerts"},
  {"lifestyle","culture","cultural","cooking","food","travel","fashion","health","outdoor","outdoors","shopping","auto","automotive","hobby","hobbies"},
  {"faith","religion","religious","christian","church","islamic","spiritual","community","public access","government","legislature"}
 };
 private static final int[] CATEGORY_PRIORITY={1,2,4,3,5,6,7,8,0};
 private static final Pattern NON_WORD=Pattern.compile("[^\\p{L}\\p{N}]+");
 private static final Pattern[][] GROUP_PATTERNS=buildPatterns();
 private static Pattern[][] buildPatterns(){Pattern[][] result=new Pattern[CATEGORY_WORDS.length][];for(int i=0;i<result.length;i++){result[i]=new Pattern[CATEGORY_WORDS[i].length];for(int j=0;j<result[i].length;j++)result[i][j]=Pattern.compile(" "+Pattern.quote(CATEGORY_WORDS[i][j])+" ");}return result;}
 private static int categoryIndex(String value){String normalized=" "+NON_WORD.matcher(value==null?"":value.toLowerCase(Locale.ROOT)).replaceAll(" ").trim()+" ";for(int index:CATEGORY_PRIORITY)for(Pattern p:GROUP_PATTERNS[index])if(p.matcher(normalized).find())return index;return -1;}
 public static String classify(String group,String name){int index=categoryIndex(group);if(index>0)return CATEGORIES[index];int fromName=categoryIndex(name);if(fromName>0)return CATEGORIES[fromName];if(index==0||fromName==0)return CATEGORIES[0];return CATEGORIES[CATEGORIES.length-1];}
 static final Pattern ATTR=Pattern.compile("([\\w-]+)=\"([^\"]*)\"");
 static Map<String,String> attrs(String line){Map<String,String> a=new HashMap<>();Matcher m=ATTR.matcher(line);while(m.find())a.put(m.group(1),m.group(2));return a;}
 static String attr(Map<String,String> a,String key){String v=a.get(key);return v==null?"":v;}
 static int comma(String line){boolean q=false;for(int i=0;i<line.length();i++){char c=line.charAt(i);if(c=='\"')q=!q;if(c==','&&!q)return i;}return -1;}
 public static boolean valid(String s){try{URI u=new URI(s);return ("https".equalsIgnoreCase(u.getScheme())||"http".equalsIgnoreCase(u.getScheme()))&&u.getHost()!=null&&u.getUserInfo()==null;}catch(Exception e){return false;}}
 public static List<Channel> parse(String text) throws IOException {
  ArrayList<Channel> out=new ArrayList<>(); BufferedReader r=new BufferedReader(new StringReader(text));String l;Channel c=null;while((l=r.readLine())!=null){l=l.trim();if(l.startsWith("#EXTINF:")){int p=comma(l);Map<String,String>a=attrs(p<0?l:l.substring(0,p));String n=p<0?attr(a,"tvg-name"):l.substring(p+1).trim();String g=attr(a,"group-title");c=new Channel(n.isEmpty()?"Unnamed":n,attr(a,"tvg-id"),g.isEmpty()?"Other":g,attr(a,"tvg-logo"));}else if(c!=null&&!l.isEmpty()&&!l.startsWith("#")){if(valid(l)){c.urls.add(l);out.add(c);}c=null;}}return out;
 }
 public static List<Channel> merge(List<Channel> input){Map<String,Channel> m=new LinkedHashMap<>();for(Channel c:input){Channel old=m.get(c.key());if(old==null)m.put(c.key(),c);else{for(String u:c.urls)if(!old.urls.contains(u))old.urls.add(u);old.geoTagged|=c.geoTagged;if(old.logo.isEmpty())old.logo=c.logo;if((old.category.equals("Other")||old.category.equals(CATEGORIES[0]))&&!c.category.equals("Other")&&!c.category.equals(CATEGORIES[0]))old.category=c.category;else if(old.category.equals("Other")&&!c.category.equals("Other"))old.category=c.category;}}ArrayList<Channel> a=new ArrayList<>(m.values());Collections.sort(a,(x,y)->x.name.compareToIgnoreCase(y.name));return a;}
 public static String download(String address,int max) throws IOException {if(!valid(address))throw new IOException("Invalid HTTP(S) URL");HttpURLConnection h=(HttpURLConnection)new URL(address).openConnection();h.setConnectTimeout(12000);h.setReadTimeout(18000);h.setInstanceFollowRedirects(true);h.setRequestProperty("User-Agent","ToadTV/0.1.3");try{int code=h.getResponseCode();if(code!=200)throw new IOException("HTTP "+code);try(InputStream raw=h.getInputStream();InputStream in=address.endsWith(".gz")?new java.util.zip.GZIPInputStream(raw):raw;ByteArrayOutputStream o=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(o.size()+n>max)throw new IOException("Download too large");o.write(b,0,n);}return new String(o.toByteArray(),StandardCharsets.UTF_8);}}finally{h.disconnect();}}
 public static String redact(String address){try{URI u=new URI(address);return u.getScheme()+"://"+u.getHost()+(u.getPort()==-1?"":":"+u.getPort())+"/[path hidden]";}catch(Exception e){return "[URL hidden]";}}
}
