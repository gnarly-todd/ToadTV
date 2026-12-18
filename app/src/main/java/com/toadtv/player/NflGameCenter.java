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
 private NflMatchData.Game selectedGame;
 private int detailGeneration=0;
 private String scheduleStatus="Loading schedule…";
 private NflTeamArt art;
 private int lastGamePosition=0;
 private int page=0;
 private ScheduleAdapter scheduleAdapter;
 private final MainActivity activity;
 private final Handler handler=new Handler(Looper.getMainLooper());
 private final ArrayList<NflMatchData.Game> games=new ArrayList<>();
 private Dialog dialog; private LinearLayout screen; private TextView status; private ListView list; private WebView web; private FrameLayout frame; private View custom; private WebChromeClient.CustomViewCallback customCallback;
 private boolean closed,loading,browsing=true;
 private final Runnable refreshTask=new Runnable(){public void run(){if(closed)return;load();handler.postDelayed(this,300000);}};
 NflGameCenter(MainActivity a){activity=a;art=new NflTeamArt(a);}
 void show(){
  games.addAll(NflMatchData.cached(activity));if(!games.isEmpty())scheduleStatus="Saved schedule • refreshing";
  dialog=new Dialog(activity,android.R.style.Theme_Material_NoActionBar);
  dialog.setOnDismissListener(d->{closed=true;handler.removeCallbacksAndMessages(null);disposeWeb();activity.vpn.disconnect();});
  dialog.setOnKeyListener((d,key,event)->{if(key==KeyEvent.KEYCODE_MENU&&twitchOpen){if(event.getAction()==KeyEvent.ACTION_UP){if(custom!=null)hideCustom();setTwitchFullscreen(!twitchFullscreen);}return true;}if(key!=KeyEvent.KEYCODE_BACK)return false;if(event.getAction()==KeyEvent.ACTION_UP){if(twitchOpen){if(selectedGame!=null)showMatch(selectedGame);else showGames();}else if(custom!=null)hideCustom();else if(page==2&&selectedGame!=null)showMatch(selectedGame);else if(!browsing)showGames();else dialog.dismiss();}return true;});
  showGames();dialog.show();if(dialog.getWindow()!=null)dialog.getWindow().setLayout(-1,-1);
  refreshTask.run();
 }
 private void base(String title){
  screen=activity.column();screen.setBackground(new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR,new int[]{0xff071b3d,0xff0d306a,0xff081d43}));LinearLayout header=activity.row();header.addView(activity.brand());TextView heading=activity.heading("  |  "+title,24);header.addView(heading,new LinearLayout.LayoutParams(0,-2,1));screen.addView(header);dialog.setContentView(screen);
 }
 private void showGames(){
  detailGeneration++;disposeWeb();page=0;browsing=true;base(CATEGORY);
  LinearLayout actions=activity.row();activity.addButton(actions,activity.button("Back to categories",v->dialog.dismiss()));activity.addButton(actions,activity.button("Refresh schedule",v->load()));activity.addButton(actions,activity.button("Broadcasters",v->choose(null)));activity.addButton(actions,activity.button("VPN",v->activity.vpn.show()));screen.addView(actions);
  status=activity.secondary("Loading schedule…",14);screen.addView(status);
  list=new ListView(activity);list.setBackgroundColor(Color.TRANSPARENT);list.setFocusable(true);list.setFocusableInTouchMode(true);list.setItemsCanFocus(false);list.setDivider(new android.graphics.drawable.ColorDrawable(0xff32558a));list.setDividerHeight(activity.dp(1));list.setSelector(new android.graphics.drawable.ColorDrawable(0x6049bdfa));list.setDrawSelectorOnTop(true);list.setChoiceMode(ListView.CHOICE_MODE_NONE);scheduleAdapter=new ScheduleAdapter();list.setAdapter(scheduleAdapter);
  screen.addView(list,new LinearLayout.LayoutParams(-1,0,1));
  list.setOnItemClickListener((p,v,pos,id)->{if(pos>=0&&pos<games.size()){lastGamePosition=pos;showMatch(games.get(pos));}});
  screen.addView(activity.secondary("Select a matchup for injuries, point spreads, team news, kickoff weather and broadcaster options.",13));
  updateList(scheduleStatus);list.requestFocus();if(!games.isEmpty())list.setSelection(Math.min(lastGamePosition,games.size()-1));
 }
 private void updateList(String message){
  if(!browsing||closed||list==null)return;status.setText(message);
  int selected=list.getSelectedItemPosition();int first=list.getFirstVisiblePosition();View top=list.getChildAt(0);int offset=top==null?0:top.getTop();
  if(scheduleAdapter==null){scheduleAdapter=new ScheduleAdapter();list.setAdapter(scheduleAdapter);}else scheduleAdapter.notifyDataSetChanged();
  if(!games.isEmpty()){if(selected>=0&&list.hasFocus())list.setSelection(Math.min(selected,games.size()-1));else if(first>=0)list.setSelectionFromTop(Math.min(first,games.size()-1),offset);}
 }
 private class ScheduleAdapter extends BaseAdapter{
  public int getCount(){return games.size();}
  public Object getItem(int position){return games.get(position);}
  public long getItemId(int position){return position;}
  public View getView(int position,View recycled,ViewGroup parent){
   MatchRow row=recycled instanceof MatchRow?(MatchRow)recycled:new MatchRow();row.bind(games.get(position),position);return row;
  }
 }
 private class MatchRow extends LinearLayout{
  final ImageView awayLogo,homeLogo;final TextView away,home,kickoff;
  MatchRow(){
   super(activity);setOrientation(HORIZONTAL);setGravity(Gravity.CENTER_VERTICAL);setMinimumHeight(activity.dp(62));setPadding(activity.dp(10),activity.dp(4),activity.dp(10),activity.dp(4));
   setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
   int logo=activity.dp(46);
   awayLogo=art.image("",46);addView(awayLogo,new LinearLayout.LayoutParams(logo,logo));
   away=activity.heading("",19);away.setSingleLine(true);addView(away,new LinearLayout.LayoutParams(activity.dp(64),-2));
   TextView at=activity.secondary("@",17);at.setGravity(Gravity.CENTER);addView(at,new LinearLayout.LayoutParams(activity.dp(30),-2));
   homeLogo=art.image("",46);addView(homeLogo,new LinearLayout.LayoutParams(logo,logo));
   home=activity.heading("",19);home.setSingleLine(true);addView(home,new LinearLayout.LayoutParams(activity.dp(64),-2));
   View divider=new View(activity);divider.setBackgroundColor(0xff41618f);LinearLayout.LayoutParams dp=new LinearLayout.LayoutParams(activity.dp(1),activity.dp(32));dp.setMargins(activity.dp(5),0,activity.dp(10),0);addView(divider,dp);
   kickoff=activity.secondary("",16);kickoff.setMaxLines(2);addView(kickoff,new LinearLayout.LayoutParams(0,-2,1));
  }
  void bind(NflMatchData.Game game,int position){
   art.bind(awayLogo,game.away);art.bind(homeLogo,game.home);away.setText(game.away.isEmpty()?"—":game.away);home.setText(game.home.isEmpty()?"—":game.home);kickoff.setText(game.detail);
   setBackgroundColor(position%2==0?0x221d4982:0x111d4982);
   setContentDescription(game.name+", "+game.detail);
  }
 }
 private android.graphics.drawable.GradientDrawable panel(int start,int end,int stroke){
  android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,new int[]{start,end});d.setCornerRadius(activity.dp(10));d.setStroke(activity.dp(1),stroke);return d;
 }
 private LinearLayout teamBlock(String team,boolean right){
  LinearLayout box=new LinearLayout(activity);box.setOrientation(LinearLayout.VERTICAL);box.setGravity(Gravity.CENTER);box.setPadding(activity.dp(6),activity.dp(5),activity.dp(6),activity.dp(5));
  int color=art.color(team);box.setBackground(panel(right?0xff122c50:color,right?color:0xff122c50,0xff426ca0));
  ImageView logo=art.image(team,76);box.addView(logo,new LinearLayout.LayoutParams(activity.dp(76),activity.dp(76)));
  TextView name=activity.heading(art.name(team),15);name.setGravity(Gravity.CENTER);name.setMaxLines(2);box.addView(name,new LinearLayout.LayoutParams(-1,-2));return box;
 }
 private LinearLayout matchupHeader(NflMatchData.Game game){
  LinearLayout banner=activity.row();banner.setGravity(Gravity.CENTER_VERTICAL);banner.setPadding(0,activity.dp(5),0,activity.dp(5));
  banner.addView(teamBlock(game.away,false),new LinearLayout.LayoutParams(0,-2,1));
  LinearLayout middle=new LinearLayout(activity);middle.setOrientation(1);middle.setGravity(Gravity.CENTER);
  TextView title=activity.heading(game.away+" @ "+game.home,26);title.setGravity(Gravity.CENTER);middle.addView(title);
  TextView sub=activity.secondary(game.detail,15);sub.setGravity(Gravity.CENTER);middle.addView(sub);
  if(!game.stadium.isEmpty()){TextView venue=activity.secondary(game.stadium,13);venue.setGravity(Gravity.CENTER);middle.addView(venue);}
  banner.addView(middle,new LinearLayout.LayoutParams(0,-2,2));
  banner.addView(teamBlock(game.home,true),new LinearLayout.LayoutParams(0,-2,1));return banner;
 }
 private LinearLayout infoCard(String title,NflMatchData.Game game,boolean teamArt,TextView[] values,int index){
  LinearLayout card=new LinearLayout(activity);card.setOrientation(1);card.setPadding(activity.dp(10),activity.dp(8),activity.dp(10),activity.dp(9));card.setBackground(panel(0xff102a53,0xff10264a,0xff4476aa));
  TextView heading=activity.heading(title,19);card.addView(heading);if(teamArt){LinearLayout teams=activity.row();teams.setGravity(Gravity.CENTER_VERTICAL);
   teams.addView(art.image(game.away,26),new LinearLayout.LayoutParams(activity.dp(26),activity.dp(26)));TextView a=activity.secondary(game.away,13);teams.addView(a,new LinearLayout.LayoutParams(0,-2,1));teams.addView(art.image(game.home,26),new LinearLayout.LayoutParams(activity.dp(26),activity.dp(26)));TextView h=activity.secondary(game.home,13);teams.addView(h,new LinearLayout.LayoutParams(0,-2,1));card.addView(teams);}
  values[index]=activity.secondary("Loading…",15);values[index].setPadding(activity.dp(3),activity.dp(7),activity.dp(3),activity.dp(4));card.addView(values[index],new LinearLayout.LayoutParams(-1,-2));return card;
 }
 private void addCard(LinearLayout column,LinearLayout card){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(activity.dp(3),activity.dp(4),activity.dp(3),activity.dp(4));column.addView(card,lp);}
 private void choose(NflMatchData.Game game){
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
 private static final String TWITCH_MOBILE="https://m.twitch.tv/primevideo";
 private static final String TWITCH_CHANNEL="https://www.twitch.tv/primevideo";
 private Runnable twitchMonitor;
 private int twitchMode=0,twitchProfile=0;
 private String twitchDefaultUa="",twitchDiagnostics="Waiting for player diagnostics";
 private boolean twitchTest=false,twitchRetried=false;
 private long twitchLoadTime=0,twitchLastProgress=0,twitchLastSample=0;
 private double twitchLastPosition=-1;
 private boolean twitchHasPlayed=false,twitchTimedOut=false,twitchProbeRequested=false,twitchAlternateTried=false;
 private String twitchStage="Not started";
 private String twitchNativeDrm="Not checked";
 private TextView twitchNote;
 private final Map<String,Boolean> twitchDrmChoices=new HashMap<>();
 private static final long START_TIMEOUT_MS=25000L, STALL_TIMEOUT_MS=25000L;
 private void nativeDrmCheck(){
  try{twitchNativeDrm=android.media.MediaDrm.isCryptoSchemeSupported(java.util.UUID.fromString("edef8ba9-79d6-4ace-a3c8-27dcd51d21ed"))?"Available on Android":"Not supported by Android";}catch(Exception e){twitchNativeDrm="Android capability check failed";}
 }
 private void twitchFailure(String reason,boolean allowAlternate){
  if(!twitchOpen||web==null||closed||twitchTimedOut)return;
  if(allowAlternate&&!twitchTest&&!twitchAlternateTried&&drmPending==null&&!twitchHasPlayed&&!"Denied".equals(drmPermission)){
   twitchAlternateTried=true;twitchMode=twitchMode==0?2:0;loadTwitch(twitchNote);if(twitchNote!=null)twitchNote.setText("Retrying with alternate official Twitch page…");return;
  }
  twitchTimedOut=true;twitchStage=reason;
  if(twitchNote!=null)twitchNote.setText(reason+" • Select Diagnostics, Reload or Other source.");
  if(custom!=null)hideCustom();
  setTwitchFullscreen(false);
 }
 private void resetTwitchAttempt(boolean resetAlternate){
  if(resetAlternate)twitchAlternateTried=false;
  twitchLastProgress=twitchLoadTime;twitchLastSample=0;twitchLastPosition=-1;twitchHasPlayed=false;twitchTimedOut=false;twitchProbeRequested=false;twitchStage="Loading official page";
 }
 private String drmPermission="Not requested";
 private String drmProbe="Not checked";
 private PermissionRequest drmPending;
 private android.app.AlertDialog drmDialog;
 private static boolean twitchOrigin(Uri origin){
  if(origin==null||!"https".equalsIgnoreCase(origin.getScheme()))return false;
  String host=origin.getHost();return host!=null&&(host.equalsIgnoreCase("twitch.tv")||host.toLowerCase(Locale.ROOT).endsWith(".twitch.tv"));
 }
 private void cancelDrmPrompt(){
  PermissionRequest request=drmPending;drmPending=null;
  if(request!=null){try{request.deny();}catch(Exception ignored){}}
  if(drmDialog!=null){drmDialog.dismiss();drmDialog=null;}
 }
 private void requestTwitchDrm(PermissionRequest request){
  if(closed||!twitchOpen||!twitchOrigin(request.getOrigin())||!Arrays.asList(request.getResources()).contains(PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID)){request.deny();return;}
  String origin=request.getOrigin().toString();Boolean prior=twitchDrmChoices.get(origin);
  if(prior!=null){if(prior){drmPermission="Granted to Twitch";request.grant(new String[]{PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID});}else{drmPermission="Denied";request.deny();}return;}
  if(drmPending!=null){request.deny();return;}drmPending=request;drmPermission="Awaiting approval";twitchStage="Waiting for protected-media consent";if(custom!=null)hideCustom();setTwitchFullscreen(false);
  drmDialog=new android.app.AlertDialog.Builder(activity).setTitle("Protected video playback")
   .setMessage("Twitch requests permission to use a protected-media identifier for licensed video playback. Allow only if you trust this provider. This does not override broadcast restrictions.")
   .setPositiveButton("Allow",(d,w)->{if(drmPending==request){drmPending=null;twitchDrmChoices.put(origin,true);drmPermission="Granted to Twitch";twitchLastProgress=android.os.SystemClock.elapsedRealtime();twitchLoadTime=twitchLastProgress;twitchStage="Permission granted; waiting for video";request.grant(new String[]{PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID});if(!twitchProbeRequested)setTwitchFullscreen(true);}})
   .setNegativeButton("Deny",(d,w)->{if(drmPending==request){drmPending=null;twitchDrmChoices.put(origin,false);drmPermission="Denied";request.deny();twitchFailure("Protected-media permission denied",false);}})
   .setOnCancelListener(d->{if(drmPending==request){drmPending=null;twitchDrmChoices.put(origin,false);drmPermission="Denied";request.deny();twitchFailure("Protected-media permission denied",false);}}).create();
  drmDialog.show();
 }
 private void probeTwitchDrm(WebView target){
  if(!twitchOpen||!twitchOrigin(Uri.parse(target.getUrl()==null?"":target.getUrl())))return;
  final long stamp=twitchLoadTime;
  String js="(function(){if(window.__toadtvDrmProbe)return;window.__toadtvDrmProbe='Checking';if(!navigator.requestMediaKeySystemAccess){window.__toadtvDrmProbe='EME unavailable';return;}navigator.requestMediaKeySystemAccess('com.widevine.alpha',[{initDataTypes:['cenc'],audioCapabilities:[{contentType:'audio/mp4; codecs=\\\"mp4a.40.2\\\"'}],videoCapabilities:[{contentType:'video/mp4; codecs=\\\"avc1.42E01E\\\"'}],sessionTypes:['temporary'],distinctiveIdentifier:'optional',persistentState:'optional'}]).then(function(){window.__toadtvDrmProbe='Widevine access supported';},function(e){window.__toadtvDrmProbe='Widevine: '+e.name;});})()";
  if(web==target&&stamp==twitchLoadTime)target.evaluateJavascript(js,null);
 }
 private static final String[] TWITCH_PROFILES={"Default Fire TV WebView","Desktop browser compatibility","Mobile browser compatibility"};
 private void applyTwitchProfile(WebView target){
  String ua=twitchDefaultUa;
  java.util.regex.Matcher m=java.util.regex.Pattern.compile("Chrome/([0-9.]+)").matcher(ua);
  if(twitchProfile!=0&&m.find()){String version=m.group(1);String platform=twitchProfile==1?"X11; Linux x86_64":"Linux; Android "+android.os.Build.VERSION.RELEASE;ua="Mozilla/5.0 ("+platform+") AppleWebKit/537.36 (KHTML, like Gecko) Chrome/"+version+(twitchProfile==2?" Mobile":"")+" Safari/537.36";}
  target.getSettings().setUserAgentString(ua);
 }
 private void loadTwitch(TextView note){if(web==null)return;cancelDrmPrompt();web.stopLoading();applyTwitchProfile(web);twitchLoadTime=android.os.SystemClock.elapsedRealtime();resetTwitchAttempt(false);twitchDiagnostics="Waiting for player diagnostics";drmProbe="Not run (optional test)";drmPermission="Not requested for this page";twitchNote=note;if(note!=null)note.setText("Loading "+TWITCH_PROFILES[twitchProfile]+(twitchTest?" • public Twitch test":" • Prime Video"));web.loadUrl(twitchTest?"https://www.twitch.tv/directory":twitchUrl());}
 private void twitchProfileMenu(TextView note){new android.app.AlertDialog.Builder(activity).setTitle("Browser compatibility").setSingleChoiceItems(TWITCH_PROFILES,twitchProfile,(d,i)->{d.dismiss();twitchProfile=i;twitchRetried=true;twitchTest=false;twitchAlternateTried=false;loadTwitch(note);setTwitchFullscreen(true);}).setNegativeButton("Cancel",null).show();}
 private void showTwitchDiagnostics(){String device=android.os.Build.MANUFACTURER+" "+android.os.Build.MODEL+" • Android "+android.os.Build.VERSION.RELEASE;String engine=twitchDefaultUa;java.util.regex.Matcher m=java.util.regex.Pattern.compile("Chrome/([0-9.]+)").matcher(engine);if(m.find())engine="Chromium "+m.group(1);else engine="Chromium version unavailable";String report=device+"\n"+engine+"\nProfile: "+TWITCH_PROFILES[twitchProfile]+"\n"+twitchDiagnostics+"\nPlayback stage: "+twitchStage+"\nAndroid Widevine: "+twitchNativeDrm+"\nBrowser Widevine probe: "+drmProbe+"\nProtected media permission: "+drmPermission+"\n\nCapability is not proof that the broadcast license was granted.";new android.app.AlertDialog.Builder(activity).setTitle("Playback diagnostics").setMessage(report).setPositiveButton("OK",null).setNeutralButton("Test browser DRM",(d,w)->{if(web!=null&&twitchOpen){twitchProbeRequested=true;drmProbe="Checking";setTwitchFullscreen(false);probeTwitchDrm(web);if(twitchNote!=null)twitchNote.setText("Testing browser DRM capability; reopen Diagnostics for result.");}}).show();}
 private boolean twitchOpen=false,twitchFullscreen=false;
 private int previousSystemUi=0;
 private static final String TWITCH_POPOUT="https://www.twitch.tv/primevideo/popout";
 private String twitchUrl(){return twitchMode==0?TWITCH_POPOUT:twitchMode==1?TWITCH_MOBILE:TWITCH_CHANNEL;}
 private void setTwitchFullscreen(boolean enable){
  if(!twitchOpen||dialog==null||dialog.getWindow()==null||screen==null||frame==null)return;
  twitchFullscreen=enable;View decor=dialog.getWindow().getDecorView();
  for(int i=0;i<screen.getChildCount();i++){View child=screen.getChildAt(i);if(child!=frame)child.setVisibility(enable?View.GONE:View.VISIBLE);}
  if(enable){screen.setPadding(0,0,0,0);screen.setBackgroundColor(Color.BLACK);decor.setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_STABLE);if(web!=null)web.requestFocus();}
  else{decor.setSystemUiVisibility(previousSystemUi);screen.setPadding(activity.dp(16),activity.dp(10),activity.dp(16),activity.dp(10));if(screen.getChildCount()>1)screen.getChildAt(1).requestFocus();}
 }
 private void restoreTwitchWindow(){if(twitchOpen&&dialog!=null&&dialog.getWindow()!=null)dialog.getWindow().getDecorView().setSystemUiVisibility(previousSystemUi);twitchOpen=false;twitchFullscreen=false;}
 private void stopTwitchMonitor(){if(twitchMonitor!=null){handler.removeCallbacks(twitchMonitor);twitchMonitor=null;}}
 private void monitorTwitch(WebView target,TextView note){
  stopTwitchMonitor();twitchMonitor=new Runnable(){public void run(){if(closed||web!=target||page!=2)return;
   final long request=twitchLoadTime;
   long now=android.os.SystemClock.elapsedRealtime();
   if(!twitchTest&&!twitchTimedOut&&drmPending==null){if(!twitchHasPlayed&&now-twitchLoadTime>=START_TIMEOUT_MS)twitchFailure("Playback startup timed out",true);else if(twitchHasPlayed&&now-twitchLastProgress>=STALL_TIMEOUT_MS)twitchFailure("Playback stalled",false);}
   target.evaluateJavascript("(function(){var t=(document.body&&document.body.innerText||'').toLowerCase(),v=document.querySelector('video'),a=document.createElement('video'),m=window.MediaSource;var mime='video/mp4; codecs=\\\"avc1.42E01E, mp4a.40.2\\\"';return JSON.stringify({error:t.indexOf('#4000')>=0,unsupported:t.indexOf('not supported in this browser')>=0,restricted:t.indexOf('not available on this device')>=0||t.indexOf('not available on your device')>=0||t.indexOf('not available in your region')>=0,video:!!v,playing:!!v&&!v.paused&&v.readyState>=2,position:v?v.currentTime:0,paused:!!v&&v.paused,waiting:!!v&&v.readyState<3,eme:!!navigator.requestMediaKeySystemAccess,keys:!!(v&&v.mediaKeys),code:v&&v.error?v.error.code:0,ready:v?v.readyState:-1,network:v?v.networkState:-1,mse:!!m,h264:a.canPlayType(mime)||'no',mseH264:!!(m&&m.isTypeSupported&&m.isTypeSupported(mime)),width:v?v.videoWidth:0,height:v?v.videoHeight:0,drm:window.__toadtvDrmProbe||'Not checked'})})()",value->{
    if(closed||web!=target||request!=twitchLoadTime)return;
    try{Object decoded=new JSONTokener(value).nextValue();if(!(decoded instanceof String))return;JSONObject info=new JSONObject((String)decoded);if(twitchProbeRequested)drmProbe=info.optString("drm","Not checked");
     twitchDiagnostics="Media Source Extensions: "+info.optBoolean("mse")+"\nH.264/AAC browser support: "+info.optString("h264")+"\nMSE H.264/AAC support: "+info.optBoolean("mseH264")+"\nVideo element: "+info.optBoolean("video")+" • ready "+info.optInt("ready")+" • network "+info.optInt("network")+"\nMedia error: "+info.optInt("code")+" • Twitch 4000: "+info.optBoolean("error")+"\nResolution: "+info.optInt("width")+" × "+info.optInt("height")+"\nEME API: "+info.optBoolean("eme")+" • MediaKeys attached: "+info.optBoolean("keys")+"\nPosition: "+info.optDouble("position",0)+" s • paused: "+info.optBoolean("paused")+"\nExplicit device/region restriction: "+info.optBoolean("restricted");
     if(info.optBoolean("playing")){double pos=info.optDouble("position",0);if(twitchLastPosition<0||Math.abs(pos-twitchLastPosition)>0.1){twitchLastProgress=android.os.SystemClock.elapsedRealtime();twitchLastPosition=pos;twitchHasPlayed=true;twitchTimedOut=false;twitchStage="Video advancing";note.setText((twitchTest?"Public Twitch test video playing":"Twitch video playing • US broadcast")+" • "+TWITCH_PROFILES[twitchProfile]);}return;}
     if(info.optBoolean("restricted")){twitchFailure("Twitch reports a device or regional restriction",false);return;}
     if(info.optBoolean("error")||info.optBoolean("unsupported")||info.optInt("code")!=0){
      if(drmPending!=null)return;
      twitchFailure("Twitch playback error "+(info.optBoolean("error")?"4000":info.optInt("code")),false);
     }
    }catch(Exception ignored){}
   });
   handler.postDelayed(this,5000);
  }};handler.postDelayed(twitchMonitor,4500);
 }
 private void open(int index){
  detailGeneration++;disposeWeb();page=2;browsing=false;base(LABELS[index]);twitchMode=0;twitchProfile=0;twitchRetried=false;twitchTest=false;twitchAlternateTried=false;twitchDrmChoices.clear();nativeDrmCheck();drmPermission="Not requested";drmProbe="Not checked";twitchOpen=index==0;if(twitchOpen&&dialog.getWindow()!=null)previousSystemUi=dialog.getWindow().getDecorView().getSystemUiVisibility();
  LinearLayout actions=activity.row();activity.addButton(actions,activity.button("Back to matchup",v->{if(selectedGame!=null)showMatch(selectedGame);else showGames();}));activity.addButton(actions,activity.button("Other source",v->choose(selectedGame)));activity.addButton(actions,activity.button("Reload",v->{if(web!=null){if(index==0){twitchAlternateTried=false;loadTwitch(twitchNote);setTwitchFullscreen(true);}else web.reload();}}));activity.addButton(actions,activity.button("VPN",v->activity.vpn.show()));screen.addView(actions);
  TextView note=activity.secondary("Region: "+REGIONS[index]+" • "+(index==21?"Audio only; no live video":"Official site; game and device availability unverified. Regional terms and sign-in may apply."),12);screen.addView(note);
  if(index==0){LinearLayout twitchActions=activity.row();activity.addButton(twitchActions,activity.button("Alternate Twitch view",v->{if(web==null)return;twitchMode=(twitchMode+1)%3;note.setText("Loading Twitch "+(twitchMode==0?"popout":twitchMode==1?"mobile":"channel")+" player…");twitchTest=false;twitchRetried=true;twitchAlternateTried=false;loadTwitch(note);setTwitchFullscreen(true);}));activity.addButton(twitchActions,activity.button("Playback help",v->new android.app.AlertDialog.Builder(activity).setTitle("Twitch playback").setMessage("Error 4000 can indicate an unsupported video format, browser or unavailable broadcast. The free NFL simulcast may be restricted on TV devices. Try the alternate official Twitch page, disconnect the VPN for US broadcasts, or select another authorized source. No access restrictions are overridden.").setPositiveButton("OK",null).show()));activity.addButton(twitchActions,activity.button("Fullscreen",v->setTwitchFullscreen(true)));screen.addView(twitchActions);LinearLayout diagnosticActions=activity.row();activity.addButton(diagnosticActions,activity.button("Browser mode",v->twitchProfileMenu(note)));activity.addButton(diagnosticActions,activity.button("Diagnostics",v->showTwitchDiagnostics()));activity.addButton(diagnosticActions,activity.button("Public test",v->{twitchTest=!twitchTest;twitchRetried=true;twitchAlternateTried=false;loadTwitch(note);setTwitchFullscreen(true);}));screen.addView(diagnosticActions);}
  frame=new FrameLayout(activity);screen.addView(frame,new LinearLayout.LayoutParams(-1,0,1));
  web=new WebView(activity);web.setBackgroundColor(Color.BLACK);frame.addView(web,new FrameLayout.LayoutParams(-1,-1));WebSettings settings=web.getSettings();if(index==0)twitchDefaultUa=settings.getUserAgentString();
  settings.setJavaScriptEnabled(true);settings.setDomStorageEnabled(true);settings.setMediaPlaybackRequiresUserGesture(true);settings.setAllowFileAccess(false);settings.setAllowContentAccess(false);settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);settings.setSupportMultipleWindows(false);if(index==0){settings.setMediaPlaybackRequiresUserGesture(false);settings.setUseWideViewPort(true);settings.setLoadWithOverviewMode(true);android.webkit.CookieManager.getInstance().setAcceptCookie(true);if(android.os.Build.VERSION.SDK_INT>=21)android.webkit.CookieManager.getInstance().setAcceptThirdPartyCookies(web,true);}
  web.setWebViewClient(new WebViewClient(){
   @Override public boolean shouldOverrideUrlLoading(WebView view,String url){return !"https".equalsIgnoreCase(Uri.parse(url).getScheme());}
   @Override public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest request){return !"https".equalsIgnoreCase(request.getUrl().getScheme());}
   @Override public void onPageFinished(WebView view,String url){if(index==0&&web==view&&!twitchTimedOut)twitchStage="Page loaded; waiting for video";}
   @Override public void onReceivedHttpError(WebView view,WebResourceRequest req,WebResourceResponse response){if(index==0&&web==view&&req.isForMainFrame())twitchFailure("Twitch page HTTP "+response.getStatusCode(),false);}
   @Override public void onReceivedError(WebView view,int code,String description,String url){if(url!=null&&url.equals(view.getUrl())){note.setText("Page failed: "+description+" • try another broadcaster");if(twitchFullscreen&&custom==null)setTwitchFullscreen(false);}}
  });
  web.setWebChromeClient(new WebChromeClient(){
   @Override public void onPermissionRequest(PermissionRequest request){if(index==0)requestTwitchDrm(request);else request.deny();}
   @Override public void onPermissionRequestCanceled(PermissionRequest request){if(drmPending==request){drmPending=null;drmPermission="Request canceled";if(drmDialog!=null){drmDialog.dismiss();drmDialog=null;}}}
   @Override public void onShowCustomView(View view,CustomViewCallback callback){if(custom!=null){callback.onCustomViewHidden();return;}custom=view;customCallback=callback;screen.removeView(frame);dialog.setContentView(view);}
   @Override public void onHideCustomView(){hideCustom();}
  });
  if(index==0){loadTwitch(note);setTwitchFullscreen(true);monitorTwitch(web,note);}else web.loadUrl(URLS[index]);web.requestFocus();
 }
 private void hideCustom(){if(custom==null)return;ViewGroup p=(custom.getParent() instanceof ViewGroup)?(ViewGroup)custom.getParent():null;if(p!=null)p.removeView(custom);custom=null;WebChromeClient.CustomViewCallback cb=customCallback;customCallback=null;if(!closed&&screen!=null&&frame!=null){dialog.setContentView(screen);if(frame.getParent()==null)screen.addView(frame,new LinearLayout.LayoutParams(-1,0,1));}if(cb!=null)cb.onCustomViewHidden();}
 private void disposeWeb(){cancelDrmPrompt();stopTwitchMonitor();twitchNote=null;hideCustom();restoreTwitchWindow();if(web!=null){web.stopLoading();web.onPause();ViewParent p=web.getParent();if(p instanceof ViewGroup)((ViewGroup)p).removeView(web);web.destroy();web=null;}}
 private void showMatch(NflMatchData.Game game){
  selectedGame=game;disposeWeb();page=1;browsing=false;final int generation=++detailGeneration;base(CATEGORY);
  LinearLayout actions=activity.row();activity.addButton(actions,activity.button("Back to games",v->showGames()));activity.addButton(actions,activity.button("Watch options",v->choose(game)));activity.addButton(actions,activity.button("Refresh details",v->showMatch(game)));activity.addButton(actions,activity.button("VPN",v->activity.vpn.show()));screen.addView(actions);
  ScrollView scroll=new ScrollView(activity);scroll.setFocusable(true);scroll.setFillViewport(true);LinearLayout body=new LinearLayout(activity);body.setOrientation(1);scroll.addView(body);screen.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));body.addView(matchupHeader(game));
  final String[] names={"Point spread & totals","Injury report","Team news","Kickoff weather"};
  final TextView[] values=new TextView[names.length];
  if(activity.getResources().getConfiguration().screenWidthDp>=640){
   LinearLayout columns=activity.row();columns.setGravity(Gravity.TOP);LinearLayout left=new LinearLayout(activity),right=new LinearLayout(activity);left.setOrientation(1);right.setOrientation(1);columns.addView(left,new LinearLayout.LayoutParams(0,-2,1));columns.addView(right,new LinearLayout.LayoutParams(0,-2,1));body.addView(columns);
   addCard(left,infoCard(names[0],game,false,values,0));addCard(right,infoCard(names[1],game,true,values,1));addCard(left,infoCard(names[2],game,true,values,2));addCard(right,infoCard(names[3],game,false,values,3));
  }else for(int i=0;i<names.length;i++)addCard(body,infoCard(names[i],game,i==1||i==2,values,i));
  if(actions.getChildCount()>1)actions.getChildAt(1).requestFocus();
  for(int i=0;i<names.length;i++){final int section=i;new Thread(()->{String result;try{switch(section){case 0:result=NflMatchData.odds(game);break;case 1:result=NflMatchData.injuries(game);break;case 2:result=NflMatchData.news(game);break;default:result=NflMatchData.weather(game);}}catch(Exception e){result="Unavailable • "+NflMatchData.error(e);}final String text=result;handler.post(()->{if(!closed&&generation==detailGeneration)values[section].setText(text);});},"NFL-detail-"+i).start();}
 }
 private void load(){
  if(closed||loading)return;loading=true;
  new Thread(()->{try{NflMatchData.Schedule schedule=NflMatchData.schedule(activity);handler.post(()->{loading=false;if(closed)return;games.clear();games.addAll(schedule.games);scheduleStatus=schedule.label;updateList(scheduleStatus);});}catch(Exception e){handler.post(()->{loading=false;if(closed)return;scheduleStatus=(games.isEmpty()?"Schedule unavailable":"Saved schedule • refresh failed")+" • "+NflMatchData.error(e);updateList(scheduleStatus);});}},"ToadTV-NFL-schedule").start();
 }
}
