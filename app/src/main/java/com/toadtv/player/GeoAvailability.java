package com.toadtv.player;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.regex.*;
import java.nio.charset.StandardCharsets;

/** Bounded checks over the device's normal network, without proxies or restriction bypass. */
public final class GeoAvailability {
 public enum State { UNKNOWN, AVAILABLE, RESTRICTED, OFFLINE, UNREACHABLE }
 private static final String LABEL="geo[\\s\\-\\u2010-\\u2015_]*block(?:ed|ing)?";
 private static final Pattern TAG=Pattern.compile("(?i)\\s*(?:\\(\\s*"+LABEL+"\\s*\\)|\\[\\s*"+LABEL+"\\s*\\]|\\{\\s*"+LABEL+"\\s*\\}|(?:\\s*[-–—|]\\s*|\\s+)"+LABEL+"\\s*$)");
 private static final Pattern REGION=Pattern.compile("(?is)\\b(?:geo[\\s\\-\\u2010-\\u2015_]*(?:block(?:ed|ing)?|restrict(?:ed|ion)?)|(?:not available|unavailable|not accessible|not permitted|not authorized|blocked|restricted|not supported|not allowed)\\s+(?:in|from|for|outside)\\s+(?:(?:your|this|the|certain|selected|some)\\s+)?(?:country|countries|region|territor(?:y|ies)|location|area|geographic(?:al)?\\s+(?:area|region))|(?:country|region|territory|location)\\s+(?:is\\s+)?(?:blocked|restricted|not supported|not allowed))\\b");
 public static boolean tagged(String name){return name!=null&&TAG.matcher(name).find();}
 public static String clean(String name){if(name==null)return "";String result=TAG.matcher(name).replaceAll(" ").trim().replaceAll("\\s{2,}"," ");return result.isEmpty()?name:result;}
 public static State aggregate(List<String> urls,Map<String,State> states){
  boolean allFailed=!urls.isEmpty(),allRestricted=!urls.isEmpty();
  for(String url:urls){State s=states.get(url);if(s==State.AVAILABLE)return State.AVAILABLE;if(s!=State.RESTRICTED&&s!=State.OFFLINE)allFailed=false;if(s!=State.RESTRICTED)allRestricted=false;}
  return allRestricted?State.RESTRICTED:allFailed?State.OFFLINE:State.UNKNOWN;
 }
 public static boolean unavailable(State s){return s==State.RESTRICTED||s==State.OFFLINE;}
 public static boolean regionalDenial(int code,String body){return (code==200||code==400||code==401||code==403||code==404||code==451)&&body!=null&&REGION.matcher(body).find();}
 public static boolean definitiveHttpFailure(int code){return code==400||code==401||code==403||code==404||code==405||code==410||code==451||code>=500&&code<=599;}
 public static final class Quality {public int height;public float fps;public String hdr="";}
 public static Quality manifestQuality(String body){Quality best=new Quality();if(body==null)return best;for(String line:body.split("\\r?\\n")){if(!line.startsWith("#EXT-X-STREAM-INF:"))continue;Matcher size=Pattern.compile("(?:[:,])RESOLUTION=(\\d+)x(\\d+)",Pattern.CASE_INSENSITIVE).matcher(line);if(!size.find())continue;try{int h=Integer.parseInt(size.group(2));if(h<=best.height||h>8640)continue;best.height=h;best.fps=0;best.hdr="";Matcher fps=Pattern.compile("(?:[:,])FRAME-RATE=([0-9.]+)").matcher(line);if(fps.find())best.fps=Float.parseFloat(fps.group(1));Matcher range=Pattern.compile("(?:[:,])VIDEO-RANGE=(PQ|HLG|SDR)").matcher(line);if(range.find())best.hdr=range.group(1);}catch(Exception ignored){}}return best;}
 public static State probe(String url){return probe(url,new Quality());}
 public static State probe(String url,Quality quality){
  State first=probe(url,0,new HashSet<String>(),System.nanoTime()+java.util.concurrent.TimeUnit.SECONDS.toNanos(8),2500,quality);
  // Only repeat definitive failures. Transient connection errors remain unknown.
  if((!unavailable(first)&&first!=State.UNREACHABLE)||Thread.currentThread().isInterrupted())return first;
  State second=probe(url,0,new HashSet<String>(),System.nanoTime()+java.util.concurrent.TimeUnit.SECONDS.toNanos(10),4000,quality);
  if(second==State.AVAILABLE)return second;
  if(first==State.UNREACHABLE&&second==State.UNREACHABLE)return State.UNREACHABLE;
  return unavailable(first)&&unavailable(second)?(first==State.RESTRICTED&&second==State.RESTRICTED?State.RESTRICTED:State.OFFLINE):State.UNKNOWN;
 }
 private static State probe(String address,int depth,Set<String> visited,long deadline,int timeout,Quality quality){
  if(System.nanoTime()>=deadline||depth>3||!Playlist.valid(address)||Thread.currentThread().isInterrupted()||!visited.add(address))return State.UNKNOWN;
  HttpURLConnection h=null;
  try{
   h=(HttpURLConnection)new URL(address).openConnection();int remaining=(int)Math.max(1,Math.min(timeout,java.util.concurrent.TimeUnit.NANOSECONDS.toMillis(deadline-System.nanoTime())));h.setConnectTimeout(remaining);h.setReadTimeout(remaining);h.setInstanceFollowRedirects(true);h.setRequestProperty("User-Agent","ToadTV/0.2.21");h.setRequestProperty("Accept-Encoding","identity");
   int code=h.getResponseCode();String type=h.getContentType();type=type==null?"":type.toLowerCase(Locale.ROOT);String finalUrl=h.getURL().toString();boolean success=code>=200&&code<300;
   try(InputStream in=success?h.getInputStream():h.getErrorStream()){
    if(in==null)return definitiveHttpFailure(code)?State.OFFLINE:State.UNKNOWN;
    ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[2048];int n;
    while(out.size()<32768&&!Thread.currentThread().isInterrupted()&&System.nanoTime()<deadline){n=in.read(buf,0,Math.min(buf.length,32768-out.size()));if(n<0)break;out.write(buf,0,n);if(success&&out.size()>=8&&out.size()-n<377&&isBinaryMedia(out.toByteArray()))return State.AVAILABLE;if(success&&(type.startsWith("video/")||type.startsWith("audio/"))&&!type.contains("mpegurl")&&out.size()>=4096){byte[] b=out.toByteArray();String prefix=new String(b,0,Math.min(b.length,80),StandardCharsets.UTF_8).trim();if(!prefix.startsWith("<")&&!prefix.startsWith("{")&&!prefix.startsWith("#"))return State.AVAILABLE;}}
    if(System.nanoTime()>=deadline)return State.UNKNOWN;
    byte[] bytes=out.toByteArray();String body=new String(bytes,StandardCharsets.UTF_8).trim();
    if(regionalDenial(code,body))return State.RESTRICTED;
    if(!success)return definitiveHttpFailure(code)?State.OFFLINE:State.UNKNOWN;
    if(body.startsWith("\uFEFF"))body=body.substring(1);
    if(body.startsWith("#EXTM3U")){
     ArrayList<String> links=new ArrayList<>();boolean master=body.contains("#EXT-X-STREAM-INF");if(master&&depth==0){Quality detected=manifestQuality(body);if(detected.height>0){quality.height=detected.height;quality.fps=detected.fps;quality.hdr=detected.hdr;}}
     for(String line:body.split("\\r?\\n")){line=line.trim();if(!line.isEmpty()&&!line.startsWith("#"))links.add(line);}
     if(links.isEmpty())return State.UNKNOWN;
     // Master: try two variants, media playlist: try newest two segments (older segments may have expired).
     if(!master)Collections.reverse(links);
     int tries=Math.min(2,links.size());boolean failed=true,blocked=true,transport=true;
     for(int k=0;k<tries;k++){State nested=probe(new URL(new URL(finalUrl),links.get(k)).toString(),depth+1,new HashSet<>(visited),deadline,timeout,quality);if(nested==State.AVAILABLE)return State.AVAILABLE;if(!unavailable(nested))failed=false;if(nested!=State.RESTRICTED)blocked=false;if(nested!=State.UNREACHABLE)transport=false;}
     if(master&&links.size()>tries)return State.UNKNOWN;
     return failed?(blocked?State.RESTRICTED:State.OFFLINE):transport?State.UNREACHABLE:State.UNKNOWN;
    }
    if(isBinaryMedia(bytes))return State.AVAILABLE;
    if((type.contains("dash+xml")||body.contains("<MPD"))&&body.contains("<MPD"))return State.UNKNOWN; // manifest alone is not proof of playable media
    if(bytes.length==0||type.contains("text/html")||type.contains("application/json")||body.startsWith("<html")||body.startsWith("<!DOCTYPE html")||body.startsWith("{"))return State.OFFLINE;
    if((type.startsWith("video/")||type.startsWith("audio/"))&&!type.contains("mpegurl")&&bytes.length>0)return State.AVAILABLE;
    return State.UNKNOWN;
   }
  }catch(java.net.UnknownHostException|java.net.SocketTimeoutException|java.net.ConnectException|java.net.NoRouteToHostException e){return State.UNREACHABLE;}catch(Exception e){return State.UNKNOWN;}finally{if(h!=null)h.disconnect();}
 }
 private static boolean isBinaryMedia(byte[] b){return (b.length>=377&&(b[0]&255)==0x47&&(b[188]&255)==0x47&&(b[376]&255)==0x47)||(b.length>=8&&((b[4]=='f'&&b[5]=='t'&&b[6]=='y'&&b[7]=='p')||(b[4]=='s'&&b[5]=='t'&&b[6]=='y'&&b[7]=='p')||(b[4]=='m'&&b[5]=='o'&&b[6]=='o'&&b[7]=='f')));}
}
