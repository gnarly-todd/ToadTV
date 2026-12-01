package com.toadtv.player;

import android.app.*;
import android.os.*;
import android.content.*;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import android.text.*;
import androidx.media3.common.MediaItem;
import androidx.media3.common.Player;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.VideoSize;
import androidx.media3.common.AudioAttributes;
import androidx.media3.common.C;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.datasource.DefaultHttpDataSource;
import androidx.media3.datasource.DefaultDataSource;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;
import androidx.media3.ui.PlayerView;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.net.*;
import java.util.concurrent.*;
import java.util.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

@UnstableApi
public class MainActivity extends Activity {
 static final String[] SOURCES={"https://iptv.coldopen.dev/channels.m3u","https://iptv-org.github.io/iptv/countries/us.m3u","https://iptv-org.github.io/iptv/languages/eng.m3u","https://raw.githubusercontent.com/Free-TV/IPTV/master/playlist.m3u8","https://iptv-org.github.io/iptv/index.m3u"};
 static final String[] SOURCE_NAMES={"Cold Open (curated)","IPTV-ORG US","IPTV-ORG English","Free-TV international","IPTV-ORG worldwide"};
 static final int BG=0xff111d27, FG=0xffeef5f8, ACCENT=0xff20b78a;
 SharedPreferences prefs; LinearLayout root; TextView status; EditText search; ListView list; GridView categoryGrid; CategoryAdapter categoryAdapter; boolean browsingCategories=true,globalSearch=false; int categoryPosition=0; String selectedChannelKey=null; PlayerView video; ExoPlayer engine; boolean fullscreen=false; Button fullscreenButton; int previousSystemUi; boolean resumePlayback=false; int qualityHeight=0; Runnable timeoutTask; TextView playerStatus; Handler handler=new Handler();
 List<Playlist.Channel> channels=new ArrayList<>(),shown=new ArrayList<>(); Set<String> favorites=new HashSet<>(); String category="ABC Local Networks",query=""; boolean onlyFav=false,playing=false,loading=false,destroyed=false; int selected=0,attempt=0,playGeneration=0; Playlist.Channel current; ArrayList<String> failures=new ArrayList<>(); Map<String,String> guide=new HashMap<>(); final ExecutorService logoPool=Executors.newFixedThreadPool(3); final LinkedHashMap<String,Bitmap> logos=new LinkedHashMap<String,Bitmap>(32,0.75f,true){protected boolean removeEldestEntry(Map.Entry<String,Bitmap> e){return size()>64;}}; final Set<String> logoPending=new HashSet<>(),logoFailed=new HashSet<>(); String latestStatus=""; boolean guideLoading=false;
 final ExecutorService geoPool=Executors.newFixedThreadPool(3); final Map<String,GeoAvailability.State> geoStates=new HashMap<>(); final Set<String> playbackGeoStates=new HashSet<>(); volatile int geoGeneration=0; int geoPending=0; TextView playerTitle; boolean geoUiScheduled=false;
 @Override public void onCreate(Bundle b){super.onCreate(b);prefs=getSharedPreferences("toadtv",0);favorites=new HashSet<>(prefs.getStringSet("favorites",new HashSet<String>()));home();refresh(false);}
 int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
 TextView text(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(FG);t.setPadding(dp(8),dp(4),dp(8),dp(4));return t;}
 LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setBackgroundColor(BG);l.setPadding(dp(14),dp(10),dp(14),dp(10));return l;}
 LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);return l;}
 Button button(String title,View.OnClickListener cb){Button b=new Button(this);b.setText(title);b.setTextSize(14);b.setAllCaps(false);b.setOnClickListener(cb);return b;}
 void addButton(LinearLayout row,Button b){row.addView(b,new LinearLayout.LayoutParams(0,-2,1));}
 void home(){
  playing=false;browsingCategories=true;onlyFav=false;globalSearch=false;query="";selected=0;selectedChannelKey=null;list=null;search=null;shown.clear();
  root=column();setContentView(root);TextView title=text("ToadTV  •  Categories",24);title.setTextColor(ACCENT);root.addView(title);
  status=text(latestStatus.isEmpty()?"Loading channel library…":latestStatus,13);root.addView(status);
  LinearLayout controls=row();
  addButton(controls,button("Favorites",v->openChannels(null,true,false)));
  addButton(controls,button("Search",v->openChannels(null,false,true)));
  addButton(controls,button("Settings",v->settings()));root.addView(controls);
  categoryGrid=new GridView(this);categoryGrid.setNumColumns(categoryColumns());categoryGrid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
  categoryGrid.setHorizontalSpacing(dp(8));categoryGrid.setVerticalSpacing(dp(8));categoryGrid.setPadding(dp(4),dp(4),dp(4),dp(4));categoryGrid.setClipToPadding(false);
  categoryAdapter=new CategoryAdapter();categoryGrid.setAdapter(categoryAdapter);
  root.addView(categoryGrid,new LinearLayout.LayoutParams(-1,0,1));
  categoryGrid.setOnItemClickListener((p,v,pos,id)->{categoryPosition=pos;openChannels(Playlist.CATEGORIES[pos],false,false);});
  root.addView(text("Select a category to browse its channels",12));filter();
  categoryGrid.requestFocus();categoryGrid.setSelection(categoryPosition);
 }
 int categoryColumns(){int width=getResources().getConfiguration().screenWidthDp;return width>=900?3:width>=480?2:1;}
 class CategoryAdapter extends BaseAdapter {
  final int[] counts=new int[Playlist.CATEGORIES.length];
  void updateCounts(){Arrays.fill(counts,0);Map<String,Integer> indices=new HashMap<>();for(int i=0;i<Playlist.CATEGORIES.length;i++)indices.put(Playlist.CATEGORIES[i],i);
   for(Playlist.Channel c:channels){if(hidden(c))continue;Integer index=indices.get(c.category);if(index!=null)counts[index]++;}notifyDataSetChanged();}
  @Override public int getCount(){return Playlist.CATEGORIES.length;}
  @Override public Object getItem(int position){return Playlist.CATEGORIES[position];}
  @Override public long getItemId(int position){return position;}
  @Override public boolean hasStableIds(){return true;}
  @Override public View getView(int position,View convertView,ViewGroup parent){
   LinearLayout tile;TextView name,count;
   if(convertView==null){tile=new LinearLayout(MainActivity.this);tile.setOrientation(LinearLayout.VERTICAL);tile.setGravity(Gravity.CENTER_VERTICAL);tile.setPadding(dp(14),dp(10),dp(14),dp(10));tile.setMinimumHeight(dp(92));tile.setLayoutParams(new AbsListView.LayoutParams(-1,-2));
    android.graphics.drawable.StateListDrawable bg=new android.graphics.drawable.StateListDrawable();
    bg.addState(new int[]{android.R.attr.state_pressed},tileBackground(0xff247d68,ACCENT));bg.addState(new int[]{android.R.attr.state_selected},tileBackground(0xff234f49,ACCENT));bg.addState(new int[]{android.R.attr.state_focused},tileBackground(0xff234f49,ACCENT));bg.addState(new int[]{},tileBackground(0xff1d2e3a,0xff344958));tile.setBackground(bg);
    name=text("",17);name.setTypeface(null,android.graphics.Typeface.BOLD);name.setPadding(0,0,0,dp(4));tile.addView(name);
    count=text("",13);count.setTextColor(0xffb6c9d2);count.setPadding(0,0,0,0);tile.addView(count);tile.setTag(new TextView[]{name,count});
   }else{tile=(LinearLayout)convertView;TextView[] views=(TextView[])tile.getTag();name=views[0];count=views[1];}
   name.setText(Playlist.CATEGORIES[position]);count.setText(loading&&channels.isEmpty()?"Loading…":counts[position]+(counts[position]==1?" channel":" channels"));return tile;
  }
 }
 android.graphics.drawable.GradientDrawable tileBackground(int color,int stroke){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(color);d.setCornerRadius(dp(8));d.setStroke(dp(2),stroke);return d;}
 void openChannels(String name,boolean favoritesOnly,boolean searchAll){
  if(name!=null)category=name;browsingCategories=false;onlyFav=favoritesOnly;globalSearch=searchAll;query="";selected=0;selectedChannelKey=null;channelScreen();
 }
 void channelScreen(){
  playing=false;browsingCategories=false;categoryGrid=null;categoryAdapter=null;list=null;root=column();setContentView(root);
  TextView title=text(onlyFav?"Favorites":globalSearch?"Search all channels":category,24);title.setTextColor(ACCENT);root.addView(title);
  status=text(latestStatus,13);root.addView(status);
  LinearLayout controls=row();addButton(controls,button("Categories",v->home()));addButton(controls,button("Settings",v->settings()));root.addView(controls);
  search=new EditText(this);search.setSingleLine(true);search.setTextSize(16);search.setHint(globalSearch?"Search all channels":"Search "+(onlyFav?"favorites":"category"));search.setText(query);
  search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void onTextChanged(CharSequence s,int st,int b,int c){query=s.toString();selected=0;selectedChannelKey=null;filter();}public void afterTextChanged(Editable e){}});root.addView(search);
  list=new ListView(this);root.addView(list,new LinearLayout.LayoutParams(-1,0,1));
  list.setOnItemClickListener((p,v,pos,id)->{if(pos>=shown.size())return;selected=pos;selectedChannelKey=shown.get(pos).key();start(shown.get(pos));});
  list.setOnItemLongClickListener((p,v,pos,id)->{if(pos>=shown.size())return false;toggleFav(shown.get(pos));filter();return true;});
  root.addView(text("Select to play • Hold Select for favorites • Back to categories",12));filter();
  if(selectedChannelKey!=null){for(int i=0;i<shown.size();i++)if(selectedChannelKey.equals(shown.get(i).key())){selected=i;break;}}
  if(!shown.isEmpty())list.setSelection(Math.min(selected,shown.size()-1));
  if(globalSearch&&query.trim().isEmpty())search.requestFocus();else list.requestFocus();
 }
 void updateStatus(String s){latestStatus=s;if(!playing&&status!=null)status.setText(s);}
 boolean hidden(Playlist.Channel c){return GeoAvailability.aggregate(c.urls,geoStates)==GeoAvailability.State.RESTRICTED;}
 String displayName(Playlist.Channel c){return GeoAvailability.aggregate(c.urls,geoStates)==GeoAvailability.State.AVAILABLE?GeoAvailability.clean(c.name):c.name;}
 int visibleChannelCount(){int count=0;for(Playlist.Channel c:channels)if(!hidden(c))count++;return count;}
 void refreshGeoUi(){if(destroyed||playing)return;if(browsingCategories){filter();return;}if(list==null)return;int first=list.getFirstVisiblePosition(),top=list.getChildCount()>0?list.getChildAt(0).getTop():0,focus=list.getSelectedItemPosition();String firstKey=first>=0&&first<shown.size()?shown.get(first).key():null;String focusKey=focus>=0&&focus<shown.size()?shown.get(focus).key():null;boolean hadFocus=list.hasFocus();filter();int newFirst=-1,newFocus=-1;for(int i=0;i<shown.size();i++){String key=shown.get(i).key();if(key.equals(firstKey))newFirst=i;if(key.equals(focusKey))newFocus=i;}if(hadFocus&&newFocus>=0)list.setSelection(newFocus);else if(!shown.isEmpty())list.setSelectionFromTop(newFirst>=0?newFirst:Math.min(Math.max(0,first),shown.size()-1),top);}
 void scheduleGeoRefresh(){if(geoUiScheduled)return;geoUiScheduled=true;handler.postDelayed(()->{geoUiScheduled=false;refreshGeoUi();},1000);}
 void scanGeoChannels(){
  final int generation=++geoGeneration;geoStates.clear();playbackGeoStates.clear();
  LinkedHashSet<String> urls=new LinkedHashSet<>();for(Playlist.Channel c:channels)if(c.geoTagged)urls.addAll(c.urls);
  final ArrayList<String> work=new ArrayList<>(urls);geoPending=work.size();final java.util.concurrent.atomic.AtomicInteger index=new java.util.concurrent.atomic.AtomicInteger();
  for(int worker=0;worker<Math.min(3,work.size());worker++)geoPool.execute(()->{while(!Thread.currentThread().isInterrupted()&&generation==geoGeneration){int i=index.getAndIncrement();if(i>=work.size())return;String url=work.get(i);GeoAvailability.State result=GeoAvailability.probe(url);runOnUiThread(()->{if(destroyed||generation!=geoGeneration)return;if(!playbackGeoStates.contains(url))geoStates.put(url,result);geoPending=Math.max(0,geoPending-1);scheduleGeoRefresh();});}});
 }
 void recordPlaybackGeo(String url,GeoAvailability.State state){if(state==GeoAvailability.State.UNKNOWN)return;geoStates.put(url,state);playbackGeoStates.add(url);if(playing&&current!=null&&playerTitle!=null)playerTitle.setText(displayName(current));scheduleGeoRefresh();}
 void filter(){if(playing)return;if(browsingCategories){if(categoryAdapter!=null)categoryAdapter.updateCounts();if(!loading)updateStatus(visibleChannelCount()+" channels  •  16 categories"+(geoPending>0?"  •  Checking regional availability ("+geoPending+")":"")+(failures.isEmpty()?"":"  •  "+failures.size()+" source(s) unavailable"));return;}if(list==null)return;shown=new ArrayList<>();String q=query.trim().toLowerCase(Locale.ROOT);ArrayList<String> labels=new ArrayList<>();for(Playlist.Channel c:channels){if(hidden(c))continue;if(!onlyFav&&!globalSearch&&!category.equals(c.category))continue;if(globalSearch&&q.isEmpty())continue;if(onlyFav&&!favorites.contains(c.key()))continue;if(!q.isEmpty()&&!(displayName(c)+" "+c.group+" "+c.category).toLowerCase(Locale.ROOT).contains(q))continue;shown.add(c);String epg=guide.get(c.id);labels.add((favorites.contains(c.key())?"★  ":"")+displayName(c)+"  ·  "+c.category+(epg==null?"":"\n"+epg));}list.setAdapter(new ChannelAdapter(new ArrayList<>(shown),labels));if(!loading)updateStatus(visibleChannelCount()+" channels  •  "+shown.size()+" shown"+(geoPending>0?"  •  Checking regional availability ("+geoPending+")":"")+(failures.isEmpty()?"":"  •  "+failures.size()+" source(s) unavailable"));}
 class ChannelAdapter extends ArrayAdapter<String> {
  final List<Playlist.Channel> items; final List<String> labels;
  ChannelAdapter(List<Playlist.Channel> items,List<String> labels){super(MainActivity.this,17367043,labels);this.items=items;this.labels=labels;}
  @Override public View getView(int pos,View reuse,ViewGroup parent){LinearLayout item=row();item.setPadding(dp(6),dp(5),dp(6),dp(5));item.setGravity(16);ImageView icon=new ImageView(MainActivity.this);icon.setScaleType(ImageView.ScaleType.FIT_CENTER);item.addView(icon,new LinearLayout.LayoutParams(dp(52),dp(40),0));TextView label=text(labels.get(pos),16);item.addView(label,new LinearLayout.LayoutParams(0,-2,1));String url=items.get(pos).logo;if(Playlist.valid(url)&&prefs.getString("logos","on").equals("on")){Bitmap b=logos.get(url);if(b!=null)icon.setImageBitmap(b);else fetchLogo(url,this);}return item;}
 }
 void fetchLogo(String url,ChannelAdapter adapter){if(logoFailed.contains(url)||!logoPending.add(url))return;logoPool.execute(()->{Bitmap bitmap=null;try{HttpURLConnection h=(HttpURLConnection)new URL(url).openConnection();h.setConnectTimeout(4500);h.setReadTimeout(4500);try{if(h.getResponseCode()==200){try(InputStream in=h.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] a=new byte[4096];int n;while((n=in.read(a))!=-1){if(out.size()+n>1500000)throw new IOException("Logo too large");out.write(a,0,n);}byte[] data=out.toByteArray();BitmapFactory.Options opts=new BitmapFactory.Options();opts.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(data,0,data.length,opts);if(opts.outWidth>0&&opts.outHeight>0){opts.inSampleSize=1;while(Math.max(opts.outWidth,opts.outHeight)/opts.inSampleSize>256)opts.inSampleSize*=2;opts.inJustDecodeBounds=false;bitmap=BitmapFactory.decodeByteArray(data,0,data.length,opts);}}}}finally{h.disconnect();}}catch(Exception ignored){}final Bitmap result=bitmap;runOnUiThread(()->{logoPending.remove(url);if(destroyed)return;if(result==null){logoFailed.add(url);}else{logos.put(url,result);if(list!=null&&list.getAdapter()==adapter&&!playing)adapter.notifyDataSetChanged();}});});}
 void toggleFav(Playlist.Channel c){if(!favorites.add(c.key()))favorites.remove(c.key());prefs.edit().putStringSet("favorites",new HashSet<>(favorites)).apply();Toast.makeText(this,favorites.contains(c.key())?"Added to favorites":"Removed from favorites",0).show();}
 Set<String> enabled(){return new HashSet<>(prefs.getStringSet("sources",new HashSet<>(Arrays.asList("0","1","2"))));}
 void settings(){String[] opts={"Playlist sources","Refresh channels now","Add / edit custom M3U URL","Add / edit XMLTV guide URL","Refresh program guide","Toggle channel logos","About & source policy"};new AlertDialog.Builder(this).setTitle("Settings").setItems(opts,(d,i)->{switch(i){case 0:sourceSettings();break;case 1:refresh(true);break;case 2:editUrl("Custom public M3U URL","custom",()->refresh(true));break;case 3:editUrl("Public XMLTV guide URL","epg",()->loadGuide());break;case 4:loadGuide();break;case 5:boolean on=!prefs.getString("logos","on").equals("on");prefs.edit().putString("logos",on?"on":"off").apply();filter();break;default:new AlertDialog.Builder(this).setTitle("ToadTV 0.1.6").setMessage("No account, telemetry, or app-inserted ads. Public streams only. Listings may be unavailable, geo-restricted, or carry broadcaster ads. Use streams you are authorized to view. AndroidX Media3 playback; availability varies by device. Daily refresh occurs when opened.").setPositiveButton("OK",null).show();}}).show();}
 void sourceSettings(){Set<String> en=enabled();boolean[] checked=new boolean[SOURCES.length];for(int i=0;i<checked.length;i++)checked[i]=en.contains(""+i);new AlertDialog.Builder(this).setTitle("Public playlist sources").setMultiChoiceItems(SOURCE_NAMES,checked,(d,i,b)->checked[i]=b).setPositiveButton("Apply",(d,i)->{Set<String> next=new HashSet<>();for(int j=0;j<checked.length;j++)if(checked[j])next.add(""+j);prefs.edit().putStringSet("sources",next).apply();refresh(true);}).setNegativeButton("Cancel",null).show();}
 void editUrl(String title,String key,Runnable after){EditText edit=new EditText(this);edit.setSingleLine(true);edit.setText(prefs.getString(key,""));edit.setHint("https://… (empty removes)");new AlertDialog.Builder(this).setTitle(title).setView(edit).setPositiveButton("Save",(d,i)->{String url=edit.getText().toString().trim();if(!url.isEmpty()&&!Playlist.valid(url)){Toast.makeText(this,"Use a valid HTTP(S) URL",1).show();return;}prefs.edit().putString(key,url).apply();after.run();}).setNegativeButton("Cancel",null).show();}
 String read(File f)throws IOException{try(InputStream in=new FileInputStream(f);ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>30000000)throw new IOException("Cache too large");out.write(b,0,n);}return new String(out.toByteArray(),StandardCharsets.UTF_8);}}
 void write(File f,String text)throws IOException{File tmp=new File(f.getPath()+".tmp");try(OutputStream out=new FileOutputStream(tmp)){out.write(text.getBytes(StandardCharsets.UTF_8));}if(!tmp.renameTo(f)){tmp.delete();throw new IOException("Cache update failed");}}
 void refresh(boolean force){if(loading){Toast.makeText(this,"Refresh already running",0).show();return;}loading=true;updateStatus("Refreshing public playlists…");if(browsingCategories&&categoryAdapter!=null)categoryAdapter.notifyDataSetChanged();Set<String> en=enabled();String custom=prefs.getString("custom","");ArrayList<String> urls=new ArrayList<>();for(int i=0;i<SOURCES.length;i++)if(en.contains(""+i))urls.add(SOURCES[i]);if(!custom.isEmpty())urls.add(custom);new Thread(()->{ArrayList<Playlist.Channel> all=new ArrayList<>();ArrayList<String> errs=new ArrayList<>();for(String url:urls){File f=new File(getCacheDir(),"m3u-"+UUID.nameUUIDFromBytes(url.getBytes(StandardCharsets.UTF_8)));try{String data;if(!force&&f.exists()&&System.currentTimeMillis()-f.lastModified()<86400000L){data=read(f);}else{try{data=Playlist.download(url,25000000);if(Playlist.parse(data).isEmpty())throw new IOException("Empty playlist");try{write(f,data);}catch(Exception ignored){}}catch(Exception e){errs.add(Playlist.redact(url));if(!f.exists())continue;data=read(f);}}all.addAll(Playlist.parse(data,url.equals(SOURCES[1])?"US":""));}catch(Exception e){errs.add(Playlist.redact(url));}}
 List<Playlist.Channel> merged=Playlist.merge(all);runOnUiThread(()->{if(destroyed)return;loading=false;channels=merged;failures=errs;scanGeoChannels();filter();if(channels.isEmpty())updateStatus("No channels loaded. Check connection and playlist sources.");else if(playing)latestStatus=channels.size()+" channels";if(!prefs.getString("epg","").isEmpty())loadGuide();});}).start();}
 void loadGuide(){String url=prefs.getString("epg","");if(url.isEmpty()){guide.clear();filter();return;}if(guideLoading)return;guideLoading=true;new Thread(()->{try{Map<String,String> entries=Guide.parse(Playlist.download(url,30000000),System.currentTimeMillis());runOnUiThread(()->{guideLoading=false;if(destroyed)return;guide=entries;filter();Toast.makeText(this,"Guide loaded: "+entries.size()+" channels",0).show();});}catch(Exception e){runOnUiThread(()->{guideLoading=false;if(!destroyed)Toast.makeText(this,"Guide unavailable",1).show();});}}).start();}
 void start(Playlist.Channel c){fullscreen=false;current=c;attempt=0;playing=true;resumePlayback=false;playerScreen();tryStream();}
 void playerScreen(){
  root=column();setContentView(root);playerTitle=text(displayName(current),22);playerTitle.setTextColor(ACCENT);root.addView(playerTitle);
  String now=guide.get(current.id);if(now!=null)root.addView(text(now,14));
  playerStatus=text("Connecting…",13);root.addView(playerStatus);
  video=new PlayerView(this);video.setUseController(false);video.setKeepScreenOn(true);video.setOnClickListener(v->setFullscreen(!fullscreen));video.setFocusable(false);
  root.addView(video,new LinearLayout.LayoutParams(-1,0,1));
  LinearLayout controls=row();Button back=button("Channels",v->stopToHome());addButton(controls,back);
  addButton(controls,button("Next source",v->nextSource("Manual switch")));addButton(controls,button("Favorite",v->toggleFav(current)));root.addView(controls);
  LinearLayout controls2=row();addButton(controls2,button("Play / pause",v->{if(engine==null){if(attempt<0)attempt=0;tryStream();}else if(engine.getPlayWhenReady())engine.pause();else engine.play();}));
  addButton(controls2,button("Quality",v->chooseQuality()));addButton(controls2,button("Info",v->info()));root.addView(controls2);
  fullscreenButton=button("Fullscreen",v->setFullscreen(true));root.addView(fullscreenButton);back.requestFocus();
 }
 void applyFullscreenSystemUi(){
  if(fullscreen)getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
 }
 void setFullscreen(boolean enable){
  if(!playing||video==null||fullscreen==enable)return;
  if(enable)previousSystemUi=getWindow().getDecorView().getSystemUiVisibility();
  fullscreen=enable;
  for(int i=0;i<root.getChildCount();i++){View child=root.getChildAt(i);if(child!=video)child.setVisibility(enable?View.GONE:View.VISIBLE);}
  root.setPadding(enable?0:dp(14),enable?0:dp(10),enable?0:dp(14),enable?0:dp(10));
  root.setBackgroundColor(enable?0xff000000:BG);
  video.setFocusableInTouchMode(enable);video.setFocusable(enable);
  if(enable){video.requestFocus();applyFullscreenSystemUi();Toast.makeText(this,"Back, Select or tap video to exit fullscreen",Toast.LENGTH_SHORT).show();}
  else{getWindow().getDecorView().setSystemUiVisibility(previousSystemUi);if(fullscreenButton!=null)fullscreenButton.requestFocus();}
 }
 @Override public boolean dispatchKeyEvent(KeyEvent event){
  int key=event.getKeyCode();
  if(playing&&(key==KeyEvent.KEYCODE_MENU||(fullscreen&&(key==KeyEvent.KEYCODE_DPAD_CENTER||key==KeyEvent.KEYCODE_ENTER||key==KeyEvent.KEYCODE_NUMPAD_ENTER)))){
   if(event.getAction()==KeyEvent.ACTION_UP&&!event.isCanceled())setFullscreen(!fullscreen);
   return true;
  }
  return super.dispatchKeyEvent(event);
 }
 @Override public void onWindowFocusChanged(boolean focused){super.onWindowFocusChanged(focused);if(focused&&fullscreen)applyFullscreenSystemUi();}
 @Override public void onConfigurationChanged(android.content.res.Configuration config){super.onConfigurationChanged(config);if(browsingCategories&&categoryGrid!=null)categoryGrid.setNumColumns(categoryColumns());}
 void chooseQuality(){
  String[] names={"Auto","Up to 2160p","Up to 1080p","Up to 720p","Up to 480p","Up to 360p"};int[] heights={0,2160,1080,720,480,360};
  new AlertDialog.Builder(this).setTitle("Video quality (maximum)").setItems(names,(d,i)->{qualityHeight=heights[i];prefs.edit().putInt("qualityHeight",qualityHeight).apply();applyQuality();}).show();
 }
 void applyQuality(){if(engine==null)return;int width=qualityHeight==0?Integer.MAX_VALUE:qualityHeight*16/9;int height=qualityHeight==0?Integer.MAX_VALUE:qualityHeight;engine.setTrackSelectionParameters(engine.getTrackSelectionParameters().buildUpon().setMaxVideoSize(width,height).build());}
 void cancelTimeout(){if(timeoutTask!=null){handler.removeCallbacks(timeoutTask);timeoutTask=null;}}
 void armTimeout(final int gen,final ExoPlayer target){cancelTimeout();timeoutTask=()->{if(playing&&gen==playGeneration&&target==engine&&target.getPlayWhenReady()&&target.getPlaybackState()!=Player.STATE_READY)nextSource("Connection or buffering timed out");};handler.postDelayed(timeoutTask,30000);}
 void releaseEngine(){++playGeneration;cancelTimeout();if(video!=null)video.setPlayer(null);ExoPlayer previous=engine;engine=null;if(previous!=null)previous.release();}
 void tryStream(){
  if(!playing||destroyed||video==null||current==null||current.urls.isEmpty())return;
  releaseEngine();if(attempt<0)attempt=0;final int gen=playGeneration;String url=current.urls.get(attempt);playerStatus.setText("Connecting • Source "+(attempt+1)+"/"+current.urls.size());
  try{
   DefaultHttpDataSource.Factory http=new DefaultHttpDataSource.Factory().setUserAgent("ToadTV/0.1.6").setConnectTimeoutMs(12000).setReadTimeoutMs(18000);
   DefaultMediaSourceFactory mediaSources=new DefaultMediaSourceFactory(new DefaultDataSource.Factory(this,http));
   final ExoPlayer target=new ExoPlayer.Builder(this).setMediaSourceFactory(mediaSources).build();engine=target;video.setPlayer(target);
   target.setAudioAttributes(new AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(),true);target.setHandleAudioBecomingNoisy(true);
   qualityHeight=prefs.getInt("qualityHeight",0);applyQuality();
   target.addListener(new Player.Listener(){
    boolean active(){return playing&&gen==playGeneration&&engine==target&&!destroyed;}
    void render(){if(!active())return;VideoSize size=target.getVideoSize();String dimensions=size.width>0?" • "+size.width+"×"+size.height:"";String state=target.getPlaybackState()==Player.STATE_BUFFERING?"Buffering":target.isPlaying()?"Playing":target.getPlaybackState()==Player.STATE_READY?"Paused":"Connecting";playerStatus.setText(state+dimensions+" • Source "+(attempt+1)+"/"+current.urls.size());}
    @Override public void onPlaybackStateChanged(int state){if(!active())return;if(state==Player.STATE_ENDED){handler.post(()->{if(active())nextSource("Stream ended");});return;}if(state==Player.STATE_READY)cancelTimeout();else if(state==Player.STATE_BUFFERING&&target.getPlayWhenReady())armTimeout(gen,target);render();}
    @Override public void onIsPlayingChanged(boolean value){if(active()&&value)recordPlaybackGeo(url,GeoAvailability.State.AVAILABLE);render();}
    @Override public void onPlayWhenReadyChanged(boolean ready,int reason){if(!active())return;if(!ready)cancelTimeout();else if(target.getPlaybackState()==Player.STATE_BUFFERING)armTimeout(gen,target);render();}
    @Override public void onVideoSizeChanged(VideoSize size){render();}
    @Override public void onPlayerError(PlaybackException error){handler.post(()->{if(active()){
 Throwable cause=error;while(cause!=null){if(cause instanceof androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException){androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException response=(androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException)cause;String body=response.responseBody==null?"":new String(response.responseBody,StandardCharsets.UTF_8);if(GeoAvailability.regionalDenial(response.responseCode,body))recordPlaybackGeo(url,GeoAvailability.State.RESTRICTED);break;}cause=cause.getCause();}
 nextSource("Playback error: "+error.getErrorCodeName());}});}
   });
   target.setMediaItem(MediaItem.fromUri(Uri.parse(url)));target.prepare();target.play();armTimeout(gen,target);
  }catch(Exception e){handler.post(()->{if(playing&&gen==playGeneration)nextSource("Cannot open stream");});}
 }
 void nextSource(String reason){if(!playing)return;releaseEngine();if(attempt+1<current.urls.size()){attempt++;tryStream();}else{playerStatus.setText(reason+" • No more sources. Use Next source to retry.");attempt=-1;if(fullscreen)setFullscreen(false);}}
 void info(){int i=Math.max(0,attempt);new AlertDialog.Builder(this).setTitle("Stream diagnostics").setMessage("Channel: "+displayName(current)+"\nID: "+current.id+"\nCategory: "+current.category+"\nOriginal group: "+current.group+"\nSource: "+Playlist.redact(current.urls.get(i))+"\nAvailable sources: "+current.urls.size()+"\nPlayback engine: Media3 ExoPlayer 1.8.0\nQuality cap: "+(qualityHeight==0?"Auto":qualityHeight+"p")+"\n"+playerStatus.getText()).setPositiveButton("OK",null).show();}
 void stopToHome(){if(fullscreen)setFullscreen(false);resumePlayback=false;playing=false;releaseEngine();video=null;channelScreen();}
 @Override public void onBackPressed(){if(fullscreen)setFullscreen(false);else if(playing)stopToHome();else if(!browsingCategories)home();else super.onBackPressed();}
 @Override protected void onStart(){super.onStart();if(playing&&resumePlayback){resumePlayback=false;tryStream();}}
 @Override protected void onStop(){super.onStop();if(playing&&engine!=null){resumePlayback=engine.getPlayWhenReady();releaseEngine();playerStatus.setText("Playback stopped • Play to reconnect");}}
 @Override protected void onDestroy(){destroyed=true;resumePlayback=false;releaseEngine();logoPool.shutdownNow();++geoGeneration;geoPool.shutdownNow();handler.removeCallbacksAndMessages(null);super.onDestroy();}
}
