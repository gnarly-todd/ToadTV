package com.toadtv.player;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.regex.*;
import java.nio.charset.StandardCharsets;

/** Bounded checks over the device's normal network, without proxies or restriction bypass. */
public final class GeoAvailability {
 public enum State { UNKNOWN, AVAILABLE, RESTRICTED }
 private static final String LABEL="geo[\\s\\-\\u2010-\\u2015_]*block(?:ed|ing)?";
 private static final Pattern TAG=Pattern.compile("(?i)\\s*(?:\\(\\s*"+LABEL+"\\s*\\)|\\[\\s*"+LABEL+"\\s*\\]|\\{\\s*"+LABEL+"\\s*\\}|(?:\\s*[-–—|]\\s*|\\s+)"+LABEL+"\\s*$)");
 private static final Pattern REGION=Pattern.compile("(?is)\\b(?:geo[\\s\\-\\u2010-\\u2015_]*(?:block(?:ed|ing)?|restrict(?:ed|ion)?)|(?:not available|unavailable|not accessible|not permitted|not authorized|blocked|restricted|not supported|not allowed)\\s+(?:in|from|for|outside)\\s+(?:(?:your|this|the|certain|selected|some)\\s+)?(?:country|countries|region|territor(?:y|ies)|location|area|geographic(?:al)?\\s+(?:area|region))|(?:country|region|territory|location)\\s+(?:is\\s+)?(?:blocked|restricted|not supported|not allowed))\\b");
 public static boolean tagged(String name){return name!=null&&TAG.matcher(name).find();}
 public static String clean(String name){if(name==null)return "";String result=TAG.matcher(name).replaceAll(" ").trim().replaceAll("\\s{2,}"," ");return result.isEmpty()?name:result;}
 public static State aggregate(List<String> urls,Map<String,State> states){boolean allBlocked=!urls.isEmpty();for(String url:urls){State s=states.get(url);if(s==State.AVAILABLE)return State.AVAILABLE;if(s!=State.RESTRICTED)allBlocked=false;}return allBlocked?State.RESTRICTED:State.UNKNOWN;}
 public static boolean regionalDenial(int code,String body){return (code==200||code==400||code==401||code==403||code==404||code==451)&&body!=null&&REGION.matcher(body).find();}
 public static State probe(String url){return probe(url,0);}
 private static State probe(String address,int depth){
  if(depth>2||!Playlist.valid(address)||Thread.currentThread().isInterrupted())return State.UNKNOWN;
  HttpURLConnection h=null;
  try{
   h=(HttpURLConnection)new URL(address).openConnection();h.setConnectTimeout(4500);h.setReadTimeout(4500);h.setInstanceFollowRedirects(true);h.setRequestProperty("User-Agent","ToadTV/0.2.0");h.setRequestProperty("Accept-Encoding","identity");
   int code=h.getResponseCode();String type=h.getContentType();type=type==null?"":type.toLowerCase(Locale.ROOT);String finalUrl=h.getURL().toString();boolean success=code>=200&&code<300;
   try(InputStream in=success?h.getInputStream():h.getErrorStream()){
    if(in==null)return State.UNKNOWN;
    if(success&&(type.startsWith("video/")||type.startsWith("audio/"))&&!type.contains("mpegurl"))return in.read()!=-1?State.AVAILABLE:State.UNKNOWN;
    ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[1024];int n;
    while(out.size()<16384&&!Thread.currentThread().isInterrupted()){n=in.read(buf,0,Math.min(buf.length,16384-out.size()));if(n<0)break;out.write(buf,0,n);if(success&&isBinaryMedia(out.toByteArray()))return State.AVAILABLE;}
    byte[] bytes=out.toByteArray();String body=new String(bytes,StandardCharsets.UTF_8).trim();
    if(!success)return regionalDenial(code,body)?State.RESTRICTED:State.UNKNOWN;
    if(body.startsWith("\uFEFF"))body=body.substring(1);
    if(body.startsWith("#EXTM3U")){
     String next=null;int alternatives=0;boolean master=body.contains("#EXT-X-STREAM-INF");
     for(String line:body.split("\\r?\\n")){line=line.trim();if(!line.isEmpty()&&!line.startsWith("#")){if(next==null)next=line;alternatives++;}}
     if(next==null)return State.UNKNOWN;
     State nested=probe(new URL(new URL(finalUrl),next).toString(),depth+1);
     return nested==State.RESTRICTED&&master&&alternatives>1?State.UNKNOWN:nested;
    }
    if(isBinaryMedia(bytes))return State.AVAILABLE;
    if((type.contains("json")||type.contains("text/")||type.contains("xml")||body.startsWith("{")||body.startsWith("<"))&&regionalDenial(code,body))return State.RESTRICTED;
    return State.UNKNOWN;
   }
  }catch(Exception e){return State.UNKNOWN;}finally{if(h!=null)h.disconnect();}
 }
 private static boolean isBinaryMedia(byte[] b){return (b.length>=377&&(b[0]&255)==0x47&&(b[188]&255)==0x47&&(b[376]&255)==0x47)||(b.length>=8&&((b[4]=='f'&&b[5]=='t'&&b[6]=='y'&&b[7]=='p')||(b[4]=='s'&&b[5]=='t'&&b[6]=='y'&&b[7]=='p')||(b[4]=='m'&&b[5]=='o'&&b[6]=='o'&&b[7]=='f')));}
}
