package com.toadtv.player;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.regex.*;
import java.nio.charset.StandardCharsets;

public final class Playlist {
 public static final class Channel {
  public String name,id,group,logo,category; public boolean geoTagged; public String country; public final ArrayList<String> urls=new ArrayList<>();
  Channel(String n,String i,String g,String l,String explicitCountry,String sourceCountry){name=n;id=i;group=g;logo=l;country=country(i,explicitCountry,sourceCountry);category=classify(g,n,i,explicitCountry,sourceCountry);geoTagged=GeoAvailability.tagged(n);}
  public String key(){return id.isEmpty()?name.toLowerCase(Locale.ROOT)+"|"+group.toLowerCase(Locale.ROOT):id.toLowerCase(Locale.ROOT);}
 }
 public static final String[] CATEGORIES={"ABC Local Networks","CBS Local Networks","FOX Local Networks","NBC Local Networks","USA Local Networks","NFL","NHL","MLB","NBA","Soccer","USA Sports Networks","USA Entertainment","24/7 Movies","24/7 Shows","Foreign","Adults Only"};
 private static final Pattern COUNTRY_ID=Pattern.compile("\\.([a-z]{2})(?:@[^ ]*)?$",Pattern.CASE_INSENSITIVE);
 private static final Pattern CALL_SIGN=Pattern.compile("(?i)(?:^|[^A-Za-z0-9])([WK][A-Z]{2,3})(?:[- ]?(?:DT|TV|LD|CD)(?:\\d+)?)?(?=$|[^A-Za-z0-9])");
 private static final Pattern NON_WORD=Pattern.compile("[^\\p{L}\\p{N}]+");
 private static String norm(String s){return " "+NON_WORD.matcher(s==null?"":s.toLowerCase(Locale.ROOT)).replaceAll(" ").trim()+" ";}
 private static boolean has(String normalized,String... terms){for(String term:terms)if(normalized.contains(" "+term+" "))return true;return false;}
 private static String country(String id,String explicit,String sourceCountry){
  Matcher m=COUNTRY_ID.matcher(id==null?"":id);if(m.find())return m.group(1).toUpperCase(Locale.ROOT);
  String c=explicit==null?"":explicit.trim().toUpperCase(Locale.ROOT);
  if(c.matches("[A-Z]{2}"))return c;
  if(c.equals("USA")||c.equals("UNITED STATES")||c.equals("UNITED STATES OF AMERICA"))return "US";
  return sourceCountry==null?"":sourceCountry;
 }
 private static boolean foreign(String country,String g,String n){
  if(!country.isEmpty())return !country.equals("US");
  if(has(g,"usa","us","united states","american"))return false;
  return has(g,"foreign","international","canada","uk","united kingdom","ireland","australia","new zealand","india","pakistan","china","japan","korea","france","germany","italy","spain","portugal","brazil","mexico","argentina","colombia","russia","turkey","arabic","africa","asia","europe","latin america","caribbean")
   ||has(n,"bbc one","bbc two","bbc three","bbc four","itv","channel 4 uk","sky news uk","cbc","ctv","global news canada","abc australia","abc news australia","rté","nhk","dw","france 24","rai","tv5monde");
 }
 private static final Map<String,Integer> AFFILIATES=affiliates();
 private static Map<String,Integer> affiliates(){
  Map<String,Integer> m=new HashMap<>();
  String[] groups={
   "WABC KABC WLS WPVI KGO KTRK WTVD KFSN WSB WFTV WPLG WCVB WTAE WJLA WMAR WXYZ KMGH KNXV WFAA KVUE KXTV KGTV KOMO KATU WTNH WISN WEWS WCPO WSYX WLOS WHAS WRTV WATE WBRZ WJXX WTVG KSTP KAKE KTUL KOCO KETV",
   "WCBS KCBS WBBM KYW KPIX KHOU WTSP WFOR WBZ WUSA WJZ WWJ WKRC WOIO WTKR WTVR WNCN WBTV WSPA WLTX WREG WTVF WLKY WDJT WCCO KCCI KCTV KMOV KOTV KWTV KMTV KLAS KPHO KOLD KOVR KREM KBOI KUTV KIRO KOIN KFMB WPEC WINK WKMG WJHL KDKA",
   "WNYW KTTV WFLD WTXF KTVU KRIV WTTG WFXT WAGA WOFL WSVN WJBK KSAZ KDFW KCPQ KMSP WTVT KDVR KSTU KSWB KTXL KOKH WXIN WITI WJW WDAF KTVI WBRC WHBQ WDRB WZTV WGHP WRAZ",
   "WNBC KNBC WMAQ WCAU KNTV KPRC WRC WBTS WXIA WESH WTVJ WDIV KPNX KXAS KING KARE WFLA KUSA KSL KNSD KCRA KFOR WTHR WTMJ WKYC KSHB KSDK WVTM WMC WAVE WSMV WCNC WRAL WIS WDSU"
  };for(int i=0;i<groups.length;i++)for(String call:groups[i].split(" "))m.put(call,i);return m;
 }
 private static int affiliate(String name,String id){for(String v:new String[]{name,id}){Matcher m=CALL_SIGN.matcher(v);while(m.find()){Integer a=AFFILIATES.get(m.group(1).toUpperCase(Locale.ROOT));if(a!=null)return a;}}return -1;}
 private static boolean localCall(String name,String id){return Pattern.compile("(?i)\\b[WK][A-Z]{2,3}[- ]?(?:DT|TV|LD|CD)(?:\\d+)?\\b").matcher(name+" "+id).find();}
 public static String classify(String group,String name){return classify(group,name,"","","");}
 public static String classify(String group,String name,String id,String explicitCountry,String sourceCountry){
  String g=norm(group),n=norm(GeoAvailability.clean(name)),c=country(id,explicitCountry,sourceCountry),both=g+n;
  if(has(g,"adult","adults only","adult only","xxx","18 plus","18+","porn","erotic")||has(n,"adults only","adult only","xxx","18 plus")||g.trim().equals("18"))return CATEGORIES[15];
  // Named leagues take precedence over generic sports and foreign buckets.
  if(has(n,"nfl","nflnetwork","nfl redzone","nfl red zone","national football league")||has(g,"nfl","national football league"))return CATEGORIES[5];
  if(has(n,"nhl","nhlnetwork","national hockey league")||has(g,"nhl","national hockey league"))return CATEGORIES[6];
  if(has(n,"mlb","mlbnetwork","major league baseball")||has(g,"mlb","major league baseball"))return CATEGORIES[7];
  if(has(n,"nba","nbatv","nba tv","national basketball association","wnba")||has(g,"nba","wnba","national basketball association"))return CATEGORIES[8];
  if(has(both,"soccer","futbol","fútbol","premier league","la liga","bundesliga","serie a","ligue 1","uefa","fifa","mls","nwsl","champions league"))return CATEGORIES[9];
  if(foreign(c,g,n))return CATEGORIES[14];
  if(has(both,"sport","sports","espn","espn2","espnu","fs1","fs2","foxsports","fox sports","cbs sports","nbc sports","bein sports","golf","tennis","racing","motorsport","wrestling","mma","ufc","football","hockey","baseball","basketball","cricket","rugby","nascar","sportsnet","nflpa","acc network","sec network","big ten network","bally sports","fan duel sports","fanduel sports"))return CATEGORIES[10];
  boolean national=has(n,"abc news live","abc news","abcnews","cbs news","cbsnews","cbs sports","fox news","foxnews","fox business","foxbusiness","fox weather","foxweather","fox soul","nbc news","nbcnews","nbc news now","msnbc","cnbc","abc family","abc spark","cbs reality","fox nation");
  int a=affiliate(name,id);
  boolean local=has(g,"local","locals","local networks","local news","regional","affiliate","affiliates")||has(n,"local","affiliate")||localCall(name,id);
  if(!national&&a>=0)return CATEGORIES[a];
  if(!national&&(local||n.matches(".*\\b(?:abc|cbs|fox|nbc)\\s+[0-9]+(?:\\s+.*)?"))){
   if(has(n,"abc")||has(g,"abc local networks","abc locals"))return CATEGORIES[0];
   if(has(n,"cbs")||has(g,"cbs local networks","cbs locals"))return CATEGORIES[1];
   if(has(n,"fox")||has(g,"fox local networks","fox locals"))return CATEGORIES[2];
   if(has(n,"nbc")||has(g,"nbc local networks","nbc locals"))return CATEGORIES[3];
   if(local)return CATEGORIES[4];
  }
  boolean continuous=has(both,"24 7","247","24x7","24 7 movies","24 7 shows","24 hour","24 hours");
  if(has(g,"movie","movies","cinema","film","films","24 7 movies")||has(n,"movie","movies","cinema","film channel","24 7 movies")||(continuous&&has(both,"film","films")))return CATEGORIES[12];
  if(has(g,"series","tv series","shows","24 7 shows","sitcom","soap","telenovela")||has(n,"24 7 shows","tv series")||(continuous&&!has(both,"news","weather","music","radio")))return CATEGORIES[13];
  return CATEGORIES[11];
 }
 private static int rank(String c){if(c.equals(CATEGORIES[15]))return 100;if(c.equals(CATEGORIES[14]))return 70;for(int i=0;i<4;i++)if(c.equals(CATEGORIES[i]))return 90;for(int i=5;i<=9;i++)if(c.equals(CATEGORIES[i]))return 95;if(c.equals(CATEGORIES[4]))return 65;if(c.equals(CATEGORIES[10]))return 60;if(c.equals(CATEGORIES[12])||c.equals(CATEGORIES[13]))return 55;return 0;}
 static final Pattern ATTR=Pattern.compile("([\\w-]+)=\"([^\"]*)\"");
 static Map<String,String> attrs(String line){Map<String,String> a=new HashMap<>();Matcher m=ATTR.matcher(line);while(m.find())a.put(m.group(1),m.group(2));return a;}
 static String attr(Map<String,String> a,String key){String v=a.get(key);return v==null?"":v;}
 static int comma(String line){boolean q=false;for(int i=0;i<line.length();i++){char c=line.charAt(i);if(c=='\"')q=!q;if(c==','&&!q)return i;}return -1;}
 public static boolean valid(String s){try{URI u=new URI(s);return ("https".equalsIgnoreCase(u.getScheme())||"http".equalsIgnoreCase(u.getScheme()))&&u.getHost()!=null&&u.getUserInfo()==null;}catch(Exception e){return false;}}
 public static List<Channel> parse(String text) throws IOException {return parse(text,"");}
 public static List<Channel> parse(String text,String sourceCountry) throws IOException {
  ArrayList<Channel> out=new ArrayList<>(); BufferedReader r=new BufferedReader(new StringReader(text));String l;Channel c=null;while((l=r.readLine())!=null){l=l.trim();if(l.startsWith("#EXTINF:")){int p=comma(l);Map<String,String>a=attrs(p<0?l:l.substring(0,p));String n=p<0?attr(a,"tvg-name"):l.substring(p+1).trim();String g=attr(a,"group-title");c=new Channel(n.isEmpty()?"Unnamed":n,attr(a,"tvg-id"),g.isEmpty()?"Other":g,attr(a,"tvg-logo"),attr(a,"tvg-country"),sourceCountry);}else if(c!=null&&!l.isEmpty()&&!l.startsWith("#")){if(valid(l)){c.urls.add(l);out.add(c);}c=null;}}return out;
 }
 private static int root(int[] parent,int i){while(parent[i]!=i){parent[i]=parent[parent[i]];i=parent[i];}return i;}
 private static void join(int[] parent,int a,int b){int x=root(parent,a),y=root(parent,b);if(x!=y)parent[Math.max(x,y)]=Math.min(x,y);}
 public static List<Channel> merge(List<Channel> input){
  int[] parent=new int[input.size()];Map<String,Integer> identities=new HashMap<>(),streams=new HashMap<>();
  for(int i=0;i<input.size();i++){parent[i]=i;Channel c=input.get(i);String identity=c.id.isEmpty()?"name:"+norm(GeoAvailability.clean(c.name))+"|"+c.country:"id:"+c.id.toLowerCase(Locale.ROOT);Integer old=identities.putIfAbsent(identity,i);if(old!=null)join(parent,old,i);for(String u:c.urls){old=streams.putIfAbsent(u,i);if(old!=null)join(parent,old,i);}}
  Map<Integer,Channel> m=new LinkedHashMap<>();for(int i=0;i<input.size();i++){Channel c=input.get(i);int key=root(parent,i);Channel old=m.get(key);if(old==null)m.put(key,c);else{for(String u:c.urls)if(!old.urls.contains(u))old.urls.add(u);old.geoTagged|=c.geoTagged;if(old.logo.isEmpty())old.logo=c.logo;if(rank(c.category)>rank(old.category))old.category=c.category;}}
  ArrayList<Channel> a=new ArrayList<>(m.values());Collections.sort(a,(x,y)->x.name.compareToIgnoreCase(y.name));return a;
 }
 public static String download(String address,int max) throws IOException {if(!valid(address))throw new IOException("Invalid HTTP(S) URL");HttpURLConnection h=(HttpURLConnection)new URL(address).openConnection();h.setConnectTimeout(12000);h.setReadTimeout(18000);h.setInstanceFollowRedirects(true);h.setRequestProperty("User-Agent","ToadTV/0.1.4");try{int code=h.getResponseCode();if(code!=200)throw new IOException("HTTP "+code);try(InputStream raw=h.getInputStream();InputStream in=address.endsWith(".gz")?new java.util.zip.GZIPInputStream(raw):raw;ByteArrayOutputStream o=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(o.size()+n>max)throw new IOException("Download too large");o.write(b,0,n);}return new String(o.toByteArray(),StandardCharsets.UTF_8);}}finally{h.disconnect();}}
 public static String redact(String address){try{URI u=new URI(address);return u.getScheme()+"://"+u.getHost()+(u.getPort()==-1?"":":"+u.getPort())+"/[path hidden]";}catch(Exception e){return "[URL hidden]";}}
}
