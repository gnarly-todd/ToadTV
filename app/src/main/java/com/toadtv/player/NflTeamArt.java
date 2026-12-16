package com.toadtv.player;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.BitmapDrawable;
import android.widget.ImageView;
import java.io.InputStream;
import java.util.*;

/** Small bundled team marks; no runtime logo requests or VPN dependencies. */
final class NflTeamArt {
 private final Context context;
 private final Map<String,Bitmap> cache=new HashMap<>();
 private final Set<String> missing=new HashSet<>();
 private static final Map<String,String[]> TEAMS=new HashMap<>();
 static {
  String[] rows={"ARI|Arizona Cardinals|97233f|ari","ATL|Atlanta Falcons|a71930|atl","BAL|Baltimore Ravens|241773|bal","BUF|Buffalo Bills|00338d|buf","CAR|Carolina Panthers|0085ca|car","CHI|Chicago Bears|0b162a|chi","CIN|Cincinnati Bengals|fb4f14|cin","CLE|Cleveland Browns|7b3512|cle","DAL|Dallas Cowboys|003594|dal","DEN|Denver Broncos|fb4f14|den","DET|Detroit Lions|0076b6|det","GB|Green Bay Packers|203731|gb","HOU|Houston Texans|03202f|hou","IND|Indianapolis Colts|002c5f|ind","JAX|Jacksonville Jaguars|006778|jax","KC|Kansas City Chiefs|e31837|kc","LAC|Los Angeles Chargers|0080c6|lac","LA|Los Angeles Rams|003594|lar","LV|Las Vegas Raiders|343434|lv","MIA|Miami Dolphins|008e97|mia","MIN|Minnesota Vikings|4f2683|min","NE|New England Patriots|002244|ne","NO|New Orleans Saints|6f6245|no","NYG|New York Giants|0b2265|nyg","NYJ|New York Jets|125740|nyj","PHI|Philadelphia Eagles|004c54|phi","PIT|Pittsburgh Steelers|806000|pit","SEA|Seattle Seahawks|002244|sea","SF|San Francisco 49ers|aa0000|sf","TB|Tampa Bay Buccaneers|a90d1e|tb","TEN|Tennessee Titans|0c2340|ten","WAS|Washington Commanders|5a1414|wsh"};
  for(String row:rows){String[] a=row.split("\\|");TEAMS.put(a[0],a);}TEAMS.put("LAR",TEAMS.get("LA"));TEAMS.put("WSH",TEAMS.get("WAS"));TEAMS.put("JAC",TEAMS.get("JAX"));
 }
 NflTeamArt(Context c){context=c;}
 private String[] team(String code){return TEAMS.get(code==null?"":code.toUpperCase(Locale.ROOT));}
 String name(String code){String[] t=team(code);return t==null?(code==null?"":code):t[1];}
 int color(String code){String[] t=team(code);if(t==null)return 0xff17385a;return Color.parseColor("#"+t[2]);}
 private Bitmap bitmap(String code){
  String[] team=team(code);if(team==null)return null;String key=team[3];if(cache.containsKey(key))return cache.get(key);if(missing.contains(key))return null;
  try(InputStream in=context.getAssets().open("nfl/"+key+".png")){Bitmap b=BitmapFactory.decodeStream(in);if(b!=null){cache.put(key,b);return b;}}catch(Exception ignored){}missing.add(key);return null;
 }
 ImageView image(String code,int dp){ImageView v=new ImageView(context);v.setScaleType(ImageView.ScaleType.FIT_CENTER);v.setFocusable(false);v.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO);bind(v,code);return v;}
 void bind(ImageView v,String code){
  Bitmap b=bitmap(code);if(b!=null){v.setImageBitmap(b);return;}
  if(code==null||code.isEmpty()){v.setImageDrawable(null);return;}
  String key="fallback:"+code;Bitmap fallback=cache.get(key);if(fallback==null){fallback=Bitmap.createBitmap(128,128,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(fallback);Paint p=new Paint(3);p.setColor(color(code));c.drawRoundRect(new RectF(6,6,122,122),22,22,p);p.setColor(Color.WHITE);p.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));p.setTextSize(code.length()>3?31:40);p.setTextAlign(Paint.Align.CENTER);c.drawText(code,64,64-(p.ascent()+p.descent())/2,p);cache.put(key,fallback);}v.setImageBitmap(fallback);
 }
}
