package com.toadtv.player;
import android.content.Context;
import java.io.*;
import java.net.*;
import java.text.*;
import java.util.*;
import org.json.*;

final class NflMatchData {
 static final String ESPN="https://site.api.espn.com/apis/site/v2/sports/football/nfl/";
 static final String CSV="https://raw.githubusercontent.com/nflverse/nfldata/master/data/games.csv";
 static final String CSV2="https://github.com/nflverse/nflverse-data/releases/download/schedules/games.csv";
 static final TimeZone ET=TimeZone.getTimeZone("America/New_York");
 static final String CACHE="nfl_schedule_v2";
 static final Map<String,String> TEAM=new HashMap<>();
 static {String[] pairs={"ARI:22","ATL:1","BAL:33","BUF:2","CAR:29","CHI:3","CIN:4","CLE:5","DAL:6","DEN:7","DET:8","GB:9","HOU:34","IND:11","JAX:30","KC:12","LA:14","LAR:14","LAC:24","LV:13","MIA:15","MIN:16","NE:17","NO:18","NYG:19","NYJ:20","PHI:21","PIT:23","SEA:26","SF:25","TB:27","TEN:10","WAS:28","WSH:28"};for(String pair:pairs){String[] a=pair.split(":");TEAM.put(a[0],a[1]);}}
 static final class Game {
  String id="",name="",detail="",network="",away="",home="",awayId="",homeId="",stadium="",roof="",spread="",total="",source="";
  long order; boolean indoor,roofKnown;
  double lat=Double.NaN,lon=Double.NaN;
  JSONObject json()throws JSONException {JSONObject o=new JSONObject();o.put("id",id);o.put("name",name);o.put("detail",detail);o.put("network",network);o.put("away",away);o.put("home",home);o.put("awayId",awayId);o.put("homeId",homeId);o.put("stadium",stadium);o.put("roof",roof);o.put("spread",spread);o.put("total",total);o.put("source",source);o.put("order",order);o.put("indoor",indoor);o.put("roofKnown",roofKnown);if(!Double.isNaN(lat)&&!Double.isNaN(lon)){o.put("lat",lat);o.put("lon",lon);}return o;}
  static Game read(JSONObject o){Game g=new Game();g.id=o.optString("id");g.name=o.optString("name");g.detail=o.optString("detail");g.network=o.optString("network");g.away=o.optString("away");g.home=o.optString("home");g.awayId=o.optString("awayId");g.homeId=o.optString("homeId");g.stadium=o.optString("stadium");g.roof=o.optString("roof");g.spread=o.optString("spread");g.total=o.optString("total");g.source=o.optString("source");g.order=o.optLong("order");g.indoor=o.optBoolean("indoor");g.roofKnown=o.optBoolean("roofKnown");g.lat=o.optDouble("lat",Double.NaN);g.lon=o.optDouble("lon",Double.NaN);return g;}
 }
 static final class Schedule {final List<Game> games;final String label;Schedule(List<Game> g,String l){games=g;label=l;}}
 static String error(Exception e){String m=e.getMessage();return m==null?e.getClass().getSimpleName():m.substring(0,Math.min(140,m.length()));}
 static String get(String url,int cap)throws Exception{
  HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();c.setConnectTimeout(7000);c.setReadTimeout(10000);c.setRequestProperty("User-Agent","ToadTV/0.2.87 Android");c.setRequestProperty("Accept","application/json,text/csv,text/plain,*/*");c.setInstanceFollowRedirects(true);
  try{int code=c.getResponseCode();if(code!=200)throw new IOException("HTTP "+code);ByteArrayOutputStream bytes=new ByteArrayOutputStream();try(InputStream in=c.getInputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(bytes.size()+n>cap)throw new IOException("Response too large");bytes.write(b,0,n);}}return bytes.toString("UTF-8");}finally{c.disconnect();}
 }
 static JSONObject json(String url)throws Exception{return new JSONObject(get(url,12000000));}
 static JSONObject obj(JSONObject o,String k){JSONObject x=o==null?null:o.optJSONObject(k);return x==null?new JSONObject():x;}
 static JSONArray arr(JSONObject o,String k){JSONArray x=o==null?null:o.optJSONArray(k);return x==null?new JSONArray():x;}
 static String text(JSONObject o,String k){if(o==null||o.isNull(k))return "";return o.optString(k,"");}
 static String fmt(long time,String pattern,TimeZone zone){SimpleDateFormat f=new SimpleDateFormat(pattern,Locale.US);f.setTimeZone(zone);return f.format(new Date(time));}
 static long parse(String s,String pattern,TimeZone zone)throws Exception{SimpleDateFormat f=new SimpleDateFormat(pattern,Locale.US);f.setTimeZone(zone);f.setLenient(false);return f.parse(s).getTime();}
 static long iso(String raw)throws Exception{String x=raw.replaceFirst("\\.[0-9]+Z$","Z");return parse(x,x.length()>17?"yyyy-MM-dd'T'HH:mm:ss'Z'":"yyyy-MM-dd'T'HH:mm'Z'",TimeZone.getTimeZone("UTC"));}
 static String kickoff(Game g){return fmt(g.order,"EEE MMM d • h:mm a z",TimeZone.getDefault());}
 static String append(String a,String b){return b==null||b.isEmpty()?a:a.isEmpty()?b:a+" • "+b;}
 static List<Game> cached(Context c){ArrayList<Game> out=new ArrayList<>();try{JSONArray rows=new JSONArray(c.getSharedPreferences(CACHE,0).getString("games","[]"));long now=System.currentTimeMillis();for(int i=0;i<rows.length();i++){Game g=Game.read(rows.getJSONObject(i));if(g.order>=now-4*3600000L&&g.order<=now+8*86400000L)out.add(g);}}catch(Exception ignored){}return out;}
 static void cache(Context c,List<Game> rows){try{JSONArray a=new JSONArray();for(Game g:rows)a.put(g.json());c.getSharedPreferences(CACHE,0).edit().putString("games",a.toString()).putLong("updated",System.currentTimeMillis()).apply();}catch(Exception ignored){}}
 static Schedule schedule(Context c)throws Exception{
  long now=System.currentTimeMillis();String from=fmt(now,"yyyyMMdd",ET),to=fmt(now+7*86400000L,"yyyyMMdd",ET);
  List<Game> games=new ArrayList<>();String errors="";
  try{games=espn(ESPN+"scoreboard?dates="+from+"-"+to+"&limit=100",now);}catch(Exception e){errors="ESPN "+error(e);}
  if(games.isEmpty())try{games=espn(ESPN+"scoreboard?limit=100",now);}catch(Exception e){errors=append(errors,"ESPN default "+error(e));}
  if(games.isEmpty())for(String url:new String[]{CSV,CSV2}){try{games=csvSchedule(get(url,8000000),now);if(!games.isEmpty())break;}catch(Exception e){errors=append(errors,"nflverse "+error(e));}}
  if(games.isEmpty()){List<Game> saved=cached(c);if(!saved.isEmpty())return new Schedule(saved,"Saved schedule • live refresh unavailable");if(!errors.isEmpty())throw new IOException(errors);return new Schedule(games,"No games returned for the next seven days");}
  Collections.sort(games,(a,b)->Long.compare(a.order,b.order));cache(c,games);return new Schedule(games,games.size()+" games • "+games.get(0).source+" • updated "+fmt(now,"h:mm a",TimeZone.getDefault()));
 }
 static List<Game> espn(String url,long now)throws Exception{
  JSONObject root=json(url);if(!root.has("events"))throw new IOException("Missing events");
  JSONArray events=arr(root,"events");List<Game> rows=new ArrayList<>();
  for(int i=0;i<events.length();i++){try{JSONObject e=events.getJSONObject(i),type=obj(obj(e,"status"),"type");if(type.optBoolean("completed"))continue;Game g=new Game();g.order=iso(e.getString("date"));if(g.order<now-4*3600000L||g.order>now+8*86400000L)continue;g.name=e.optString("name","NFL game");g.id=text(e,"id");g.source="ESPN";JSONObject comp=arr(e,"competitions").optJSONObject(0);if(comp==null)continue;JSONArray teams=arr(comp,"competitors");for(int t=0;t<teams.length();t++){JSONObject competitor=teams.getJSONObject(t),team=obj(competitor,"team");String code=text(team,"abbreviation"),id=text(team,"id");if("home".equals(text(competitor,"homeAway"))){g.home=code;g.homeId=id;}else{g.away=code;g.awayId=id;}}
   JSONObject venue=obj(comp,"venue");g.stadium=text(venue,"fullName");g.roofKnown=venue.has("indoor");g.indoor=venue.optBoolean("indoor");if(g.indoor)g.roof="indoor";JSONObject address=obj(venue,"address");g.stadium=append(g.stadium,append(text(address,"city"),text(address,"state")));
   JSONArray broadcasts=arr(comp,"broadcasts");for(int j=0;j<broadcasts.length();j++){JSONArray names=arr(broadcasts.optJSONObject(j),"names");for(int k=0;k<names.length();k++)g.network=append(g.network,names.optString(k));}
   JSONObject odd=arr(comp,"odds").optJSONObject(0);g.spread=text(odd,"details");g.total=text(odd,"overUnder");g.detail=append(kickoff(g),g.network);if("in".equals(text(type,"state")))g.detail=append(g.detail,"IN PROGRESS");rows.add(g);
  }catch(Exception ignored){}}
  return rows;
 }
 static List<String> cells(String line){List<String> values=new ArrayList<>();StringBuilder v=new StringBuilder();boolean quoted=false;for(int i=0;i<line.length();i++){char ch=line.charAt(i);if(ch=='"'){if(quoted&&i+1<line.length()&&line.charAt(i+1)=='"'){v.append('"');i++;}else quoted=!quoted;}else if(ch==','&&!quoted){values.add(v.toString());v.setLength(0);}else v.append(ch);}values.add(v.toString());return values;}
 static String field(Map<String,Integer> h,List<String> row,String key){Integer i=h.get(key);if(i==null||i>=row.size())return "";String s=row.get(i);return "NA".equals(s)?"":s;}
 static List<Game> csvSchedule(String csv,long now)throws Exception{
  BufferedReader reader=new BufferedReader(new StringReader(csv));String first=reader.readLine();if(first==null)throw new IOException("Empty CSV");List<String> headers=cells(first.replace("\uFEFF",""));Map<String,Integer> h=new HashMap<>();for(int i=0;i<headers.size();i++)h.put(headers.get(i),i);if(!h.containsKey("gameday")||!h.containsKey("home_team"))throw new IOException("Unexpected schedule CSV");
  ArrayList<Game> games=new ArrayList<>();String line;String today=fmt(now,"yyyy-MM-dd",ET),last=fmt(now+7*86400000L,"yyyy-MM-dd",ET);
  while((line=reader.readLine())!=null){List<String> row=cells(line);String date=field(h,row,"gameday");if(date.compareTo(today)<0||date.compareTo(last)>0)continue;if(!field(h,row,"home_score").isEmpty()&&!field(h,row,"away_score").isEmpty())continue;Game g=new Game();String time=field(h,row,"gametime");if(time.isEmpty())continue;try{g.order=parse(date+" "+time,"yyyy-MM-dd HH:mm",ET);}catch(Exception e){continue;}if(g.order<now-4*3600000L)continue;g.id=field(h,row,"espn");g.away=field(h,row,"away_team");g.home=field(h,row,"home_team");g.awayId=TEAM.getOrDefault(g.away,"");g.homeId=TEAM.getOrDefault(g.home,"");g.name=g.away+" @ "+g.home;g.network=field(h,row,"broadcast");g.stadium=field(h,row,"stadium");g.roof=field(h,row,"roof");g.roofKnown=!g.roof.isEmpty();g.indoor="dome".equals(g.roof)||"closed".equals(g.roof);String spread=field(h,row,"spread_line");try{double points=Double.parseDouble(spread);g.spread=points==0?"Pick’em":points>0?g.home+" -"+points:g.away+" -"+Math.abs(points);}catch(Exception ignored){}g.total=field(h,row,"total_line");g.source="nflverse";g.detail=append(kickoff(g),g.network);games.add(g);}
  return games;
 }
 static JSONObject summary(Game g)throws Exception {if(g.id.isEmpty()||!g.id.matches("[0-9]+"))throw new IOException("No ESPN event ID");return json(ESPN+"summary?event="+g.id);}
 static String odds(Game g)throws Exception{
  String spread=g.spread,total=g.total,provider=g.source;
  try{JSONArray picks=arr(summary(g),"pickcenter");JSONObject p=picks.optJSONObject(0);if(p!=null){String s=text(p,"details"),t=text(p,"overUnder");if(!s.isEmpty()){spread=s;provider=append("ESPN",text(obj(p,"provider"),"name"));}if(!t.isEmpty())total=t;}}catch(Exception ignored){}
  if(spread.isEmpty()&&total.isEmpty())return "Point spread and total not published or unavailable.";
  return "Spread: "+(spread.isEmpty()?"Unavailable":spread)+"\nOver/under: "+(total.isEmpty()?"Unavailable":total)+"\nSource: "+provider+" • informational, may change.";
 }
 static String injuryTeam(Game g,boolean home)throws Exception{
  String id=home?g.homeId:g.awayId,code=home?g.home:g.away;if(id.isEmpty())throw new IOException("Team ID unavailable");
  JSONArray list;try{JSONObject root=json(ESPN+"teams/"+id+"/injuries");if(!root.has("injuries"))throw new IOException("No injury feed");list=arr(root,"injuries");if(list.length()>0&&list.optJSONObject(0)!=null&&list.optJSONObject(0).has("injuries"))list=arr(list.optJSONObject(0),"injuries");}catch(Exception e){JSONArray all=arr(summary(g),"injuries");list=null;for(int i=0;i<all.length();i++){JSONObject t=all.optJSONObject(i);if(id.equals(text(obj(t,"team"),"id")))list=arr(t,"injuries");}if(list==null)throw e;}
  StringBuilder b=new StringBuilder(code+"\n");if(list.length()==0)return b+"No entries returned (not confirmation of full health).";for(int i=0;i<Math.min(list.length(),20);i++){JSONObject injury=list.optJSONObject(i);if(injury==null)continue;JSONObject a=obj(injury,"athlete"),d=obj(injury,"details");String name=text(a,"displayName");if(name.isEmpty())name=text(a,"fullName");if(name.isEmpty())continue;String status=text(injury,"status"),reason=text(d,"type");if(reason.isEmpty())reason=text(obj(injury,"type"),"description");b.append(name).append(" — ").append(status.isEmpty()?"Status unavailable":status);if(!reason.isEmpty())b.append(" • ").append(reason);String date=text(injury,"date");if(date.length()>=10)b.append(" • ").append(date.substring(0,10));b.append('\n');}return b.toString().trim();
 }
 static String injuries(Game g){StringBuilder b=new StringBuilder("ESPN • latest available report\n\n");for(boolean home:new boolean[]{false,true}){try{b.append(injuryTeam(g,home));}catch(Exception e){b.append(home?g.home:g.away).append(" — injury feed unavailable");}b.append("\n\n");}return b.toString().trim();}
 static String newsTeam(Game g,boolean home)throws Exception{
  String id=home?g.homeId:g.awayId,code=home?g.home:g.away;if(id.isEmpty())throw new IOException("Team ID unavailable");JSONObject root;try{root=json(ESPN+"teams/"+id+"/news?limit=6");if(!root.has("articles"))throw new IOException("No articles");}catch(Exception e){root=json(ESPN+"news?team="+id+"&limit=8");}
  JSONArray articles=arr(root,"articles");StringBuilder b=new StringBuilder(code+"\n");int count=0;for(int i=0;i<articles.length()&&count<5;i++){JSONObject article=articles.optJSONObject(i);if(article==null)continue;String headline=text(article,"headline"),date=text(article,"published");if(headline.isEmpty())continue;b.append("• ").append(headline);if(date.length()>=10)b.append(" (").append(date.substring(0,10)).append(")");String desc=text(article,"description");if(!desc.isEmpty())b.append("\n").append(desc.length()>350?desc.substring(0,350)+"…":desc);b.append("\n");count++;}if(count==0)b.append("No articles returned.");return b.toString().trim();
 }
 static String news(Game g){StringBuilder b=new StringBuilder("ESPN • team news feeds\n\n");for(boolean home:new boolean[]{false,true}){try{b.append(newsTeam(g,home));}catch(Exception e){b.append(home?g.home:g.away).append(" — news feed unavailable");}b.append("\n\n");}return b.toString().trim();}
 // Stadium coordinates, not user location. Match known venue name to avoid false forecasts for international games.
 static final String[] VENUES={"state farm|33.5276|-112.2626","mercedes-benz|33.7554|-84.4008","m&t bank|39.278|-76.6228","highmark|42.7738|-78.7870","bank of america|35.2258|-80.8528","soldier field|41.8623|-87.6167","paycor|39.0954|-84.5160","huntington bank field|41.5061|-81.6995","firstenergy|41.5061|-81.6995","at&t stadium|32.7473|-97.0945","empower field|39.7439|-105.0201","ford field|42.3400|-83.0456","lambeau|44.5013|-88.0622","nrg stadium|29.6847|-95.4107","lucas oil|39.7601|-86.1639","everbank|30.3239|-81.6373","arrowhead|39.0489|-94.4839","sofi|33.9535|-118.3392","allegiant|36.0908|-115.1830","hard rock|25.9580|-80.2389","u.s. bank|44.9737|-93.2570","gillette|42.0909|-71.2643","superdome|29.9511|-90.0812","metlife|40.8135|-74.0745","lincoln financial|39.9008|-75.1675","acrisure|40.4468|-80.0158","heinz field|40.4468|-80.0158","lumen field|47.5952|-122.3316","levi's|37.403|-121.970","levi’s|37.403|-121.970","raymond james|27.9759|-82.5033","nissan stadium|36.1665|-86.7713","northwest stadium|38.9077|-76.8645","fedexfield|38.9077|-76.8645","new highmark|42.773|-78.789","wembley|51.556|-0.2796","tottenham|51.6043|-0.0664","santiago bernab|40.453|-3.688","allianz arena|48.2188|11.6247","olympiastadion berlin|52.5147|13.2395","corinthians| -23.5453|-46.4742","croke park|53.3607|-6.2511"};
 static String weather(Game g)throws Exception {
  if(g.indoor)return "Indoor / closed roof • outdoor conditions are not game-field conditions.";
  double lat=g.lat,lon=g.lon;String stadium=g.stadium;boolean roofKnown=g.roofKnown;
  if(stadium.isEmpty()||!roofKnown){try{JSONObject v=obj(obj(summary(g),"gameInfo"),"venue");if(stadium.isEmpty())stadium=text(v,"fullName");if(v.has("indoor")){roofKnown=true;if(v.optBoolean("indoor"))return "Indoor venue • outdoor conditions are not game-field conditions.";}}catch(Exception ignored){}}
  if(Double.isNaN(lat)||Double.isNaN(lon)){String normalized=stadium.toLowerCase(Locale.ROOT);for(String row:VENUES){String[] parts=row.split("\\|");if(normalized.contains(parts[0])){lat=Double.parseDouble(parts[1].trim());lon=Double.parseDouble(parts[2]);break;}}}
  if(Double.isNaN(lat)||Double.isNaN(lon))return "Weather unavailable • stadium coordinates not confirmed.";
  long now=System.currentTimeMillis();if(g.order<now-3600000L||g.order>now+9*86400000L)return "Kickoff forecast unavailable for this date.";
  String url="https://api.open-meteo.com/v1/forecast?latitude="+lat+"&longitude="+lon+"&hourly=temperature_2m,precipitation_probability,wind_speed_10m,wind_gusts_10m,weather_code&temperature_unit=fahrenheit&wind_speed_unit=mph&timezone=GMT&forecast_days=10";
  JSONObject hourly=obj(json(url),"hourly");JSONArray times=arr(hourly,"time");int best=-1;long distance=Long.MAX_VALUE;for(int i=0;i<times.length();i++){try{long t=parse(times.getString(i),"yyyy-MM-dd'T'HH:mm",TimeZone.getTimeZone("UTC"));long d=Math.abs(t-g.order);if(d<distance){best=i;distance=d;}}catch(Exception ignored){}}if(best<0||distance>3600000L)return "Kickoff hour forecast unavailable.";
  String temp=value(hourly,"temperature_2m",best),rain=value(hourly,"precipitation_probability",best),wind=value(hourly,"wind_speed_10m",best),gust=value(hourly,"wind_gusts_10m",best);int code=arr(hourly,"weather_code").optInt(best,-1);
  return stadium+"\n"+condition(code)+" • "+temp+" °F\nPrecipitation: "+rain+"% • wind "+wind+" mph • gusts "+gust+" mph\n"+(roofKnown?"Outdoor forecast":"Outdoor forecast • roof status unconfirmed")+" • Open-Meteo • nearest kickoff hour";
 }
 static String value(JSONObject o,String k,int i){Object v=arr(o,k).opt(i);return v==null||v==JSONObject.NULL?"—":String.valueOf(v);}
 static String condition(int c){if(c==0)return "Clear";if(c<=3&&c>=1)return "Cloudy / partly cloudy";if(c==45||c==48)return "Fog";if(c>=51&&c<=67)return "Drizzle / rain";if(c>=71&&c<=77)return "Snow";if(c>=80&&c<=86)return "Showers";if(c>=95)return "Thunderstorms";return "Conditions unavailable";}
}
