package com.toadtv.player;

import java.util.*;

/** Portable channel overrides only. No playlist URLs, health data, PINs or other settings. */
public final class ChannelManagement {
 public static final String FORMAT="toadtv-channel-management";
 public static final int VERSION=1,MAX_BYTES=4*1024*1024,MAX_CHANNELS=20000;
 public static final String[] FIELDS={"category","title","city","state"};
 public static String prefix(String field){
  switch(field){case "category":return "channel.category.";case "title":return "channel.info.name.";case "city":return "channel.info.city.";case "state":return "channel.info.state.";default:throw new IllegalArgumentException("Unknown override field");}
 }
 public static boolean isOverride(String key){for(String field:FIELDS)if(key.startsWith(prefix(field))&&key.length()>prefix(field).length())return true;return false;}
 public static void validateId(String id){if(id==null||id.trim().isEmpty()||id.length()>4096||id.indexOf('\0')>=0)throw new IllegalArgumentException("Invalid channel identifier");}
 public static void validateField(String field,String value){
  if(value==null||value.trim().isEmpty()||value.indexOf('\0')>=0||value.length()>4096)throw new IllegalArgumentException("Invalid channel "+field);
  if("category".equals(field)&&(!Arrays.asList(Playlist.CATEGORIES).contains(value)||Playlist.UHD.equals(value)||Playlist.CUSTOM.equals(value)))throw new IllegalArgumentException("Invalid destination category");
  if("state".equals(field)&&!Arrays.asList(Playlist.STATE_CODES).contains(value))throw new IllegalArgumentException("Invalid state code");
  prefix(field);
 }
 public static Map<String,Map<String,String>> collect(Map<String,?> prefs){
  Map<String,Map<String,String>> rows=new TreeMap<>();
  for(Map.Entry<String,?> e:prefs.entrySet()){if(!(e.getValue() instanceof String))continue;for(String field:FIELDS){String prefix=prefix(field);if(!e.getKey().startsWith(prefix)||e.getKey().length()==prefix.length())continue;String id=e.getKey().substring(prefix.length()),value=(String)e.getValue();validateId(id);validateField(field,value);rows.computeIfAbsent(id,k->new LinkedHashMap<>()).put(field,value);break;}}
  if(rows.size()>MAX_CHANNELS)throw new IllegalArgumentException("Too many edited channels");
  return rows;
 }
 public static Map<String,String> flatten(Map<String,Map<String,String>> rows){
  if(rows.size()>MAX_CHANNELS)throw new IllegalArgumentException("Too many edited channels");
  Map<String,String> out=new LinkedHashMap<>();
  for(Map.Entry<String,Map<String,String>> row:rows.entrySet()){String id=row.getKey();validateId(id);Map<String,String> fields=row.getValue();if(fields.isEmpty())throw new IllegalArgumentException("Empty channel override");
   for(Map.Entry<String,String> e:fields.entrySet()){validateField(e.getKey(),e.getValue());out.put(prefix(e.getKey())+id,e.getValue());}
  }
  return out;
 }
 private ChannelManagement(){}
}
