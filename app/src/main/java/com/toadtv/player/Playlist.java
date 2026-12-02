package com.toadtv.player;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.regex.*;
import java.nio.charset.StandardCharsets;

public final class Playlist {
 public static final class Channel {
  public String name,id,group,logo,category; public boolean geoTagged; public String country; public String city="",state=""; public String customName="",customCity="",customState=""; public final ArrayList<String> urls=new ArrayList<>(); public final ArrayList<String> logoUrls=new ArrayList<>();
  Channel(String n,String i,String g,String l,String explicitCountry,String sourceCountry){name=n;id=i;group=g;logo=l;if(valid(l))logoUrls.add(l);country=country(i,explicitCountry,sourceCountry);category=classify(g,n,i,explicitCountry,sourceCountry);geoTagged=GeoAvailability.tagged(n);}
  Channel(String n,String i,String g,String l,String storedCountry,String storedCategory,String storedCity,String storedState,boolean storedGeo){name=n;id=i;group=g;logo=l;country=storedCountry;category=storedCategory;city=storedCity;state=storedState;geoTagged=storedGeo;}
  public String key(){return id.isEmpty()?name.toLowerCase(Locale.ROOT)+"|"+group.toLowerCase(Locale.ROOT):id.toLowerCase(Locale.ROOT);}
 }
  private static final String ABC_LOCAL="ABC Local Networks";
 private static final String CBS_LOCAL="CBS Local Networks";
 private static final String FOX_LOCAL="FOX Local Networks";
 private static final String NBC_LOCAL="NBC Local Networks";
 private static final String USA_LOCAL="USA Local Networks";
 private static final String NFL="NFL";
 private static final String NHL="NHL";
 private static final String MLB="MLB";
 private static final String NBA="NBA";
 private static final String SOCCER="Soccer";
 private static final String USA_SPORTS="USA Sports Networks";
 private static final String USA_ENTERTAINMENT="USA Entertainment";
 private static final String MOVIES="24/7 Movies";
 private static final String SHOWS="24/7 Shows";
 private static final String FOREIGN="Foreign";
 public static final String ADULTS="Adults Only";
 public static final String EVENTS="Live Events / PPV";
 public static final String[] CATEGORIES={ABC_LOCAL,CBS_LOCAL,FOX_LOCAL,NBC_LOCAL,USA_LOCAL,USA_ENTERTAINMENT,MLB,NBA,NFL,NHL,SOCCER,USA_SPORTS,EVENTS,MOVIES,SHOWS,FOREIGN,ADULTS,"Filtered"};
 private static final String[] LOCAL_AFFILIATES={ABC_LOCAL,CBS_LOCAL,FOX_LOCAL,NBC_LOCAL};
 private static final Pattern COUNTRY_ID=Pattern.compile("\\.([a-z]{2})(?:@[^ ]*)?$",Pattern.CASE_INSENSITIVE);
 private static final Pattern CALL_SIGN=Pattern.compile("(?i)(?:^|[^A-Za-z0-9])([WK][A-Z]{2,3})(?:[- ]?(?:DT|TV|LD|CD)(?:\\d+)?)?(?=$|[^A-Za-z0-9])");
 private static final Pattern NON_WORD=Pattern.compile("[^\\p{L}\\p{N}]+");
 private static String norm(String s){return " "+NON_WORD.matcher(s==null?"":s.toLowerCase(Locale.ROOT)).replaceAll(" ").trim()+" ";}
 private static boolean has(String normalized,String... terms){for(String term:terms)if(normalized.contains(" "+term+" "))return true;return false;}
 private static final Set<String> ISO_COUNTRIES=new HashSet<>(Arrays.asList(Locale.getISOCountries()));
 private static final Map<String,String> COUNTRY_NAMES=countryNames();
 private static Map<String,String> countryNames(){Map<String,String> result=new HashMap<>();for(String code:ISO_COUNTRIES)result.put(new Locale("",code).getDisplayCountry(Locale.ENGLISH).toUpperCase(Locale.ROOT),code);return result;}
 private static String countryCode(String v){
  if(v==null)return "";String c=v.trim().toUpperCase(Locale.ROOT);
  if(c.equals("USA")||c.equals("UNITED STATES")||c.equals("UNITED STATES OF AMERICA"))return "US";
  if(c.equals("UK"))return "GB";if(c.equals("LATAM")||c.equals("LATIN AMERICA")||c.equals("INTERNATIONAL"))return "ZZ";
  if(ISO_COUNTRIES.contains(c))return c;
  return COUNTRY_NAMES.getOrDefault(c,"");
 }
 private static String country(String id,String explicit,String sourceCountry){
  Matcher m=COUNTRY_ID.matcher(id==null?"":id);if(m.find()){String c=countryCode(m.group(1));if(!c.isEmpty())return c;}
  String c=countryCode(explicit);if(!c.isEmpty())return c;
  if(explicit!=null&&!explicit.trim().isEmpty()){Set<String> codes=new HashSet<>();for(String part:explicit.split("[,;|/]")){String code=countryCode(part);if(!code.isEmpty())codes.add(code);}if(codes.size()==1)return codes.iterator().next();if(codes.size()>1&&!codes.contains("US"))return "ZZ";}
  return countryCode(sourceCountry);
 }
 private static boolean regionalLabel(String g,String n){
  String both=(g+n).replace(" new mexico "," ").replace(" mexico beach "," ");
  if(has(both,"latin america","latin american","latam","lat am","latinoamerica","latinoamérica","américa latina","america latina","sudamerica","sudamérica","south america","central america","panregional","pan regional","caribbean feed","europe feed","asia feed","middle east feed","africa feed","international feed","international version","en vivo mexico","méxico","mexico","brasil","brazil","argentina","chile","colombia","peru","perú","ecuador","venezuela","uruguay","paraguay","bolivia","costa rica","guatemala","honduras","el salvador","nicaragua","panama","panamá","dominican republic","república dominicana","canada","australia","new zealand","united kingdom","ireland","india","pakistan","china","japan","south korea","philippines","indonesia","malaysia","thailand","vietnam","france","germany","italy","spain","portugal","turkey","russia","poland","ukraine","netherlands","belgium","sweden","norway","denmark","finland","greece","israel","saudi arabia","united arab emirates","egypt","south africa"))return true;
  return has(g,"foreign","international","uk","arabic","africa","asia","europe","caribbean","latin america","latam")||has(n,"bbc one","bbc two","bbc three","bbc four","itv","channel 4 uk","sky news uk","cbc","ctv","global news canada","abc australia","abc news australia","rté","nhk","dw","france 24","rai","tv5monde");
 }
 private static boolean foreign(String country,String g,String n){
  if(!country.isEmpty()&&!country.equals("US"))return true;
  // Regional feed labels override a broad US playlist hint, but not language alone.
  return regionalLabel(g,n);
 }
 public static void applyCountryMetadata(Channel c,String code){String normalized=countryCode(code);if(normalized.isEmpty())return;
  if(!normalized.equals("US")){c.country=normalized;if(!c.category.equals(ADULTS))c.category=FOREIGN;return;}
  if(c.country.isEmpty()){c.country="US";if(!c.category.equals(ADULTS))c.category=classify(c.group,c.name,c.id,"US","");}
 }
 private static final Map<String,Integer> AFFILIATES=affiliates();
 private static Map<String,Integer> affiliates(){
  Map<String,Integer> m=new HashMap<>();
  String[] groups={
   "WABC KABC WLS WPVI KGO KTRK WTVD KFSN WSB WFTV WPLG WCVB WTAE WJLA WMAR WXYZ KMGH KNXV WFAA KVUE KXTV KGTV KOMO KATU WTNH WISN WEWS WCPO WSYX WLOS WHAS WRTV WATE WBRZ WJXX WTVG KSTP KAKE KTUL KOCO KETV",
   "WCBS KCBS WBBM KYW KPIX KHOU WTSP WFOR WBZ WUSA WJZ WWJ WKRC WOIO WTKR WTVR WNCN WBTV WSPA WLTX WREG WTVF WLKY WDJT WCCO KCCI KCTV KMOV KOTV KWTV KMTV KLAS KPHO KOLD KOVR KREM KBOI KUTV KIRO KOIN KFMB WPEC WINK WKMG WJHL KDKA",
   "WNYW KTTV WFLD WTXF KTVU KRIV WTTG WFXT WAGA WOFL WSVN WJBK KSAZ KDFW KCPQ KMSP WTVT KDVR KSTU KSWB KTXL KOKH WXIN WITI WJW WDAF KTVI WBRC WHBQ WDRB WZTV WGHP WRAZ KPTV",
   "WNBC KNBC WMAQ WCAU KNTV KPRC WRC WBTS WXIA WESH WTVJ WDIV KPNX KXAS KING KARE WFLA KUSA KSL KNSD KCRA KFOR WTHR WTMJ WKYC KSHB KSDK WVTM WMC WAVE WSMV WCNC WRAL WIS WDSU"
  };for(int i=0;i<groups.length;i++)for(String call:groups[i].split(" "))m.put(call,i);return m;
 }
 private static int affiliate(String name,String id){for(String v:new String[]{name,id}){Matcher m=CALL_SIGN.matcher(v);while(m.find()){Integer a=AFFILIATES.get(m.group(1).toUpperCase(Locale.ROOT));if(a!=null)return a;}}return -1;}
 private static boolean localCall(String name,String id){return Pattern.compile("\\b[WK][A-Z]{2,3}-(?i:DT|TV|LD|CD)(?:\\d+)?\\b").matcher(name+" "+id).find() || Pattern.compile("\\b[WK][A-Z]{2,3} (?:DT|TV|LD|CD)(?:\\d+)?\\b").matcher(name).find() && !norm(name).trim().equals("kids tv");}
 private static final Map<String,String> STATION_MARKETS=stationMarkets();
 private static Map<String,String> stationMarkets(){
  Map<String,String> m=new HashMap<>();
  String[] rows={
   "New York, NY|WABC WCBS WNYW WNBC WPIX WWOR",
   "Los Angeles, CA|KABC KCBS KTTV KNBC KTLA KCAL",
   "Chicago, IL|WLS WBBM WFLD WMAQ WGN",
   "Philadelphia, PA|WPVI KYW WTXF WCAU",
   "San Francisco, CA|KGO KPIX KTVU KNTV KRON",
   "Houston, TX|KTRK KHOU KRIV KPRC",
   "Atlanta, GA|WSB WAGA WXIA WANF WPCH",
   "Orlando, FL|WFTV WKMG WOFL WESH WRDQ",
   "Miami, FL|WPLG WFOR WSVN WTVJ",
   "Boston, MA|WCVB WBZ WFXT WBTS WHDH",
   "Washington, DC|WJLA WUSA WTTG WRC",
   "Detroit, MI|WXYZ WWJ WJBK WDIV",
   "Dallas, TX|WFAA KDFW KXAS KTVT",
   "Phoenix, AZ|KNXV KPHO KSAZ KPNX",
   "Seattle, WA|KOMO KIRO KCPQ KING",
   "Minneapolis, MN|KSTP WCCO KMSP KARE",
   "Tampa, FL|WFTS WTSP WTVT WFLA",
   "Denver, CO|KMGH KCNC KDVR KUSA",
   "San Diego, CA|KGTV KFMB KSWB KNSD",
   "Sacramento, CA|KXTV KOVR KTXL KCRA",
   "Portland, OR|KATU KOIN KPTV KGW",
   "Pittsburgh, PA|WTAE KDKA WPXI",
   "Baltimore, MD|WMAR WJZ WBFF WBAL",
   "Cleveland, OH|WEWS WOIO WJW WKYC",
   "Cincinnati, OH|WCPO WKRC WXIX WLWT",
   "Columbus, OH|WSYX WBNS WTTE WCMH",
   "Indianapolis, IN|WRTV WTTV WXIN WTHR",
   "Milwaukee, WI|WISN WDJT WITI WTMJ",
   "Kansas City, MO|KMBC KCTV WDAF KSHB",
   "St. Louis, MO|KDNL KMOV KTVI KSDK",
   "Nashville, TN|WKRN WTVF WZTV WSMV",
   "Memphis, TN|WATN WREG WHBQ WMC",
   "Louisville, KY|WHAS WLKY WDRB WAVE",
   "Charlotte, NC|WSOC WBTV WJZY WCNC",
   "Raleigh, NC|WTVD WNCN WRAZ WRAL",
   "Greensboro, NC|WXLV WFMY WGHP WXII",
   "Richmond, VA|WRIC WTVR WRLH WWBT",
   "Norfolk, VA|WVEC WTKR WVBT WAVY",
   "Jacksonville, FL|WJXX WJAX WFOX WTLV",
   "West Palm Beach, FL|WPBF WPEC WFLX WPTV",
   "Fort Myers, FL|WZVN WINK WFTX WBBH",
   "Birmingham, AL|WBMA WIAT WBRC WVTM",
   "New Orleans, LA|WGNO WWL WVUE WDSU",
   "Baton Rouge, LA|WBRZ WAFB WGMB WVLA",
   "Knoxville, TN|WATE WVLT WTNZ WBIR",
   "Asheville, NC|WLOS",
   "Spartanburg, SC|WSPA",
   "Columbia, SC|WOLO WLTX WACH WIS",
   "Oklahoma City, OK|KOCO KWTV KOKH KFOR",
   "Tulsa, OK|KTUL KOTV KOKI KJRH",
   "Omaha, NE|KETV KMTV KPTM WOWT",
   "Des Moines, IA|WOI KCCI KDSM WHO",
   "Wichita, KS|KAKE KWCH KSAS KSNW",
   "Las Vegas, NV|KTNV KLAS KVVU KSNV",
   "Salt Lake City, UT|KTVX KUTV KSTU KSL",
   "Tucson, AZ|KGUN KOLD KMSB KVOA",
   "Fresno, CA|KFSN KGPE KMPH KSEE",
   "Austin, TX|KVUE KEYE KTBC KXAN",
   "Spokane, WA|KXLY KREM KAYU KHQ",
   "Boise, ID|KIVI KBOI KNIN KTVB",
   "Toledo, OH|WTVG WTOL WUPW WNWO",
   "New Haven, CT|WTNH",
   "Hartford, CT|WFSB WTIC WVIT",
   "Johnson City, TN|WJHL",
   "Albuquerque, NM|KOAT KRQE KOB KASA", "El Paso, TX|KVIA KDBC KFOX KTSM", "San Antonio, TX|KSAT KENS KABB WOAI", "Honolulu, HI|KITV KGMB KHON KHNL", "Buffalo, NY|WKBW WIVB WUTV WGRZ", "Rochester, NY|WHAM WROC WUHF WHEC", "Syracuse, NY|WSYR WTVH WSYT WSTM", "Albany, NY|WTEN WRGB WXXA WNYT", "Providence, RI|WLNE WPRI WNAC WJAR", "Little Rock, AR|KATV KTHV KLRT KARK", "Jackson, MS|WAPT WJTV WDBD WLBT", "Mobile, AL|WEAR WKRG WALA WPMI", "Huntsville, AL|WAAY WHNT WZDX WAFF", "Chattanooga, TN|WTVC WDEF WDSI WRCB", "Savannah, GA|WJCL WTOC WTGS WSAV", "Augusta, GA|WJBF WRDW WFXG WAGT", "Charleston, SC|WCIV WCSC WTAT WCBD", "Greenville, SC|WYFF WHNS", "Dayton, OH|WKEF WHIO WRGT WDTN", "Grand Rapids, MI|WZZM WWMT WXMI WOOD", "Flint, MI|WJRT WNEM WSMH WEYI", "Madison, WI|WKOW WISC WMSN WMTV", "Green Bay, WI|WBAY WFRV WLUK WGBA", "Colorado Springs, CO|KRDO KKTV KXRM KOAA", "Reno, NV|KOLO KTVN KRXI KRNV", "Anchorage, AK|KIMO KYES KTBY KTUU", "Portland, ME|WMTW WGME WPFO WCSH", "Burlington, VT|WVNY WCAX WFFF WPTZ", "Sioux Falls, SD|KSFY KELO KTTW KDLT", "Fargo, ND|WDAY KXJB KVRR KVLY", "Lincoln, NE|KLKN KOLN KFXL", "Lubbock, TX|KAMC KLBK KJTV KCBD", "Corpus Christi, TX|KIII KZTV KSCC KRIS", "Bakersfield, CA|KERO KBAK KBFX KGET"
  };
  for(String row:rows){String[] parts=row.split("\\|",2);for(String call:parts[1].split(" "))m.put(call,parts[0]);}return m;
 }
 private static String overrideCategory(String name,String id){
 String n=norm(name),k=networkKey(id.split("@",2)[0].replaceFirst("(?i)\\.us$",""));
 if(has(n,"kptv")||k.equals("kptv")||k.equals("kptvdt"))return FOX_LOCAL;
 if(has(n,"telemundo")||k.startsWith("telemundo"))return USA_LOCAL;
 for(String brand:new String[]{"moviesphere","cinemax","hallmark mystery","hallmark movies and mysteries","ifc","paramount network","syfy","adult swim","cartoon network","game show network","gsn","we tv"}){
 if(has(n,brand)||k.equals(networkKey(brand)))return USA_ENTERTAINMENT;
 }return "";
 }
 private static int broadcastNetwork(String name,String id){
  String n=norm(GeoAvailability.clean(name)).trim();
  String key=id.split("@",2)[0].replaceFirst("(?i)\\.us$","").toLowerCase(Locale.ROOT);
  String[] networks={"abc","cbs","fox","nbc"};
  for(int i=0;i<networks.length;i++){
   String b=networks[i];
   if(key.equals(b)||n.matches("(?:(?:us|usa) )?"+b+"(?: (?:hd|fhd|uhd|4k|720p|1080p|east|west|us|usa|network|national))*"))return i;
   if(n.startsWith(b+" ")&&!has(" "+n+" ","news","sports","business","weather","soul","nation","family","reality","spark","life","movie","movies","deportes","college","plus")){
    if(n.matches(b+" [0-9]+.*")||!namedMarket(name).isEmpty())return i;
   }
  }return -1;
 }
 private static String namedMarket(String name){
  String n=norm(name);String best="";
  Matcher explicit=Pattern.compile("(?i)([A-Za-z][A-Za-z .’\\x27-]{2,40}),\\s*(AL|AK|AZ|AR|CA|CO|CT|DE|DC|FL|GA|HI|ID|IL|IN|IA|KS|KY|LA|ME|MD|MA|MI|MN|MS|MO|MT|NE|NV|NH|NJ|NM|NY|NC|ND|OH|OK|OR|PA|RI|SC|SD|TN|TX|UT|VT|VA|WA|WV|WI|WY)\\b").matcher(name);
  if(explicit.find()){String city=explicit.group(1).trim().replaceFirst("(?i)^(?:(?:US|USA|ABC|CBS|FOX|NBC|Telemundo)\\s+)+","");return city+", "+explicit.group(2).toUpperCase(Locale.ROOT);}
  for(String market:new HashSet<>(STATION_MARKETS.values())){
   String city=market.split(",")[0];String cityNorm=norm(city).trim();
   if(has(n,cityNorm)&&city.length()>best.split(",")[0].length())best=market;
  }return best;
 }
 private static String stationMarket(Channel c){
  for(String value:new String[]{c.id,c.name}){Matcher matcher=CALL_SIGN.matcher(value);while(matcher.find()){String market=STATION_MARKETS.get(matcher.group(1).toUpperCase(Locale.ROOT));if(market!=null)return market;}}
  return namedMarket(c.name+" "+c.group);
 }
 // Alphabetical by full state name (not postal abbreviation); DC is included.
 public static final String[] STATE_CODES="AL AK AZ AR CA CO CT DE DC FL GA HI ID IL IN IA KS KY LA ME MD MA MI MN MS MO MT NE NV NH NJ NM NY NC ND OH OK OR PA RI SC SD TN TX UT VT VA WA WV WI WY".split(" ");
 public static final String[] STATE_NAMES={"Alabama","Alaska","Arizona","Arkansas","California","Colorado","Connecticut","Delaware","District of Columbia","Florida","Georgia","Hawaii","Idaho","Illinois","Indiana","Iowa","Kansas","Kentucky","Louisiana","Maine","Maryland","Massachusetts","Michigan","Minnesota","Mississippi","Missouri","Montana","Nebraska","Nevada","New Hampshire","New Jersey","New Mexico","New York","North Carolina","North Dakota","Ohio","Oklahoma","Oregon","Pennsylvania","Rhode Island","South Carolina","South Dakota","Tennessee","Texas","Utah","Vermont","Virginia","Washington","West Virginia","Wisconsin","Wyoming"};
 private static final Map<String,Integer> STATE_ORDER=stateOrder();
 private static Map<String,Integer> stateOrder(){Map<String,Integer> order=new HashMap<>();String[] codes=STATE_CODES;for(int i=0;i<codes.length;i++)order.put(codes[i],i);return order;}
 public static boolean localCategory(String category){return category!=null&&category.endsWith("Local Networks");}
 public static String[] channelLocation(Channel c){
  if(STATE_ORDER.containsKey(c.customState)&&!c.customCity.isEmpty())return new String[]{c.customState,c.customCity};
  String state=c.state==null?"":c.state.trim().toUpperCase(Locale.ROOT).replaceFirst("^US-",""),city=c.city==null?"":c.city.trim();
  if(!STATE_ORDER.containsKey(state)||city.isEmpty()){String market=stationMarket(c);int comma=market.lastIndexOf(", ");if(comma>=0){String fallback=market.substring(comma+2);if(!STATE_ORDER.containsKey(state)){state=fallback;if(city.isEmpty())city=market.substring(0,comma);}else if(state.equals(fallback)&&city.isEmpty())city=market.substring(0,comma);}}
  return new String[]{state,city};
 }
 public static void sortLocalChannels(List<Channel> channels){
  Map<Channel,String[]> locations=new IdentityHashMap<>();for(Channel c:channels)locations.put(c,channelLocation(c));
  Collections.sort(channels,(a,b)->{String[] x=locations.get(a),y=locations.get(b);int ar=STATE_ORDER.containsKey(x[0])?STATE_ORDER.get(x[0]):Integer.MAX_VALUE,br=STATE_ORDER.containsKey(y[0])?STATE_ORDER.get(y[0]):Integer.MAX_VALUE;int cmp=Integer.compare(ar,br);if(cmp!=0)return cmp;if(ar!=Integer.MAX_VALUE){if(x[1].isEmpty()!=y[1].isEmpty())return x[1].isEmpty()?1:-1;cmp=x[1].compareToIgnoreCase(y[1]);if(cmp!=0)return cmp;}cmp=channelName(a).compareToIgnoreCase(channelName(b));return cmp!=0?cmp:a.key().compareToIgnoreCase(b.key());});
 }
 public static String channelName(Channel c){return c.customName.isEmpty()?c.name:c.customName;}
 public static String localName(Channel c,String name){
  if(!c.customName.isEmpty())name=c.customName;
  if(!localCategory(c.category)&&c.customState.isEmpty())return name;
  String[] loc=channelLocation(c);String location=STATE_ORDER.containsKey(loc[0])&&!loc[1].isEmpty()?loc[1]+", "+loc[0]:"";
  if(location.isEmpty())return name;
  if(name.toLowerCase(Locale.ROOT).contains(location.toLowerCase(Locale.ROOT)))return name;
  return name+" ("+location+")";
 }
 public static void applyLocation(Channel c,String city,String subdivision){
  if(city==null||city.trim().isEmpty()||subdivision==null||!subdivision.toUpperCase(Locale.ROOT).matches("(?:US-)?[A-Z]{2}"))return;
  c.city=city.trim();c.state=subdivision.toUpperCase(Locale.ROOT).replaceFirst("^US-","");
 }
 public static String classify(String group,String name){return classify(group,name,"","","");}
 public static String classify(String group,String name,String id,String explicitCountry,String sourceCountry){
  String g=norm(group),n=norm(GeoAvailability.clean(name)),c=country(id,explicitCountry,sourceCountry),both=g+n;
  if(has(g,"adult","adults only","adult only","xxx","18 plus","18+","porn","erotic")||has(n,"adults only","adult only","xxx","18 plus")||g.trim().equals("18")||has(g,"nsfw"))return ADULTS;
  if(foreign(c,g,n))return FOREIGN;
  String override=overrideCategory(name,id);if(!override.isEmpty())return override;
  if(has(both,"ppv","pay per view","live events","live event","event feeds","special events"))return EVENTS;
  // Explicit foreign-country evidence takes precedence over US brands and league categories.
  if(has(n,"nfl","nflnetwork","nfl redzone","nfl red zone","national football league")||has(g,"nfl","national football league"))return NFL;
  if(has(n,"nhl","nhlnetwork","national hockey league")||has(g,"nhl","national hockey league"))return NHL;
  if(has(n,"mlb","mlbnetwork","major league baseball")||has(g,"mlb","major league baseball"))return MLB;
  if(has(n,"nba","nbatv","nba tv","national basketball association","wnba")||has(g,"nba","wnba","national basketball association"))return NBA;
  if(has(both,"soccer","futbol","fútbol","premier league","la liga","bundesliga","serie a","ligue 1","uefa","fifa","mls","nwsl","champions league"))return SOCCER;
  if(has(both,"sport","sports","espn","espn2","espnu","fs1","fs2","foxsports","fox sports","cbs sports","nbc sports","bein sports","golf","tennis","racing","motorsport","wrestling","mma","ufc","football","hockey","baseball","basketball","cricket","rugby","nascar","sportsnet","nflpa","acc network","sec network","big ten network","bally sports","fan duel sports","fanduel sports"))return USA_SPORTS;
  boolean national=has(n,"abc news live","abc news","abcnews","cbs news","cbsnews","cbs sports","fox news","foxnews","fox business","foxbusiness","fox weather","foxweather","fox soul","nbc news","nbcnews","nbc news now","msnbc","cnbc","abc family","abc spark","cbs reality","fox nation");
  int a=affiliate(name,id);
  if(!national){int network=broadcastNetwork(name,id);if(network>=0)return LOCAL_AFFILIATES[network];}
  boolean local=has(g,"local","locals","local networks","local news","regional","affiliate","affiliates")||has(n,"local","affiliate")||localCall(name,id);
  if(!national&&a>=0)return LOCAL_AFFILIATES[a];
  if(!national&&(local||n.matches(".*\\b(?:abc|cbs|fox|nbc)\\s+[0-9]+(?:\\s+.*)?"))){
   if(has(n,"abc")||has(g,"abc local networks","abc locals"))return ABC_LOCAL;
   if(has(n,"cbs")||has(g,"cbs local networks","cbs locals"))return CBS_LOCAL;
   if(has(n,"fox")||has(g,"fox local networks","fox locals"))return FOX_LOCAL;
   if(has(n,"nbc")||has(g,"nbc local networks","nbc locals"))return NBC_LOCAL;
   if(local)return USA_LOCAL;
  }
  boolean continuous=has(both,"24 7","247","24x7","24 7 movies","24 7 shows","24 hour","24 hours");
  if(has(g,"movie","movies","cinema","film","films","24 7 movies")||has(n,"movie","movies","cinema","film channel","24 7 movies")||(continuous&&has(both,"film","films")))return MOVIES;
  if(has(g,"series","tv series","shows","24 7 shows","sitcom","soap","telenovela")||has(n,"24 7 shows","tv series")||(continuous&&!has(both,"news","weather","music","radio")))return SHOWS;
  return USA_ENTERTAINMENT;
 }
 private static final Set<String> US_NETWORKS=new HashSet<>(Arrays.asList(("ABC|CBS|NBC|FOX|PBS|PBS Kids|PBS World|World Channel|Create TV|Court TV|CourtTV|WeatherNation|Bloomberg Television|Bloomberg|NASA TV|NASA TV Public|The Word Network|3ABN|Three Angels Broadcasting Network|CW|The CW|MyNetworkTV|ION|Ion Television|MeTV|MeTV Toons|Antenna TV|Cozi TV|Bounce TV|Grit|Laff|Start TV|H and I|Heroes and Icons|Dabl|Comet|Charge|TBD|Rewind TV|Catchy Comedy|Movies!|This TV|Telemundo|Univision|UniMas|Estrella TV|Azteca America|CNN|CNN International US|HLN|Fox News|Fox Business|MSNBC|CNBC|Newsmax|NewsNation|Weather Channel|The Weather Channel|CSPAN|CSPAN2|CSPAN3|BBC America|A&E|AMC|BET|BET Her|Bravo|Cartoon Network|Adult Swim|Comedy Central|Discovery|Discovery Channel|TLC|HGTV|Food Network|Travel Channel|Animal Planet|History|History Channel|Lifetime|Lifetime Movie Network|LMN|Hallmark Channel|Hallmark Mystery|Hallmark Family|Disney Channel|Disney Junior|Disney XD|Nickelodeon|Nick Jr|Nicktoons|TeenNick|Freeform|FX|FXX|FXM|USA Network|TNT|TBS|truTV|Syfy|Paramount Network|MTV|MTV2|VH1|CMT|TV Land|Oxygen|E!|OWN|WE tv|Sundance TV|IFC|TCM|Turner Classic Movies|National Geographic|Nat Geo Wild|Smithsonian Channel|Science Channel|Investigation Discovery|ID|American Heroes Channel|Destination America|Cooking Channel|DIY Network|Magnolia Network|Game Show Network|GSN|QVC|QVC2|HSN|ESPN|ESPN2|ESPNU|ESPNews|ESPN Deportes|FS1|FS2|Fox Sports 1|Fox Sports 2|CBS Sports Network|Golf Channel|Tennis Channel|NFL Network|NFL RedZone|NBA TV|MLB Network|NHL Network|SEC Network|ACC Network|Big Ten Network|FanDuel Sports Network|YES Network|MSG|Altitude Sports|NESN|SNY|Marquee Sports Network|Bally Sports|NBC Sports Bay Area|NBC Sports Boston|NBC Sports California|NBC Sports Philadelphia|NBC Sports Chicago|ESPN U|HBO|HBO2|HBO Comedy|HBO Family|HBO Signature|HBO Zone|Cinemax|MoreMax|Showtime|Starz|Starz Encore|MGM+|Epix|OAN|One America News|The CW Plus|TV One|UPtv|Great American Family|INSP|RFD TV|TBN|Daystar|EWTN|MotorTrend|Outdoor Channel|Sportsman Channel").toLowerCase(Locale.ROOT).split("\\|")));
 private static final Set<String> US_NETWORK_KEYS=new HashSet<>();
 static {for(String network:US_NETWORKS)US_NETWORK_KEYS.add(networkKey(network));}
 private static String networkKey(String value){return value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]","");}
 public static boolean realUsChannel(Channel c){
  if(c.category.equals(EVENTS))return true;
  String n=norm(c.name),g=norm(c.group);
  if((c.category.equals(MOVIES)||c.category.equals(SHOWS))&&has(n+g,"24 7","247","24x7","24 hour","24 hours"))return true;
  if(c.category.equals(FOREIGN)||c.category.equals(ADULTS)||(!c.country.isEmpty()&&!c.country.equals("US")))return false;
  if(has(n,"webcam","camera","test stream","promo","trailer","radio","podcast","youtube","twitch","shopping demo","placeholder","offline"))return false;
  if(!overrideCategory(c.name,c.id).isEmpty())return true;
  if((c.category.endsWith("Local Networks")&&!stationMarket(c).isEmpty())||affiliate(c.name,c.id)>=0||broadcastNetwork(c.name,c.id)>=0)return true;
  if("US".equals(c.country)&&localCall(c.name,c.id))return true;
  String id=c.id.split("@",2)[0].replaceFirst("(?i)\\.us$","");
  String name=GeoAvailability.clean(c.name).replaceAll("(?i)\\b(?:HD|FHD|UHD|[248]K|(?:480|576|720|1080|1440|2160|4320)[pi](?:24|25|30|50|60|120)?|(?:24|25|30|50|60|120)\\s*FPS|HEVC|H[ .]?26[45]|AVC|HDR10|HDR|east|west)\\b","").replaceAll("\\[[^]]*\\]|\\([^)]*\\)","").trim();
  String nk=networkKey(name),ik=networkKey(id);
  return US_NETWORK_KEYS.contains(nk)||US_NETWORK_KEYS.contains(ik);
 }
 private static int rank(String c){if(c.equals(ADULTS))return 100;if(c.equals(EVENTS))return 96;if(c.equals(FOREIGN))return 99;for(String local:LOCAL_AFFILIATES)if(c.equals(local))return 90;if(c.equals(MLB)||c.equals(NBA)||c.equals(NFL)||c.equals(NHL)||c.equals(SOCCER))return 95;if(c.equals(USA_LOCAL))return 65;if(c.equals(USA_SPORTS))return 60;if(c.equals(MOVIES)||c.equals(SHOWS))return 55;return 0;}
 static final Pattern ATTR=Pattern.compile("([\\w-]+)=\"([^\"]*)\"");
 static Map<String,String> attrs(String line){Map<String,String> a=new HashMap<>();Matcher m=ATTR.matcher(line);while(m.find())a.put(m.group(1).toLowerCase(Locale.ROOT),m.group(2));return a;}
 static String attr(Map<String,String> a,String key){String v=a.get(key);return v==null?"":v;}
 static int comma(String line){boolean q=false;for(int i=0;i<line.length();i++){char c=line.charAt(i);if(c=='\"')q=!q;if(c==','&&!q)return i;}return -1;}
 public static boolean valid(String s){try{URI u=new URI(s);return ("https".equalsIgnoreCase(u.getScheme())||"http".equalsIgnoreCase(u.getScheme()))&&u.getHost()!=null&&u.getUserInfo()==null;}catch(Exception e){return false;}}
 public static List<Channel> parse(String text) throws IOException {return parse(text,"");}
 public static List<Channel> parse(String text,String sourceCountry) throws IOException {
  ArrayList<Channel> out=new ArrayList<>(); BufferedReader r=new BufferedReader(new StringReader(text));String l;Channel c=null;while((l=r.readLine())!=null){l=l.trim();if(l.startsWith("#EXTINF:")){int p=comma(l);Map<String,String>a=attrs(p<0?l:l.substring(0,p));String n=p<0?attr(a,"tvg-name"):l.substring(p+1).trim();String g=attr(a,"group-title");c=new Channel(n.isEmpty()?"Unnamed":n,attr(a,"tvg-id"),g.isEmpty()?"Other":g,attr(a,"tvg-logo"),attr(a,"tvg-country").isEmpty()?attr(a,"country"):attr(a,"tvg-country"),sourceCountry);applyLocation(c,attr(a,"tvg-city").isEmpty()?attr(a,"city"):attr(a,"tvg-city"),attr(a,"tvg-state").isEmpty()?attr(a,"subdivision"):attr(a,"tvg-state"));if("true".equalsIgnoreCase(attr(a,"is_nsfw"))||"true".equalsIgnoreCase(attr(a,"tvg-nsfw"))||"1".equals(attr(a,"is_nsfw")))c.category=ADULTS;}else if(c!=null&&!l.isEmpty()&&!l.startsWith("#")){if(valid(l)){c.urls.add(l);out.add(c);}c=null;}}return out;
 }
 private static int root(int[] parent,int i){while(parent[i]!=i){parent[i]=parent[parent[i]];i=parent[i];}return i;}
 private static void join(int[] parent,int a,int b){int x=root(parent,a),y=root(parent,b);if(x!=y)parent[Math.max(x,y)]=Math.min(x,y);}
 public static List<Channel> merge(List<Channel> input){
  int[] parent=new int[input.size()];Map<String,Integer> identities=new HashMap<>(),streams=new HashMap<>();
  for(int i=0;i<input.size();i++){parent[i]=i;Channel c=input.get(i);String identity=c.id.isEmpty()?"name:"+norm(GeoAvailability.clean(c.name))+"|"+c.country:"id:"+c.id.toLowerCase(Locale.ROOT);Integer old=identities.putIfAbsent(identity,i);if(old!=null)join(parent,old,i);for(String u:c.urls){old=streams.putIfAbsent(u,i);if(old!=null)join(parent,old,i);}}
  Map<Integer,Channel> m=new LinkedHashMap<>();for(int i=0;i<input.size();i++){Channel c=input.get(i);int key=root(parent,i);Channel old=m.get(key);if(old==null)m.put(key,c);else{for(String u:c.urls)if(!old.urls.contains(u))old.urls.add(u);old.geoTagged|=c.geoTagged;if(!valid(old.logo)&&valid(c.logo))old.logo=c.logo;for(String art:c.logoUrls)if(!old.logoUrls.contains(art))old.logoUrls.add(art);if(old.country.isEmpty()||("US".equals(old.country)&&!c.country.isEmpty()&&!"US".equals(c.country)))old.country=c.country;if(old.city.isEmpty()){String market=stationMarket(c);if(!c.city.isEmpty()){old.city=c.city;old.state=c.state;}else if(!market.isEmpty()){String[] loc=market.split(", ",2);old.city=loc[0];old.state=loc[1];}}if(rank(c.category)>rank(old.category))old.category=c.category;String forced=overrideCategory(old.name,old.id);if(forced.isEmpty())forced=overrideCategory(c.name,c.id);if(!forced.isEmpty()&&!old.category.equals(FOREIGN)&&!old.category.equals(ADULTS))old.category=forced;}}
  ArrayList<Channel> a=new ArrayList<>(m.values());Collections.sort(a,(x,y)->x.name.compareToIgnoreCase(y.name));return a;
 }
 public static String download(String address,int max) throws IOException {if(!valid(address))throw new IOException("Invalid HTTP(S) URL");HttpURLConnection h=(HttpURLConnection)new URL(address).openConnection();long deadline=System.nanoTime()+java.util.concurrent.TimeUnit.SECONDS.toNanos(18);h.setConnectTimeout(5000);h.setReadTimeout(5000);h.setInstanceFollowRedirects(true);h.setRequestProperty("User-Agent","ToadTV/0.2.21");try{int code=h.getResponseCode();if(code!=200)throw new IOException("HTTP "+code);try(InputStream raw=h.getInputStream();InputStream in=address.endsWith(".gz")?new java.util.zip.GZIPInputStream(raw):raw;ByteArrayOutputStream o=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(Thread.currentThread().isInterrupted()||System.nanoTime()>deadline)throw new IOException("Download deadline exceeded");if(o.size()+n>max)throw new IOException("Download too large");o.write(b,0,n);}return new String(o.toByteArray(),StandardCharsets.UTF_8);}}finally{h.disconnect();}}
 public static String redact(String address){try{URI u=new URI(address);return u.getScheme()+"://"+u.getHost()+(u.getPort()==-1?"":":"+u.getPort())+"/[path hidden]";}catch(Exception e){return "[URL hidden]";}}
}
