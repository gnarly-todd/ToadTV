package com.toadtv.player;

import android.app.Dialog;
import android.graphics.Color;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import java.io.*;
import java.net.*;
import java.text.SimpleDateFormat;
import java.util.*;
import org.json.*;

/** In-app game schedule and official broadcaster pages. Pages are not assumed to be live streams. */
final class NflGameCenter {
 static final String CATEGORY="NFL Live Games";
 private static final String[] LABELS={"Prime Video on Twitch • US • Thursday games","NFL on YouTube • US • selected events only","Tubi • US • selected events only","5 / 5Action • UK • regional access","7plus • Australia • regional access / sign-in","TVNZ+ • New Zealand • regional access / sign-in","Virgin Media Play • Ireland • selected games","M6+ • France • selected games / sign-in","RTL+ • Germany • online access may require subscription","CayoTV on YouTube • Spain • Sunday 1 PM ET","Mediaset Infinity / Cuatro / Be Mad • Spain • selected live games","DAZN Free • Spain • selected games / free account","ge TV on YouTube • Brazil • selected games","Globoplay • Brazil • ge TV / account may apply","ViX • Mexico • selected games / tier varies","TUDN / Canal 5 / Canal 9 • Mexico • online rights vary","TV4 Play / TV12 • Sweden • Sunday games / tier varies","CTV via Crave • Canada • live TV may require subscription","L’Équipe Live • France • selected games","RTL+ • Austria • live TV tier varies","RTL+ • Switzerland • regional availability varies","Westwood One • US • live RADIO ONLY"};
 private static final String[] URLS={"https://www.twitch.tv/primevideo","https://www.youtube.com/@NFL/streams","https://tubitv.com/category/sports_on_tubi","https://www.channel5.com/nfl","https://7plus.com.au/","https://www.tvnz.co.nz/sport/nfl","https://play.virginmediatelevision.ie/","https://www.m6.fr/m6plus/direct-m6-f_999","https://plus.rtl.de/","https://www.youtube.com/@CayoTV/streams","https://www.mediasetinfinity.es/","https://www.dazn.com/es-ES/","https://www.youtube.com/@getv/streams","https://globoplay.globo.com/","https://vix.com/","https://www.tudn.com/","https://www.tv4play.se/","https://www.crave.ca/","https://www.lequipe.fr/tv/en-direct/","https://plus.rtl.de/","https://plus.rtl.de/","https://www.westwoodonesports.com/live-shows/"};
 private static final String[] REGIONS={"US","US","US","UK","Australia","New Zealand","Ireland","France","Germany","Spain","Spain","Spain","Brazil","Brazil","Mexico","Mexico","Sweden","Canada","France","Austria","Switzerland","US"};
 private Game selectedGame;
 private final MainActivity activity;
 private final Handler handler=new Handler(Looper.getMainLooper());
 private final ArrayList<Game> games=new ArrayList<>();
 private Dialog dialog; private LinearLayout screen; private TextView status; private ListView list; private WebView web; private FrameLayout frame; private View custom; private WebChromeClient.CustomViewCallback customCallback;
 private boolean closed,loading,browsing=true;
 private final Runnable refreshTask=new Runnable(){public void run(){if(closed)return;load();handler.postDelayed(this,300000);}};
 NflGameCenter(MainActivity a){activity=a;}
 void show(){
  dialog=new Dialog(activity,android.R.style.Theme_Material_NoActionBar);
  dialog.setOnDismissListener(d->{closed=true;handler.removeCallbacksAndMessages(null);disposeWeb();activity.vpn.disconnect();});
  dialog.setOnKeyListener((d,key,event)->{if(key!=KeyEvent.KEYCODE_BACK)return false;if(event.getAction()==KeyEvent.ACTION_UP){if(custom!=null)hideCustom();else if(!browsing)showGames();else dialog.dismiss();}return true;});
  showGames();dialog.show();if(dialog.getWindow()!=null)dialog.getWindow().setLayout(-1,-1);
  refreshTask.run();
 }
 private void base(String title){
  screen=activity.column();screen.addView(activity.heading(title,24));dialog.setContentView(screen);
 }
 private void showGames(){
  disposeWeb();browsing=true;base(CATEGORY);
  LinearLayout actions=activity.row();activity.addButton(actions,activity.button("Back to categories",v->dialog.dismiss()));activity.addButton(actions,activity.button("Refresh schedule",v->load()));activity.addButton(actions,activity.button("Broadcasters",v->choose(null)));activity.addButton(actions,activity.button("VPN",v->activity.vpn.show()));screen.addView(actions);
  status=activity.secondary("Loading schedule…",14);screen.addView(status);
  list=new ListView(activity);list.setBackgroundColor(MainActivity.BG);list.setFocusable(true);list.setFocusableInTouchMode(true);
  screen.addView(list,new LinearLayout.LayoutParams(-1,0,1));
  list.setOnItemClickListener((p,v,pos,id)->{if(pos>=0&&pos<games.size())choose(games.get(pos));});
  screen.addView(activity.secondary("Select a game to view 21 video broadcaster options and a radio fallback. These are possible broadcasters, not verified game streams.",13));
  updateList(games.isEmpty()?"Loading schedule…":games.size()+" games • kickoff shown in device time");list.requestFocus();
 }
 private void updateList(String message){
  if(!browsing||closed||list==null)return;status.setText(message);
  int selected=list.getSelectedItemPosition();ArrayList<String> rows=new ArrayList<>();for(Game g:games)rows.add(g.name+"\n"+g.detail);
  list.setAdapter(new ArrayAdapter<String>(activity,android.R.layout.simple_list_item_1,rows){
   @Override public View getView(int position,View convert,ViewGroup parent){TextView t=(TextView)super.getView(position,convert,parent);t.setTextColor(MainActivity.FG);t.setTextSize(17);t.setMinHeight(activity.dp(64));return t;}
  });if(selected>=0&&selected<rows.size())list.setSelection(selected);
 }
 private void choose(Game game){
  selectedGame=game;
  ArrayList<String> labels=new ArrayList<>();ArrayList<Integer> ids=new ArrayList<>();
  // Prioritize regular-season rights holders, not generic highlight or pay-TV destinations.
  int[] priority={9,12,18,10,3,4,5,6,7,14,15,16,11,13,8,19,20,17,0,1,2,21};
  if(game!=null&&game.network.toLowerCase(Locale.ROOT).contains("prime")){ids.add(0);labels.add(LABELS[0]);}
  for(int i:priority)if(!ids.contains(i)){ids.add(i);labels.add(LABELS[i]);}
  new android.app.AlertDialog.Builder(activity).setTitle(game==null?"Official broadcaster pages":game.name+" • possible broadcasters")
   .setItems(labels.toArray(new String[0]),(d,which)->open(ids.get(which)))
   .setNegativeButton("Cancel",null).show();
 }
 private void open(int index){
  disposeWeb();browsing=false;base(LABELS[index]);
  LinearLayout actions=activity.row();activity.addButton(actions,activity.button("Back to games",v->showGames()));activity.addButton(actions,activity.button("Other source",v->choose(selectedGame)));activity.addButton(actions,activity.button("Reload",v->{if(web!=null)web.reload();}));activity.addButton(actions,activity.button("VPN",v->activity.vpn.show()));screen.addView(actions);
  TextView note=activity.secondary("Region: "+REGIONS[index]+" • "+(index==21?"Audio only; no live video":"Official site; game and device availability unverified. Regional terms and sign-in may apply."),12);screen.addView(note);
  frame=new FrameLayout(activity);screen.addView(frame,new LinearLayout.LayoutParams(-1,0,1));
  web=new WebView(activity);web.setBackgroundColor(Color.BLACK);frame.addView(web,new FrameLayout.LayoutParams(-1,-1));WebSettings settings=web.getSettings();
  settings.setJavaScriptEnabled(true);settings.setDomStorageEnabled(true);settings.setMediaPlaybackRequiresUserGesture(true);settings.setAllowFileAccess(false);settings.setAllowContentAccess(false);settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);settings.setSupportMultipleWindows(false);
  web.setWebViewClient(new WebViewClient(){
   @Override public boolean shouldOverrideUrlLoading(WebView view,String url){return !"https".equalsIgnoreCase(Uri.parse(url).getScheme());}
   @Override public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest request){return !"https".equalsIgnoreCase(request.getUrl().getScheme());}
   @Override public void onReceivedError(WebView view,int code,String description,String url){if(url!=null&&url.equals(view.getUrl()))note.setText("Page failed: "+description+" • try another broadcaster");}
  });
  web.setWebChromeClient(new WebChromeClient(){
   @Override public void onShowCustomView(View view,CustomViewCallback callback){if(custom!=null){callback.onCustomViewHidden();return;}custom=view;customCallback=callback;screen.removeView(frame);dialog.setContentView(view);}
   @Override public void onHideCustomView(){hideCustom();}
  });
  web.loadUrl(URLS[index]);web.requestFocus();
 }
 private void hideCustom(){if(custom==null)return;ViewGroup p=(custom.getParent() instanceof ViewGroup)?(ViewGroup)custom.getParent():null;if(p!=null)p.removeView(custom);custom=null;WebChromeClient.CustomViewCallback cb=customCallback;customCallback=null;if(!closed&&screen!=null&&frame!=null){dialog.setContentView(screen);if(frame.getParent()==null)screen.addView(frame,new LinearLayout.LayoutParams(-1,0,1));}if(cb!=null)cb.onCustomViewHidden();}
 private void disposeWeb(){hideCustom();if(web!=null){web.stopLoading();web.onPause();ViewParent p=web.getParent();if(p instanceof ViewGroup)((ViewGroup)p).removeView(web);web.destroy();web=null;}}
 private void load(){
  if(closed||loading)return;loading=true;
  new Thread(()->{
   ArrayList<Game> result=new ArrayList<>();String error=null;
   try{
    Calendar cal=Calendar.getInstance(TimeZone.getTimeZone("America/New_York"));SimpleDateFormat day=new SimpleDateFormat("yyyyMMdd",Locale.US);day.setTimeZone(cal.getTimeZone());String from=day.format(cal.getTime());cal.add(Calendar.DATE,7);String to=day.format(cal.getTime());
    URL url=new URL("https://site.api.espn.com/apis/site/v2/sports/football/nfl/scoreboard?dates="+from+"-"+to+"&limit=100");
    HttpURLConnection conn=(HttpURLConnection)url.openConnection();conn.setConnectTimeout(10000);conn.setReadTimeout(15000);
    try{if(conn.getResponseCode()!=200)throw new IOException("HTTP "+conn.getResponseCode());ByteArrayOutputStream bytes=new ByteArrayOutputStream();try(InputStream in=conn.getInputStream()){byte[] buffer=new byte[8192];int n;while((n=in.read(buffer))!=-1){if(bytes.size()+n>4000000)throw new IOException("Schedule too large");bytes.write(buffer,0,n);}}
     JSONArray events=new JSONObject(bytes.toString("UTF-8")).getJSONArray("events");
     SimpleDateFormat utc=new SimpleDateFormat("yyyy-MM-dd'T'HH:mm'Z'",Locale.US);utc.setTimeZone(TimeZone.getTimeZone("UTC"));SimpleDateFormat local=new SimpleDateFormat("EEE MMM d • h:mm a",Locale.US);
     for(int i=0;i<events.length();i++){JSONObject event=events.getJSONObject(i);JSONObject state=event.optJSONObject("status");JSONObject type=state==null?null:state.optJSONObject("type");if(type!=null&&type.optBoolean("completed"))continue;
      JSONArray comps=event.optJSONArray("competitions");JSONObject comp=comps==null?null:comps.optJSONObject(0);String network="";if(comp!=null){JSONArray broadcasts=comp.optJSONArray("broadcasts");if(broadcasts!=null)for(int k=0;k<broadcasts.length();k++){JSONObject item=broadcasts.optJSONObject(k);JSONArray names=item==null?null:item.optJSONArray("names");if(names!=null)for(int j=0;j<names.length();j++){if(!network.isEmpty())network+=", ";network+=names.optString(j);}}}
      String raw=event.optString("date"),kickoff=raw;long order=Long.MAX_VALUE;try{Date date=utc.parse(raw);if(date!=null){kickoff=local.format(date);order=date.getTime();}}catch(Exception ignored){}
      String detail=kickoff+(network.isEmpty()?"":" • "+network)+(type!=null&&"in".equals(type.optString("state"))?" • IN PROGRESS":"");
      result.add(new Game(event.optString("name","NFL game"),detail,network,order));
     }
     Collections.sort(result,(a,b)->Long.compare(a.order,b.order));
    }finally{conn.disconnect();}
   }catch(Exception e){error=e.getMessage()==null?"Network error":e.getMessage();}
   final String failure=error;handler.post(()->{loading=false;if(closed)return;if(failure==null){games.clear();games.addAll(result);updateList(games.isEmpty()?"No upcoming games in the next seven days":games.size()+" games • refreshes every 5 minutes");}else updateList("Schedule unavailable: "+failure+(games.isEmpty()?"":" • showing last result"));});
  },"ToadTV-NFL-schedule").start();
 }
 private static final class Game{final String name,detail,network;final long order;Game(String n,String d,String b,long o){name=n;detail=d;network=b;order=o;}}
}
