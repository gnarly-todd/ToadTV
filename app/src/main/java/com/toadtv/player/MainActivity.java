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
 static final String BUILTIN_UHD="builtin:free-uhd";
 static final String[] SOURCES={"https://iptv.coldopen.dev/channels.m3u","https://broadcastatlas.com/official.m3u","https://iptv-org.github.io/iptv/countries/us.m3u","https://iptv-org.github.io/iptv/languages/eng.m3u","https://raw.githubusercontent.com/Free-TV/IPTV/master/playlist.m3u8","https://iptv-org.github.io/iptv/index.m3u","https://nexonic-technologies.github.io/nexonic-iptv/playlists/verified.m3u","https://dearbulut.github.io/iptv/playlists/country/us.m3u","https://raw.githubusercontent.com/RW1986/IPTV/main/lineup.m3u8",BUILTIN_UHD,"https://iptvmate.net/files/xxx.m3u","https://raw.githubusercontent.com/BuddyChewChew/app-m3u-generator/refs/heads/main/playlists/plutotv_us.m3u","https://raw.githubusercontent.com/BuddyChewChew/app-m3u-generator/refs/heads/main/playlists/tubi_all.m3u","https://raw.githubusercontent.com/BuddyChewChew/app-m3u-generator/main/playlists/samsungtvplus_us.m3u","https://raw.githubusercontent.com/BuddyChewChew/app-m3u-generator/refs/heads/main/playlists/roku_all.m3u","https://www.apsattv.com/uslg.m3u","https://raw.githubusercontent.com/BuddyChewChew/app-m3u-generator/refs/heads/main/playlists/plex_all.m3u","https://www.apsattv.com/vizio.m3u","https://www.apsattv.com/xumo.m3u","https://www.apsattv.com/localnow.m3u","https://www.apsattv.com/firetv.m3u","https://www.apsattv.com/freelivesports.m3u","https://www.apsattv.com/whaletvplus_us.m3u","https://www.apsattv.com/tablo.m3u","https://iptv-org.github.io/iptv/categories/sports.m3u"};
 static final String[] SOURCE_NAMES={"Cold Open (curated)","Broadcast Atlas • official","IPTV-ORG US","IPTV-ORG English","Free-TV international","IPTV-ORG worldwide","Nexonic • recently checked","dearbulut • US","RW1986 • free FAST","Free UHD • curated candidates","XXX (Adults Only)","Pluto TV","Tubi","Samsung TV Plus","Roku","LG Channels","Plex","Vizio","Xumo","Local Now","Amazon Fire TV","Live Sports","Whale TV Plus","Tablo","IPTV-ORG Sports"};
 static final int BG=0xff0b1521, FG=0xfff1f5f9, ACCENT=0xff8df950, CARD=0xff192a3a, MUTED=0xffa6bacb, BORDER=0xff34495b, TEAL=0xff14b8a6;
 SharedPreferences prefs; LinearLayout root; TextView status; EditText search; ListView list; GridView categoryGrid; CategoryAdapter categoryAdapter; boolean browsingCategories=true,globalSearch=false; int categoryPosition=0; String selectedChannelKey=null; PlayerView video; ExoPlayer engine; boolean fullscreen=false; Button fullscreenButton; int previousSystemUi; boolean resumePlayback=false; int qualityHeight=0; Runnable timeoutTask; TextView playerStatus; Handler handler=new Handler();
 List<Playlist.Channel> originalAccepted=new ArrayList<>(),originalRejected=new ArrayList<>(); Map<String,List<Playlist.Channel>> customChannels=new LinkedHashMap<>(); List<Playlist.Channel> rejected=new ArrayList<>(); List<Playlist.Channel> channels=new ArrayList<>(),shown=new ArrayList<>(); Set<String> favorites=new HashSet<>(); String category="ABC Local Networks",query=""; boolean onlyFav=false,playing=false,loading=false,destroyed=false; int selected=0,attempt=0,playGeneration=0; Playlist.Channel current; ArrayList<String> failures=new ArrayList<>(); Map<String,String> guide=new HashMap<>(); final ThreadPoolExecutor logoPool=new ThreadPoolExecutor(1,1,0L,TimeUnit.MILLISECONDS,new ArrayBlockingQueue<Runnable>(12)); final android.util.LruCache<String,Bitmap> logos=new android.util.LruCache<String,Bitmap>(4*1024*1024){@Override protected int sizeOf(String key,Bitmap value){return value.getAllocationByteCount();}}; final Set<String> logoPending=new HashSet<>(); final Map<String,Long> logoFailed=new HashMap<>(); final Map<String,Button> navButtons=new LinkedHashMap<>(),settingsTabs=new LinkedHashMap<>(); String activeNav="Home"; boolean logoUiScheduled=false; String latestStatus=""; boolean guideLoading=false;volatile boolean disableChannelImages=true;
 static final int SCAN_WORKERS=3; final ThreadPoolExecutor geoPool=new ThreadPoolExecutor(SCAN_WORKERS,SCAN_WORKERS,0L,TimeUnit.MILLISECONDS,new LinkedBlockingQueue<Runnable>(SCAN_WORKERS)); final Map<String,GeoAvailability.State> geoStates=new HashMap<>(); final Set<String> playbackGeoStates=new HashSet<>(); final Map<String,Long> healthTimes=new HashMap<>(); boolean healthSaveScheduled=false; final Set<String> dirtyHealth=new HashSet<>();final Map<String,String> dirtyFormats=new HashMap<>();final Map<String,Long> dirtyChecked=new HashMap<>(); long recentHealthyAt=0; volatile boolean healthPaused=false,healthPlaybackActive=false; final Runnable saveHealthTask=()->{if(this.categoryBackgroundPaused){handler.postDelayed(saveHealthTaskRunner(),5000);}else if(!playing&&!browsingCategories&&listMoving()){handler.postDelayed(saveHealthTaskRunner(),1000);}else saveHealthCache();}; volatile int geoGeneration=0; int geoPending=0; TextView playerTitle; boolean geoUiScheduled=false; boolean adultsUnlocked=false; boolean auditRunning=false; int auditDone=0,auditTotal=0; final Map<String,GeoAvailability.State> auditStates=new HashMap<>(); TextView emptyMessage; Dialog settingsDialog; LinearLayout settingsItems; String settingsTab="General"; FrameLayout playerFrame; LinearLayout playerTop,playerBottom; Button playButton,qualityButton,sourceButton,favoriteButton,muteButton,captionsButton; boolean overlayVisible=true,muted=false,captions=true; final Runnable hideOverlay=()->hidePlayerOverlay();
 @Override public void onCreate(Bundle b){super.onCreate(b);android.util.Log.i("ToadTVStartup","onCreate SDK="+Build.VERSION.SDK_INT+" model="+Build.MODEL+" maxHeapMiB="+Runtime.getRuntime().maxMemory()/1048576);prefs=getSharedPreferences("toadtv",0);LogoArt.initialize(this);android.util.Log.i("ToadTVStartup","Category artwork ready");disableChannelImages=prefs.getBoolean("disableChannelImages",true);if(!prefs.getBoolean("freeSourcesV2",false)){Set<String> sources=enabled();sources.addAll(Arrays.asList("5","6","7"));prefs.edit().putStringSet("sources",sources).putBoolean("freeSourcesV2",true).apply();}if(!prefs.getBoolean("uhdSourcesV1",false)){Set<String> sources=enabled();sources.add("9");prefs.edit().putStringSet("sources",sources).putBoolean("uhdSourcesV1",true).apply();}favorites=new HashSet<>(prefs.getStringSet("favorites",new HashSet<String>()));migratePromotedSources();ensureCustomTitles();loadFormats();android.util.Log.i("ToadTVStartup","Preferences ready");home();android.util.Log.i("ToadTVStartup","Home ready");refresh(false);}
 int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
 TextView text(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(FG);t.setPadding(dp(6),dp(3),dp(6),dp(3));return t;}
 TextView heading(String s,int size){TextView t=text(s,size);t.setTypeface(android.graphics.Typeface.create("sans-serif-medium",0));return t;}
 TextView secondary(String s,int size){TextView t=text(s,size);t.setTextColor(MUTED);return t;}
 LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setBackgroundColor(BG);l.setPadding(dp(16),dp(10),dp(16),dp(10));return l;}
 LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 android.graphics.drawable.StateListDrawable interactive(int normal,boolean active){
  android.graphics.drawable.StateListDrawable d=new android.graphics.drawable.StateListDrawable();
  d.addState(new int[]{android.R.attr.state_pressed},tileBackground(0xff2d6547,ACCENT));d.addState(new int[]{android.R.attr.state_focused},tileBackground(0xff254b3b,ACCENT));d.addState(new int[]{android.R.attr.state_selected},tileBackground(0xff254b3b,ACCENT));d.addState(new int[]{},tileBackground(normal,active?ACCENT:BORDER));return d;
 }
 Button button(String title,View.OnClickListener cb){Button b=new Button(this);b.setText(title);b.setTextColor(FG);b.setTextSize(14);b.setAllCaps(false);b.setTypeface(android.graphics.Typeface.create("sans-serif-medium",0));b.setMinHeight(dp(44));b.setMinimumHeight(dp(44));b.setMinWidth(0);b.setMinimumWidth(0);b.setPadding(dp(8),dp(6),dp(8),dp(6));b.setBackground(interactive(CARD,false));b.setOnClickListener(cb);return b;}
 void addButton(LinearLayout row,Button b){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(dp(3),dp(3),dp(3),dp(3));row.addView(b,p);}
 LinearLayout brand(){LinearLayout bar=row();ImageView mark=new ImageView(this);mark.setImageResource(R.drawable.toad_mark);bar.addView(mark,new LinearLayout.LayoutParams(dp(39),dp(39)));TextView word=heading("ToadTV",25);android.text.SpannableString styled=new android.text.SpannableString("ToadTV");styled.setSpan(new android.text.style.ForegroundColorSpan(ACCENT),4,6,0);word.setText(styled);word.setTypeface(android.graphics.Typeface.create("sans-serif-black",android.graphics.Typeface.ITALIC));bar.addView(word);return bar;}
 android.graphics.drawable.StateListDrawable tabBackground(boolean active){
  android.graphics.drawable.StateListDrawable d=new android.graphics.drawable.StateListDrawable();
  d.addState(new int[]{android.R.attr.state_pressed},tileBackground(active?0xff376b42:0xff264b4b,ACCENT));
  d.addState(new int[]{android.R.attr.state_focused},tileBackground(active?0xff285f37:0xff243a49,0xffe0f5e3));
  d.addState(new int[]{},tileBackground(active?0xff245937:CARD,active?ACCENT:BORDER));return d;
 }
 void styleTab(Button b,boolean active){b.setBackground(tabBackground(active));b.setTextColor(active?ACCENT:FG);b.setTypeface(android.graphics.Typeface.create("sans-serif-medium",active?android.graphics.Typeface.BOLD:android.graphics.Typeface.NORMAL));b.setSelected(active);}
 void updateNav(String active){activeNav=active;for(Map.Entry<String,Button> e:navButtons.entrySet())styleTab(e.getValue(),e.getKey().equals(active));}
 void nav(String active){
  navButtons.clear();LinearLayout header=row();header.addView(brand());root.addView(header);
  LinearLayout nav=row();for(String n:new String[]{"Home","Favorites","Search","Settings"}){Button b=button(n,v->{switch(n){case "Home":home();break;case "Favorites":openChannels(null,true,false);break;case "Search":openChannels(null,false,true);break;default:settings();}});navButtons.put(n,b);addButton(nav,b);}
  updateNav(active);
  if(getResources().getConfiguration().screenWidthDp>=640){header.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));header.addView(nav,new LinearLayout.LayoutParams(0,-2,4));}else root.addView(nav);
 }
 void setupSearch(EditText field){field.setSingleLine(true);field.setTextColor(FG);field.setHintTextColor(MUTED);field.setTextSize(16);field.setPadding(dp(14),dp(8),dp(14),dp(8));field.setBackground(interactive(CARD,false));field.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);}
 void home(){
  final long homeStart=android.os.SystemClock.uptimeMillis();cancelCategoryCountJob();handler.removeCallbacks(manualListRefresh);cancelCategoryBack();handler.removeCallbacks(refreshAfterScroll);handler.removeCallbacks(resumeScanAfterScroll);listScrolling=false;scrollingScanPause=false;adultsUnlocked=false;playing=false;browsingCategories=true;onlyFav=false;globalSearch=false;query="";selected=0;selectedChannelKey=null;list=null;search=null;shown=Collections.emptyList();emptyMessage=null;rowDetails.clear();
  root=column();setContentView(root);nav("Home");root.addView(heading("Browse by category",24));status=secondary(latestStatus.isEmpty()?"Loading channel library…":latestStatus,13);status.setPadding(dp(10),dp(6),dp(10),dp(6));status.setFocusable(false);status.setClickable(false);root.addView(status);
  categoryGrid=new GridView(this);categoryGrid.setNumColumns(categoryColumns());categoryGrid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);categoryGrid.setHorizontalSpacing(dp(9));categoryGrid.setVerticalSpacing(dp(9));categoryGrid.setPadding(dp(3),dp(5),dp(3),dp(5));categoryGrid.setClipToPadding(false);categoryGrid.setSelector(new android.graphics.drawable.ColorDrawable(0));
  categoryAdapter=new CategoryAdapter();categoryGrid.setAdapter(categoryAdapter);root.addView(categoryGrid,new LinearLayout.LayoutParams(-1,0,1));
  categoryGrid.setOnItemClickListener((p,v,pos,id)->{if(p!=categoryGrid||categoryAdapter==null||pos<0||pos>=categoryAdapter.getCount())return;categoryPosition=pos;openChannels((String)categoryAdapter.getItem(pos),false,false);});
  root.addView(secondary("Select a category  •  Browse live TV",12));if(loading)updateStatus(latestStatus.isEmpty()?"Loading channel library…":latestStatus);else updateCategoryStatus();categoryGrid.requestFocus();if(categoryAdapter.getCount()>0)categoryGrid.setSelection(Math.min(categoryPosition,categoryAdapter.getCount()-1));resumeCategoryBackground();requestCategoryCountRefresh(350);android.util.Log.i("ToadTVPerf","Home setup "+(android.os.SystemClock.uptimeMillis()-homeStart)+" ms");
 }
 int categoryColumns(){int width=getResources().getConfiguration().screenWidthDp;return width>=640?3:2;}
 // Category counts are a presentation cache, never the source of channel membership.
 final Map<String,Integer> cachedCategoryCounts=new HashMap<>();
 int cachedVisibleCount=-1;
 Runnable categoryCountJob;
 boolean categoryCountsDirty=false;
 void cancelCategoryCountJob(){if(categoryCountJob!=null){handler.removeCallbacks(categoryCountJob);categoryCountJob=null;}}
 void updateCategoryStatus(){if(!browsingCategories||categoryAdapter==null||loading)return;String count=cachedVisibleCount<0?"Channels ready":cachedVisibleCount+" channels";updateStatus(count+"  •  "+categoryAdapter.getCount()+" categories"+(geoPending>0?"  •  Checking stream availability ("+geoPending+")":"")+(failures.isEmpty()?"":"  •  "+failures.size()+" source(s) unavailable"));}
 void requestCategoryCountRefresh(long delay){
  if(destroyed||!browsingCategories||categoryAdapter==null)return;
  categoryCountsDirty=true;if(categoryCountJob!=null)return;
  final CategoryAdapter target=categoryAdapter;
  final List<Playlist.Channel> library=channels,filtered=rejected;final long revision=libraryRevision;
  final Map<String,List<Playlist.Channel>> custom=customChannels;
  final Map<String,Integer> result=new HashMap<>();
  final List<String> customKeys=new ArrayList<>();
  final Set<String> enabledKeys=new HashSet<>();
  for(String key:categoryKeys())if(categoryEnabled(key)){enabledKeys.add(key);if(isCustomCategory(key))customKeys.add(key);}
  final long start=android.os.SystemClock.uptimeMillis();
  categoryCountsDirty=false;
  categoryCountJob=new Runnable(){int cursor=0,customIndex=0,customCursor=0,total=0,uhd=0;boolean valid(){return !destroyed&&browsingCategories&&categoryAdapter==target&&categoryCountJob==this;}
   @Override public void run(){
    if(!valid())return;
    if(channels!=library||rejected!=filtered||customChannels!=custom||revision!=libraryRevision){categoryCountJob=null;requestCategoryCountRefresh(100);return;}
    long deadline=android.os.SystemClock.uptimeMillis()+6;int rows=0;
    while(cursor<library.size()&&rows<96&&android.os.SystemClock.uptimeMillis()<deadline){
     Playlist.Channel c=projectedChannel(library.get(cursor++));rows++;if(c==null)continue;
     if(enabledKeys.contains(c.category)&&!streamUnavailable(c)){result.put(c.category,result.getOrDefault(c.category,0)+1);if(!Playlist.ADULTS.equals(c.category))total++;}
     if(enabledKeys.contains(Playlist.UHD)&&uhdChannel(c))uhd++;
    }
    while(cursor>=library.size()&&customIndex<customKeys.size()&&rows<96&&android.os.SystemClock.uptimeMillis()<deadline){
     String key=customKeys.get(customIndex);List<Playlist.Channel> list=custom.get(key);
     if(list==null||customCursor>=list.size()){customIndex++;customCursor=0;continue;}
     Playlist.Channel c=list.get(customCursor++);rows++;if(c!=null&&!streamUnavailable(c))result.put(key,result.getOrDefault(key,0)+1);
    }
    if(cursor<library.size()||customIndex<customKeys.size()){handler.postDelayed(this,16);return;}
    result.put("Filtered",filtered.size());result.put(Playlist.UHD,uhd);
    for(String key:enabledKeys)result.putIfAbsent(key,0);
    cachedCategoryCounts.clear();cachedCategoryCounts.putAll(result);cachedVisibleCount=total;
    categoryCountJob=null;target.applyCounts();updateCategoryStatus();
    android.util.Log.i("ToadTVPerf","Category counts finished in "+(android.os.SystemClock.uptimeMillis()-start)+" ms");
    if(categoryCountsDirty)requestCategoryCountRefresh(500);
   }
  };handler.postDelayed(categoryCountJob,delay);
 }
 class CategoryAdapter extends BaseAdapter {
  final Map<String,Integer> counts=new HashMap<>();final ArrayList<String> visible=new ArrayList<>();
  CategoryAdapter(){counts.putAll(cachedCategoryCounts);for(String key:categoryKeys())if(categoryEnabled(key))visible.add(key);}
  void applyCounts(){counts.clear();counts.putAll(cachedCategoryCounts);ArrayList<String> keys=new ArrayList<>();for(String key:categoryKeys())if(categoryEnabled(key))keys.add(key);if(!keys.equals(visible)){visible.clear();visible.addAll(keys);notifyDataSetChanged();}else if(categoryGrid!=null&&categoryGrid.getAdapter()==this){int first=categoryGrid.getFirstVisiblePosition();for(int i=0;i<categoryGrid.getChildCount();i++){int pos=first+i;if(pos<0||pos>=visible.size())continue;View v=categoryGrid.getChildAt(i);Object tag=v==null?null:v.getTag();if(tag instanceof Object[]&&((Object[])tag).length==3){TextView count=(TextView)((Object[])tag)[2];String label=countLabel(visible.get(pos));if(!label.contentEquals(count.getText()))count.setText(label);}}}}
  String countLabel(String key){if(NflGameCenter.CATEGORY.equals(key))return "Live & upcoming games";if(Playlist.ADULTS.equals(key)&&!adultsUnlocked)return "PIN protected";if(loading&&channels.isEmpty())return "Loading…";if(!counts.containsKey(key))return "Counting…";int n=counts.get(key);return n+(n==1?" channel":" channels");}
  void updateCounts(){requestCategoryCountRefresh(100);}
  @Override public int getCount(){return visible.size();}
  @Override public Object getItem(int position){return visible.get(position);}
  @Override public long getItemId(int position){return visible.get(position).hashCode();}
  @Override public boolean hasStableIds(){return true;}
  @Override public View getView(int position,View convertView,ViewGroup parent){
   LinearLayout tile;ImageView glyph;TextView name,count;
   if(convertView==null){tile=row();tile.setPadding(dp(10),dp(8),dp(10),dp(8));tile.setMinimumHeight(dp(88));tile.setLayoutParams(new AbsListView.LayoutParams(-1,-2));
    glyph=new ImageView(MainActivity.this);glyph.setScaleType(ImageView.ScaleType.FIT_CENTER);glyph.setPadding(dp(5),dp(5),dp(5),dp(5));glyph.setBackground(tileBackground(0xff0b1c27,0xff314657));tile.addView(glyph,new LinearLayout.LayoutParams(dp(52),dp(52)));
    LinearLayout labels=new LinearLayout(MainActivity.this);labels.setOrientation(1);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.leftMargin=dp(9);tile.addView(labels,lp);
    name=heading("",15);name.setPadding(0,0,0,dp(3));name.setMaxLines(3);labels.addView(name);count=secondary("",12);count.setPadding(0,0,0,0);labels.addView(count);tile.setTag(new Object[]{glyph,name,count});
   }else{tile=(LinearLayout)convertView;Object[] views=(Object[])tile.getTag();glyph=(ImageView)views[0];name=(TextView)views[1];count=(TextView)views[2];}
   String key=visible.get(position);int art=isCustomCategory(key)?19:LogoArt.index(NflGameCenter.CATEGORY.equals(key)?"NFL":key);if(art==17)art=15;glyph.setImageDrawable(new LogoArt(art,LogoArt.tone(art)));int n=counts.getOrDefault(key,0);
   tile.setBackground(interactive(Playlist.ADULTS.equals(key)?0xff332333:CARD,false));name.setText(categoryTitle(key));count.setText(countLabel(key));return tile;
  }
 }
 android.graphics.drawable.GradientDrawable tileBackground(int color,int stroke){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(color);d.setCornerRadius(dp(11));d.setStroke(dp(2),stroke);return d;}
 void openChannels(String name,boolean favoritesOnly,boolean searchAll){
  if(NflGameCenter.CATEGORY.equals(name)&&!favoritesOnly&&!searchAll){new NflGameCenter(this).show();return;}
  if(!Playlist.ADULTS.equals(name))adultsUnlocked=false;if(Playlist.ADULTS.equals(name)&&!adultsUnlocked){adultPin(()->openChannels(name,favoritesOnly,searchAll));return;}if(name!=null)category=name;browsingCategories=false;onlyFav=favoritesOnly;globalSearch=searchAll;query="";selected=0;selectedChannelKey=null;channelScreen();
 }
 void channelScreen(){
  cancelCategoryCountJob();handler.removeCallbacks(manualListRefresh);pauseCategoryBackground();perfPhase("category-open");cancelCategoryBack();handler.removeCallbacks(refreshAfterScroll);handler.removeCallbacks(resumeScanAfterScroll);listScrolling=false;scrollingScanPause=false;playing=false;browsingCategories=false;categoryGrid=null;categoryAdapter=null;list=null;root=column();setContentView(root);nav(onlyFav?"Favorites":globalSearch?"Search":"Home");
  root.setClipChildren(true);root.setClipToPadding(true);root.addView(heading(onlyFav?"Favorites":globalSearch?"Search all channels":categoryTitle(category),24));status=secondary(latestStatus,13);status.setSingleLine(true);status.setEllipsize(android.text.TextUtils.TruncateAt.END);root.addView(status);
  search=new EditText(this);setupSearch(search);search.setId(View.generateViewId());search.setFocusable(true);search.setFocusableInTouchMode(true);search.setHint(globalSearch?"Search all channels":"Search "+(onlyFav?"favorites":categoryTitle(category)));search.setText(query);
  search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void onTextChanged(CharSequence s,int st,int b,int c){query=s.toString();selected=0;selectedChannelKey=null;filter();}public void afterTextChanged(Editable e){}});root.addView(search);
  emptyMessage=secondary("",16);emptyMessage.setGravity(Gravity.CENTER);emptyMessage.setPadding(dp(16),dp(24),dp(16),dp(24));root.addView(emptyMessage);
  list=new ListView(this);list.setId(View.generateViewId());list.setFocusable(true);list.setFocusableInTouchMode(true);list.setItemsCanFocus(false);list.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);list.setNextFocusUpId(search.getId());search.setNextFocusDownId(list.getId());list.setOnKeyListener((v,key,event)->{if(key==KeyEvent.KEYCODE_DPAD_UP&&event.getAction()==KeyEvent.ACTION_DOWN&&list.getSelectedItemPosition()<=0){search.requestFocus();return true;}return false;});list.setDivider(null);list.setDividerHeight(0);list.setPadding(0,0,0,0);list.setClipChildren(true);list.setClipToPadding(true);list.setDrawSelectorOnTop(true);list.setSelector(channelSelectionDrawable());list.setOnFocusChangeListener((v,focused)->{if(focused&&v==list&&list.getCount()>0&&list.getSelectedItemPosition()<0)list.setSelection(Math.min(Math.max(0,selected),list.getCount()-1));});FrameLayout channelViewport=new FrameLayout(this);channelViewport.setClipChildren(true);channelViewport.setClipToPadding(true);channelViewport.addView(list,new FrameLayout.LayoutParams(-1,-1));LinearLayout.LayoutParams viewportParams=new LinearLayout.LayoutParams(-1,0,1);viewportParams.topMargin=dp(8);viewportParams.bottomMargin=dp(6);root.addView(channelViewport,viewportParams);
  list.setOnScrollListener(new AbsListView.OnScrollListener(){public void onScrollStateChanged(AbsListView v,int state){if(v!=list)return;listScrolling=state!=AbsListView.OnScrollListener.SCROLL_STATE_IDLE;if(!listScrolling)noteListInput();else{scrollingScanPause=true;handler.removeCallbacks(resumeScanAfterScroll);}}public void onScroll(AbsListView v,int first,int count,int total){}});list.setOnItemClickListener((p,v,pos,id)->{if(p!=list||!(p.getAdapter() instanceof ChannelAdapter))return;ChannelAdapter adapter=(ChannelAdapter)p.getAdapter();if(pos<0||pos>=adapter.getCount())return;Playlist.Channel picked=adapter.getItem(pos);selected=pos;selectedChannelKey=picked.key();start(picked);});
  list.setOnItemLongClickListener((p,v,pos,id)->{if(p!=list||!(p.getAdapter() instanceof ChannelAdapter))return false;ChannelAdapter adapter=(ChannelAdapter)p.getAdapter();if(pos<0||pos>=adapter.getCount())return false;channelActions(adapter.getItem(pos),pos);return true;});
  root.addView(secondary("Select to play  •  Hold Select for options  •  Back: home  •  Hold Back: search",12));filter();
  if(selectedChannelKey!=null){for(int i=0;i<shown.size();i++)if(selectedChannelKey.equals(shown.get(i).key())){selected=i;break;}}
  if(!shown.isEmpty())list.setSelection(Math.min(selected,shown.size()-1));
  if((globalSearch&&query.trim().isEmpty())||"Filtered".equals(category)||shown.isEmpty())search.requestFocus();else list.requestFocus();perfPhase("category-ready rows="+shown.size());
 }
 android.graphics.drawable.Drawable statusDetailsBackground(){
  android.graphics.drawable.StateListDrawable drawable=new android.graphics.drawable.StateListDrawable();
  android.graphics.drawable.GradientDrawable pressed=tileBackground(0xff376b42,0xffffffff);pressed.setStroke(dp(3),0xffffffff);
  android.graphics.drawable.GradientDrawable focused=tileBackground(0xff254b3b,ACCENT);focused.setStroke(dp(3),ACCENT);
  drawable.addState(new int[]{android.R.attr.state_pressed},pressed);
  drawable.addState(new int[]{android.R.attr.state_focused},focused);
  drawable.addState(new int[]{},tileBackground(0xff192a3a,BORDER));return drawable;
 }
 void updateStatus(String s){
  latestStatus=s;if(playing||status==null)return;
  String progress=playlistProgress();boolean actionable=browsingCategories&&(!failures.isEmpty()||!progress.isEmpty());
  String next=s+(progress.isEmpty()||progress.equals(s)?"":" • "+progress)+(actionable?" • Select for details":"");
  if(!next.contentEquals(status.getText()))status.setText(next);
  // Only update the interaction styling when selectability changes. Repeated
  // progress callbacks must not replace the focused drawable or steal DPAD focus.
  if(actionable!=status.isClickable()){
   if(actionable){
    status.setBackground(statusDetailsBackground());status.setTextColor(FG);
    status.setOnClickListener(v->playlistLoadStatus());status.setClickable(true);status.setFocusable(true);
   }else{
    boolean hadFocus=status.hasFocus();status.setOnClickListener(null);status.setClickable(false);status.setFocusable(false);status.setBackground(null);status.setTextColor(MUTED);
    if(hadFocus&&browsingCategories&&categoryGrid!=null)categoryGrid.requestFocus();
   }
   if(browsingCategories)status.setPadding(dp(10),dp(6),dp(10),dp(6));
  }
 }
 boolean categoryEnabled(String name){if(isCustomCategory(name)&&!customCategoryActive(name))return false;return prefs.getBoolean("category.visible."+name,!"Foreign".equals(name)&&!Playlist.ADULTS.equals(name));}
 boolean streamUnavailable(Playlist.Channel c){return GeoAvailability.unavailable(GeoAvailability.aggregate(c.urls,geoStates));}
 boolean hidden(Playlist.Channel c){return !categoryEnabled(c.category)||(Playlist.ADULTS.equals(c.category)&&!adultsUnlocked)||streamUnavailable(c);}
 final Map<Playlist.Channel,String> displayNames=new IdentityHashMap<>(),cleanDisplayNames=new IdentityHashMap<>();
 String displayName(Playlist.Channel c){boolean reachable=c.geoTagged&&GeoAvailability.aggregate(c.urls,geoStates)==GeoAvailability.State.AVAILABLE;Map<Playlist.Channel,String> cache=reachable?cleanDisplayNames:displayNames;String name=cache.get(c);if(name==null){String label=c.name;if(Playlist.isDirectHls(c)&&!c.urls.isEmpty()&&c.customName.isEmpty()){String savedTitle=prefs.getString(customNameKey(c.urls.get(0)),"").trim();if(!savedTitle.isEmpty())label=savedTitle;}name=Playlist.localName(c,reachable?GeoAvailability.clean(label):label);if(cache.size()>=4096)cache.clear();cache.put(c,name);}return name;}
 int visibleChannelCount(){int count=0;for(Playlist.Channel raw:channels){Playlist.Channel c=projectedChannel(raw);if(c!=null&&!hidden(c))count++;}return count;}
 // Preserve the row anchor, not just an index: moves and health updates can remove rows.
 final class ChannelPosition {
  final ListView view;final String section,searchText;final boolean fav,global,focused;final int first,index;final String firstKey,key,nextKey,previousKey;
  ChannelPosition(int position,boolean focus){view=list;section=category;searchText=query;fav=onlyFav;global=globalSearch;focused=focus;first=Math.max(0,list.getFirstVisiblePosition());index=position;firstKey=keyAt(first);key=keyAt(position);nextKey=keyAt(position+1);previousKey=position>0?keyAt(position-1):null;}
  String keyAt(int i){return i>=0&&i<shown.size()?shown.get(i).key():null;}
  boolean valid(){return !destroyed&&!playing&&!browsingCategories&&list==view&&section.equals(category)&&searchText.equals(query)&&fav==onlyFav&&global==globalSearch;}
 }
 int channelIndex(String key){if(key==null)return -1;for(int i=0;i<shown.size();i++)if(key.equals(shown.get(i).key())||shown.get(i).mergedKeys.contains(key))return i;return -1;}
 void restoreChannelPosition(ChannelPosition p){
  if(p==null||!p.valid()||shown.isEmpty())return;
  if(p.focused){int i=channelIndex(p.key);if(i<0)i=channelIndex(p.nextKey);if(i<0)i=channelIndex(p.previousKey);if(i<0)i=Math.min(Math.max(0,p.index),shown.size()-1);list.requestFocus();list.setSelection(i);}
  else{int i=channelIndex(p.firstKey);if(i<0)i=Math.min(Math.max(0,p.first),shown.size()-1);list.setSelection(i);}
 }
 void refreshPreservingPosition(ChannelPosition p){List<Playlist.Channel> before=shown;filter();if(!before.equals(shown))restoreChannelPosition(p);}
 long lastListInput=0;boolean listScrolling=false;volatile boolean scrollingScanPause=false;final Runnable resumeScanAfterScroll=()->{scrollingScanPause=false;if(!destroyed&&!playing&&!browsingCategories){refreshVisibleChannelRows();if(!disableChannelImages)scheduleLogoRefresh();}};
 void noteListInput(){lastListInput=android.os.SystemClock.elapsedRealtime();scrollingScanPause=true;handler.removeCallbacks(resumeScanAfterScroll);handler.postDelayed(resumeScanAfterScroll,900);}
 final Runnable refreshAfterScroll=()->refreshGeoUi();
 final Runnable manualListRefresh=()->applyManualListRefresh();
 void requestManualListRefresh(){handler.removeCallbacks(manualListRefresh);handler.postDelayed(manualListRefresh,250);}
 void applyManualListRefresh(){if(destroyed||playing||browsingCategories||list==null)return;if(listMoving()){handler.postDelayed(manualListRefresh,500);return;}ChannelPosition pos=new ChannelPosition(list.getSelectedItemPosition(),list.hasFocus()&&list.getSelectedItemPosition()>=0);refreshPreservingPosition(pos);}

 void refreshGeoUi(){
  if(destroyed||playing)return;
  if(browsingCategories){filter();return;}
  if(list==null)return;
  if(listMoving()){handler.removeCallbacks(refreshAfterScroll);handler.postDelayed(refreshAfterScroll,750);return;}
  // Never replace a populated list from a background result. New membership is applied
  // when the user reopens the category, searches, or explicitly changes its settings.
  if(shown.isEmpty()&&!globalSearch){filter();return;}
  refreshVisibleChannelRows();
  if(!loading)updateStatus(shown.size()+" channels shown"+(geoPending>0?"  •  Checking stream availability ("+geoPending+")":"")+(failures.isEmpty()?"":"  •  "+failures.size()+" source(s) unavailable"));
 }
 void scheduleGeoRefresh(){if(geoUiScheduled||destroyed)return;geoUiScheduled=true;handler.postDelayed(()->{geoUiScheduled=false;if(!destroyed){rowDetails.clear();refreshGeoUi();}},8000);}
 final Map<String,String> healthKeys=new HashMap<>();
 String healthKey(String url){String key=healthKeys.get(url);if(key==null){key=UUID.nameUUIDFromBytes(url.getBytes(StandardCharsets.UTF_8)).toString();if(healthKeys.size()>=50000)healthKeys.clear();healthKeys.put(url,key);}return key;}
 long healthTtl(GeoAvailability.State state){return state==GeoAvailability.State.AVAILABLE?21600000L:3600000L;}
 void saveHealthCache(){
  handler.removeCallbacks(saveHealthTask);healthSaveScheduled=false;if(prefs==null)return;
  if(!dirtyHealth.isEmpty()){SharedPreferences.Editor edit=getSharedPreferences("stream-health-v3",0).edit();long now=System.currentTimeMillis();for(String url:dirtyHealth){GeoAvailability.State state=geoStates.get(url);Long time=healthTimes.get(url);String key=healthKey(url);if(time!=null&&state!=null&&state!=GeoAvailability.State.UNKNOWN&&now-time<healthTtl(state))edit.putString(key,state.name()+":"+time);else edit.remove(key);}edit.apply();dirtyHealth.clear();}
  if(!dirtyFormats.isEmpty()||!dirtyChecked.isEmpty()){SharedPreferences.Editor edit=getSharedPreferences("stream-quality-v1",0).edit();for(Map.Entry<String,String> e:dirtyFormats.entrySet())edit.putString(e.getKey(),e.getValue());for(Map.Entry<String,Long> e:dirtyChecked.entrySet())edit.putLong(e.getKey(),e.getValue());edit.apply();dirtyFormats.clear();dirtyChecked.clear();}
 }
 Runnable saveHealthTaskRunner(){return saveHealthTask;}
 void queueHealthSave(){if(healthSaveScheduled||destroyed)return;healthSaveScheduled=true;handler.postDelayed(saveHealthTask,15000);}
 void updateHealth(String url,GeoAvailability.State state){if(state==GeoAvailability.State.UNKNOWN||state==GeoAvailability.State.UNREACHABLE)return;long now=System.currentTimeMillis();if(state==GeoAvailability.State.AVAILABLE)recentHealthyAt=now;geoStates.put(url,state);healthTimes.put(url,now);dirtyHealth.add(url);queueHealthSave();}
 // Keep both foreground windows awake while stream probes are outstanding.
 void updateScanKeepAwake(){
  boolean keep=!destroyed&&!healthPaused&&!categoryBackgroundPaused&&geoPending>0;
  setScanWindowAwake(getWindow(),keep);
  if(settingsDialog!=null)setScanWindowAwake(settingsDialog.getWindow(),keep);
 }
 void setScanWindowAwake(Window window,boolean keep){
  if(window==null)return;
  if(keep)window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
  else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
 }
 final Map<String,GeoAvailability.Quality> manifestFormats=new HashMap<>(),playedFormats=new HashMap<>();Map<String,Integer> advertisedFormats=new HashMap<>();
 final long QUALITY_TTL=7L*86400000L;
 void loadFormats(){Map<String,?> saved=getSharedPreferences("stream-quality-v1",0).getAll();long now=System.currentTimeMillis();for(Map.Entry<String,?> e:saved.entrySet())try{if(!e.getKey().startsWith("m.")&&!e.getKey().startsWith("p."))continue;String[] v=String.valueOf(e.getValue()).split(":",5);long time=Long.parseLong(v[0]);if(v.length<4||now<time||now-time>=QUALITY_TTL)continue;GeoAvailability.Quality q=new GeoAvailability.Quality();q.height=Integer.parseInt(v[1]);q.fps=Float.parseFloat(v[2]);q.hdr=v[3];(e.getKey().startsWith("p.")?playedFormats:manifestFormats).put(e.getKey().substring(2),q);}catch(Exception ignored){}}
 void rememberFormat(String url,GeoAvailability.Quality q,boolean played){if(q.height<=0)return;String key=healthKey(url);Map<String,GeoAvailability.Quality> map=played?playedFormats:manifestFormats;GeoAvailability.Quality old=map.get(key);if(played&&old!=null&&old.height>q.height)return;if(old!=null&&old.height==q.height&&old.fps==q.fps&&old.hdr.equals(q.hdr)&&played)return;map.put(key,q);dirtyFormats.put((played?"p.":"m.")+key,System.currentTimeMillis()+":"+q.height+":"+q.fps+":"+q.hdr+":v1");queueHealthSave();}
 int verifiedHeight(String url){String k=healthKey(url);GeoAvailability.Quality a=manifestFormats.get(k),b=playedFormats.get(k);return Math.max(a==null?0:a.height,b==null?0:b.height);}
 int sourceHeight(String url){int verified=verifiedHeight(url);return verified>0?verified:advertisedFormats.getOrDefault(url,0);}
 boolean uhdCandidate(Playlist.Channel c){if(!Playlist.knownUhdChannel(c))return false;for(String u:c.urls)if(!GeoAvailability.unavailable(geoStates.get(u))&&sourceHeight(u)==0)return true;return false;}
 boolean uhdChannel(Playlist.Channel c){if(Playlist.ADULTS.equals(c.category)||streamUnavailable(c))return false;for(String u:c.urls)if(!GeoAvailability.unavailable(geoStates.get(u))&&sourceHeight(u)>=2160)return true;return uhdCandidate(c);}
 String formatText(GeoAvailability.Quality q){return q.height+"p"+(q.fps>0?" • "+String.format(Locale.US,"%.1f",q.fps).replaceFirst("\\.0$","")+" fps":"")+(q.hdr.isEmpty()?"":" • "+q.hdr);}
 String qualityLabel(Playlist.Channel c){GeoAvailability.Quality best=null;String evidence="";for(String u:c.urls){if(GeoAvailability.unavailable(geoStates.get(u)))continue;String k=healthKey(u);GeoAvailability.Quality a=playedFormats.get(k),b=manifestFormats.get(k);if(a!=null&&(best==null||a.height>=best.height)){best=a;evidence=" observed";}if(b!=null&&(best==null||b.height>best.height)){best=b;evidence=" available (manifest)";}if(a==null&&b==null){int hint=c.resolutionHints.getOrDefault(u,0);if(hint>0&&(best==null||hint>best.height)){best=new GeoAvailability.Quality();best.height=hint;evidence=" advertised (unverified)";}}}String candidate=uhdCandidate(c)&&(best==null||best.height<2160)?" • UHD candidate (unverified)":"";return best==null?candidate:" • "+formatText(best)+evidence+candidate;}
 int sourceScore(String url,int cap){GeoAvailability.State state=geoStates.get(url);return Playlist.playbackPriority(sourceHeight(url),cap,reliability.getOrDefault(url,0),stability("uhd"),stability("health"),state==GeoAvailability.State.AVAILABLE,GeoAvailability.unavailable(state),cooldowns.getOrDefault(url,0L)>System.currentTimeMillis());}
 int nextRecoveryCap(){int h=engine==null?0:engine.getVideoSize().height;int currentCap=recoveryHeight>0?recoveryHeight:qualityHeight;if(currentCap>0)h=h==0?currentCap:Math.min(h,currentCap);if(h>=2160||(h==0&&current!=null&&attempt>=0&&attempt<current.urls.size()&&sourceHeight(current.urls.get(attempt))>=2160))return 1080;if(h>720)return 720;if(h>480||h==0)return 480;return 0;}
 void recordVideoFormat(ExoPlayer target,String url){VideoSize size=target.getVideoSize();if(size.height<=0||size.width<=0||!target.isPlaying())return;androidx.media3.common.Format f=target.getVideoFormat();GeoAvailability.Quality q=new GeoAvailability.Quality();q.height=size.height;q.fps=f!=null&&f.frameRate>0?f.frameRate:0;if(f!=null&&f.colorInfo!=null){int transfer=f.colorInfo.colorTransfer;if(transfer==C.COLOR_TRANSFER_ST2084)q.hdr="HDR (PQ)";else if(transfer==C.COLOR_TRANSFER_HLG)q.hdr="HDR (HLG)";else if(transfer==C.COLOR_TRANSFER_SDR)q.hdr="SDR";}rememberFormat(url,q,true);}
 ScanPreparation scanPlan;
 final class ScanPreparation implements Runnable {
  final int generation,scope;final long revision;final boolean force;final Set<String> enabledCategories=new HashSet<>();
  final List<Playlist.Channel> library=channels;final List<List<Playlist.Channel>> custom=new ArrayList<>();
  final LinkedHashSet<String> high=new LinkedHashSet<>(),normal=new LinkedHashSet<>();final ArrayList<String> work=new ArrayList<>();
  final SharedPreferences store=getSharedPreferences("stream-health-v3",0),qualityStore=getSharedPreferences("stream-quality-v1",0);
  final long now=System.currentTimeMillis();
  int cursor=0,customGroup=0,customRow=0;Iterator<String> highIterator,normalIterator;
  ScanPreparation(int generation,boolean force,int scope){this.generation=generation;this.force=force;this.scope=scope;revision=libraryRevision;for(String key:categoryKeys())if(categoryEnabled(key))enabledCategories.add(key);for(Map.Entry<String,List<Playlist.Channel>> e:customChannels.entrySet())if((scope&Playlist.SCOPE_CUSTOM)!=0&&enabledCategories.contains(e.getKey()))custom.add(e.getValue());}
  void collect(Playlist.Channel c,boolean scoped){
   if(c==null||Playlist.ADULTS.equals(c.category))return;boolean uhd=Playlist.knownUhdChannel(c);if(!scoped&&!uhd&&!enabledCategories.contains(c.category))return;
   for(String url:c.urls)if((Playlist.streamScope(c,url)&scope)!=0){if(uhd||c.geoTagged)high.add(url);else normal.add(url);}
  }
  void prepareUrl(String url){
   String key=healthKey(url);String saved=store.getString(key,"");boolean fresh=false;
   if(!saved.isEmpty())try{int split=saved.indexOf(':');if(split>0){GeoAvailability.State state=GeoAvailability.State.valueOf(saved.substring(0,split));long t=Long.parseLong(saved.substring(split+1));fresh=state!=GeoAvailability.State.UNKNOWN&&now>=t&&now-t<healthTtl(state);if(fresh&&!playbackGeoStates.contains(url)){geoStates.put(url,state);healthTimes.put(url,t);}}}catch(RuntimeException ignored){}
   if(!fresh&&!playbackGeoStates.contains(url)){geoStates.remove(url);healthTimes.remove(url);}
   long checked=qualityStore.getLong("checked."+key,0L);
   if(force||!fresh||(geoStates.get(url)==GeoAvailability.State.AVAILABLE&&verifiedHeight(url)==0&&(checked<=0||now-checked>=QUALITY_TTL)))work.add(url);
  }
  @Override public void run(){
   if(destroyed||scanPlan!=this||generation!=geoGeneration)return;
   if(revision!=libraryRevision){scanPlan=null;auditRunning=false;if(force)queuedAuditScope|=scope;else deferScan(scope);updateScanStatus();scheduleBackgroundJobs();return;}
   if(categoryBackgroundPaused||playlistRefreshBusy||healthPaused)return;
   long deadline=android.os.SystemClock.uptimeMillis()+5;int count=0;
   while(cursor<library.size()&&count<128&&android.os.SystemClock.uptimeMillis()<deadline){collect(library.get(cursor++),false);count++;}
   while(cursor>=library.size()&&customGroup<custom.size()&&count<128&&android.os.SystemClock.uptimeMillis()<deadline){List<Playlist.Channel> list=custom.get(customGroup);if(customRow>=list.size()){customGroup++;customRow=0;continue;}collect(list.get(customRow++),true);count++;}
   if(cursor>=library.size()&&customGroup>=custom.size()){
    if(highIterator==null){highIterator=high.iterator();normalIterator=normal.iterator();}
    while(count<128&&android.os.SystemClock.uptimeMillis()<deadline&&highIterator.hasNext()){prepareUrl(highIterator.next());count++;}
    while(count<128&&android.os.SystemClock.uptimeMillis()<deadline&&!highIterator.hasNext()&&normalIterator.hasNext()){String url=normalIterator.next();if(!high.contains(url))prepareUrl(url);count++;}
    if(!highIterator.hasNext()&&!normalIterator.hasNext()){scanPlan=null;high.clear();normal.clear();launchScan(generation,work);refreshGeoUi();return;}
   }
   handler.postDelayed(this,16);
  }
 }
 void scanGeoChannels(boolean force){scanGeoChannels(force,Playlist.SCOPE_ALL);}
 int activeScanScope=Playlist.SCOPE_ALL,queuedAuditScope=0,deferredScanScope=0;boolean activeScanForce=false;
 void deferScan(int scope){deferredScanScope|=scope;scanDeferred=true;}
 void scanGeoChannels(boolean force,int scope){
  if(destroyed)return;if(playlistRefreshBusy||healthPaused||categoryBackgroundPaused){if(force)queuedAuditScope|=scope;else deferScan(scope);updateScanStatus();return;}
  if(!force&&(scanPlan!=null||geoPending>0)){deferScan(scope);return;}
  if(force&&activeScanForce&&(scanPlan!=null||geoPending>0)){queuedAuditScope|=scope&~activeScanScope;updateScanStatus();return;}
  if(!force){deferredScanScope&=~scope;scanDeferred=deferredScanScope!=0;}else{deferredScanScope&=~scope;scanDeferred=deferredScanScope!=0;}
  activeScanScope=scope;activeScanForce=force;perfPhase("scan-prepare");saveHealthCache();final int generation=++geoGeneration;handler.removeCallbacks(drainScanResults);if(scanPlan!=null)handler.removeCallbacks(scanPlan);scanResults.clear();geoPool.getQueue().clear();playbackGeoStates.clear();geoPending=0;auditDone=0;auditTotal=0;auditRunning=true;
  scanPlan=new ScanPreparation(generation,force,scope);updateScanStatus();handler.postDelayed(scanPlan,50);
 }
 void launchScan(int generation,ArrayList<String> work){
  if(destroyed||generation!=geoGeneration)return;
  geoPending=work.size();auditTotal=work.size();auditDone=0;auditRunning=!work.isEmpty();updateScanKeepAwake();perfPhase("scan-start");
  final java.util.concurrent.atomic.AtomicInteger index=new java.util.concurrent.atomic.AtomicInteger();
  for(int worker=0;worker<Math.min(SCAN_WORKERS,work.size());worker++){final int workerId=worker;geoPool.execute(()->{
   while(!Thread.currentThread().isInterrupted()&&generation==geoGeneration){
    if(healthPaused||playlistRefreshBusy||categoryBackgroundPaused||scrollingScanPause||(healthPlaybackActive&&workerId>=(stability("scan")?0:2))){try{Thread.sleep(500);}catch(InterruptedException e){Thread.currentThread().interrupt();return;}continue;}
    int i=index.getAndIncrement();if(i>=work.size())return;String url=work.get(i);GeoAvailability.Quality measured=new GeoAvailability.Quality();GeoAvailability.State result;
    try{result=GeoAvailability.probe(url,measured);}catch(RuntimeException e){android.util.Log.w("ToadTV","Stream probe failed: "+e.getClass().getSimpleName());result=GeoAvailability.State.UNKNOWN;}
    ScanResult value=new ScanResult(generation,url,result,measured);
    try{while(generation==geoGeneration&&!Thread.currentThread().isInterrupted()&&!scanResults.offer(value,250,TimeUnit.MILLISECONDS)){} }catch(InterruptedException e){Thread.currentThread().interrupt();return;}
   }});}
  if(geoPending>0&&!categoryBackgroundPaused)handler.post(drainScanResults);else{updateScanStatus();if(geoPending==0){activeScanForce=false;scheduleBackgroundJobs();}}
 }
 static final class ScanResult {final int generation;final String url;final GeoAvailability.State state;final GeoAvailability.Quality quality;ScanResult(int generation,String url,GeoAvailability.State state,GeoAvailability.Quality quality){this.generation=generation;this.url=url;this.state=state;this.quality=quality;}}
 final ArrayBlockingQueue<ScanResult> scanResults=new ArrayBlockingQueue<>(128);
 final Runnable drainScanResults=()->drainScanBatch();
 void drainScanBatch(){
  if(destroyed)return;if(categoryBackgroundPaused)return;if(playlistRefreshBusy){handler.postDelayed(drainScanResults,1000);return;}if(!playing&&!browsingCategories&&listMoving()){handler.postDelayed(drainScanResults,750);return;}
  int processed=0;Boolean validated=null;for(int n=0;n<16;n++){ScanResult value=scanResults.poll();if(value==null)break;if(value.generation!=geoGeneration)continue;String url=value.url;GeoAvailability.State result=value.state;
   try{if(result==GeoAvailability.State.AVAILABLE){if(value.quality.height>0)rememberFormat(url,value.quality,false);dirtyChecked.put("checked."+healthKey(url),System.currentTimeMillis());queueHealthSave();}
    if(!playbackGeoStates.contains(url)){if(result==GeoAvailability.State.UNREACHABLE){if(validated==null)validated=networkValidated();result=validated?GeoAvailability.State.OFFLINE:GeoAvailability.State.UNKNOWN;}if(result!=GeoAvailability.State.UNKNOWN)updateHealth(url,result);else{GeoAvailability.State previous=geoStates.get(url);Long t=healthTimes.get(url);if(previous!=null&&t!=null&&System.currentTimeMillis()-t>=healthTtl(previous)){geoStates.remove(url);healthTimes.remove(url);dirtyHealth.add(url);queueHealthSave();}}}
   }catch(RuntimeException e){android.util.Log.e("ToadTV","Stream result update failed",e);}
   geoPending=Math.max(0,geoPending-1);auditDone++;processed++;
  }
  if(processed>0){updateScanStatus();scheduleGeoRefresh();}
  if(geoPending>0)handler.postDelayed(drainScanResults,250);else{auditRunning=false;activeScanForce=false;updateScanKeepAwake();updateScanStatus();queueHealthSave();if(scanDeferred||queuedAuditScope!=0)scheduleBackgroundJobs();}
 }
 final Map<Integer,TextView> scanSettingStatuses=new HashMap<>();
 String scopeLabel(int scope){return scope==Playlist.SCOPE_BUILTIN?"Built-in":scope==Playlist.SCOPE_CUSTOM?"Custom":"All";}
 String scanDescription(int scope){if((activeScanScope&scope)!=0&&(scanPlan!=null||geoPending>0))return scopeLabel(activeScanScope)+" • "+(scanPlan!=null?"Preparing stream check…":"Checking "+auditDone+" / "+auditTotal);if((queuedAuditScope&scope)!=0)return "Health check queued";return "Recheck enabled categories, including offline channels";}
 void updateScanStatus(){for(Map.Entry<Integer,TextView> entry:scanSettingStatuses.entrySet())entry.getValue().setText(scanDescription(entry.getKey()));}

 void recordPlaybackGeo(String url,GeoAvailability.State state){if(state==GeoAvailability.State.UNKNOWN)return;updateHealth(url,state);playbackGeoStates.add(url);if(playing&&current!=null&&playerTitle!=null)playerTitle.setText(displayName(current));scheduleGeoRefresh();}
 boolean networkConnected(){try{android.net.ConnectivityManager cm=(android.net.ConnectivityManager)getSystemService(CONNECTIVITY_SERVICE);android.net.NetworkInfo info=cm.getActiveNetworkInfo();return info!=null&&info.isConnected();}catch(Exception e){return false;}}
 @android.annotation.TargetApi(23) static final class NetworkApi23 {static boolean validated(android.net.ConnectivityManager cm){android.net.Network network=cm.getActiveNetwork();android.net.NetworkCapabilities caps=network==null?null:cm.getNetworkCapabilities(network);return caps!=null&&caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED);}}
 boolean networkValidated(){if(Build.VERSION.SDK_INT>=23)try{android.net.ConnectivityManager cm=(android.net.ConnectivityManager)getSystemService(CONNECTIVITY_SERVICE);if(cm!=null&&NetworkApi23.validated(cm))return true;}catch(RuntimeException ignored){}return networkConnected()&&System.currentTimeMillis()-recentHealthyAt<30000L;}
 void playbackFailed(String url){if(networkValidated())recordPlaybackGeo(url,GeoAvailability.State.OFFLINE);}
 Map<String,List<Playlist.Channel>> categoryIndex=new HashMap<>();Map<Playlist.Channel,Playlist.Channel> localProjection=new IdentityHashMap<>();
 Playlist.Channel projectedChannel(Playlist.Channel c){return localProjection.containsKey(c)?localProjection.get(c):c;}
 boolean favoriteChannel(Playlist.Channel c){if(favorites.contains(c.key()))return true;for(String key:c.mergedKeys)if(favorites.contains(key))return true;return false;}
 List<String> editKeys(Playlist.Channel c){if(c.mergedKeys.isEmpty())return Collections.singletonList(c.key());LinkedHashSet<String> keys=new LinkedHashSet<>();keys.add(c.key());keys.addAll(c.mergedKeys);return new ArrayList<>(keys);}
 Map<Playlist.Channel,Playlist.Channel> buildLocalProjection(Map<String,List<Playlist.Channel>> indexes){Map<Playlist.Channel,Playlist.Channel> out=new IdentityHashMap<>();for(Map.Entry<String,List<Playlist.Channel>> e:indexes.entrySet())if(Playlist.localCategory(e.getKey()))out.putAll(Playlist.localEditProjection(e.getValue()));return out;}
 void filter(){if(playing)return;if(browsingCategories){if(categoryAdapter!=null){categoryAdapter.applyCounts();categoryAdapter.updateCounts();updateCategoryStatus();}return;}if(list==null)return;boolean filteredView="Filtered".equals(category)&&!onlyFav&&!globalSearch;boolean uhdView=Playlist.UHD.equals(category)&&!onlyFav&&!globalSearch;boolean customView=isCustomCategory(category)&&!onlyFav&&!globalSearch;long started=android.os.SystemClock.elapsedRealtime();ArrayList<Playlist.Channel> nextRows=new ArrayList<>();String q=query.trim().toLowerCase(Locale.ROOT);for(Playlist.Channel raw:(customView?(categoryEnabled(category)?customRows(category):Collections.<Playlist.Channel>emptyList()):filteredView?rejected:onlyFav||globalSearch||uhdView?channels:categoryIndex.getOrDefault(category,Collections.emptyList()))){Playlist.Channel c=customView||filteredView?raw:projectedChannel(raw);if(c==null||c.urls==null||c.urls.isEmpty()||Playlist.ADULTS.equals(c.category)&&filteredView)continue;if(!onlyFav&&!globalSearch&&!filteredView&&!uhdView&&!customView&&!category.equals(c.category))continue;if(customView){if(streamUnavailable(c))continue;}else if(uhdView){if(!uhdChannel(c))continue;}else if(!filteredView&&hidden(c))continue;if(Playlist.ADULTS.equals(c.category)&&(onlyFav||globalSearch))continue;if(globalSearch&&q.isEmpty())continue;if(onlyFav&&!favoriteChannel(c))continue;if(!q.isEmpty()&&!(displayName(c)+" "+c.name+" "+c.group+" "+c.category).toLowerCase(Locale.ROOT).contains(q))continue;nextRows.add(c);}if(uhdView||!customView&&!filteredView&&!globalSearch&&!onlyFav&&Playlist.localCategory(category))Playlist.sortChannels(nextRows,category);shown=Collections.unmodifiableList(nextRows);if(list.getAdapter() instanceof ChannelAdapter&&((ChannelAdapter)list.getAdapter()).items.equals(shown)){if(!listMoving())refreshVisibleChannelRows();}else{list.setAdapter(new ChannelAdapter(shown));}long elapsed=android.os.SystemClock.elapsedRealtime()-started;if(elapsed>32)android.util.Log.w("ToadTVPerf","Filter "+shown.size()+" rows in "+elapsed+" ms");if(emptyMessage!=null){emptyMessage.setVisibility(shown.isEmpty()?View.VISIBLE:View.GONE);emptyMessage.setText(loading?"Loading channels…":globalSearch&&q.isEmpty()?"Enter a channel name to search the library.":onlyFav&&q.isEmpty()?"No favorites yet. Hold Select on a channel for options.":customView&&q.isEmpty()?"No available streams in this playlist. Check Settings > Playlist load status.":uhdView&&q.isEmpty()?"No 4K streams detected yet. Stream checks and playback discover UHD sources.":q.isEmpty()&&!onlyFav&&!globalSearch?"No available channels in this category. Refresh playlists or check again after stream checks finish.":"No matching channels. Try a different search or refresh the playlists.");}if(!loading)updateStatus(shown.size()+" channels shown"+(geoPending>0?"  •  Checking stream availability ("+geoPending+")":"")+(failures.isEmpty()?"":"  •  "+failures.size()+" source(s) unavailable"));}
 final Map<Playlist.Channel,String> rowDetails=new IdentityHashMap<>();
 android.graphics.drawable.Drawable channelSelectionDrawable(){
  android.graphics.drawable.StateListDrawable selector=new android.graphics.drawable.StateListDrawable();
  selector.addState(new int[]{android.R.attr.state_pressed},tileBackground(0x4442af65,ACCENT));
  selector.addState(new int[]{android.R.attr.state_focused},tileBackground(0x332c9b50,ACCENT));
  selector.addState(new int[]{android.R.attr.state_selected},tileBackground(0x332c9b50,ACCENT));
  selector.addState(new int[]{},new android.graphics.drawable.ColorDrawable(0));
  return selector;
 }
 final class ChannelRow {
  final LinearLayout view;final ImageView image;final TextView star,name,detail;Playlist.Channel channel;
  ChannelRow(){
   view=row();view.setPadding(dp(10),dp(6),dp(10),dp(6));view.setLayoutParams(new AbsListView.LayoutParams(-1,dp(96)));view.setDuplicateParentStateEnabled(false);view.setFocusable(false);view.setFocusableInTouchMode(false);view.setClickable(false);view.setLongClickable(false);view.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);view.setBackground(tileBackground(CARD,BORDER));
   star=heading("",20);star.setGravity(Gravity.CENTER);view.addView(star,new LinearLayout.LayoutParams(dp(30),-1));
   image=new ImageView(MainActivity.this);image.setScaleType(ImageView.ScaleType.FIT_CENTER);image.setPadding(dp(4),dp(4),dp(4),dp(4));view.addView(image,new LinearLayout.LayoutParams(dp(76),dp(58)));image.setVisibility(disableChannelImages?View.GONE:View.VISIBLE);
   LinearLayout words=new LinearLayout(MainActivity.this);words.setOrientation(1);words.setGravity(Gravity.CENTER_VERTICAL);LinearLayout.LayoutParams weight=new LinearLayout.LayoutParams(0,-1,1);weight.leftMargin=dp(8);view.addView(words,weight);
   name=heading("",16);name.setPadding(0,0,0,0);name.setMaxLines(2);name.setEllipsize(android.text.TextUtils.TruncateAt.END);words.addView(name,new LinearLayout.LayoutParams(-1,-2));
   detail=secondary("",12);detail.setPadding(0,0,0,0);detail.setMaxLines(2);detail.setEllipsize(android.text.TextUtils.TruncateAt.END);words.addView(detail,new LinearLayout.LayoutParams(-1,-2));
   view.setTag(this);
  }
 }
 class ChannelAdapter extends BaseAdapter {
  final List<Playlist.Channel> items;
  ChannelAdapter(List<Playlist.Channel> rows){items=Collections.unmodifiableList(new ArrayList<>(rows));}
  @Override public int getCount(){return items.size();}
  @Override public Playlist.Channel getItem(int pos){return items.get(pos);}
  @Override public long getItemId(int pos){return pos;}
  @Override public View getView(int pos,View reuse,ViewGroup parent){
   long began=android.os.SystemClock.elapsedRealtime();
   ChannelRow row=reuse!=null&&reuse.getTag() instanceof ChannelRow?(ChannelRow)reuse.getTag():new ChannelRow();
   if(pos<0||pos>=items.size()){row.channel=null;row.name.setText("");row.detail.setText("");row.star.setText("");row.image.setImageDrawable(null);row.image.setVisibility(View.GONE);return row.view;}
   Playlist.Channel c=items.get(pos);row.channel=c;
   bindChannelText(c,row.star,row.name,row.detail);
   if(disableChannelImages){row.image.setImageDrawable(null);row.image.setVisibility(View.GONE);}else{row.image.setVisibility(View.VISIBLE);if("Filtered".equals(category)&&!onlyFav&&!globalSearch){row.image.setImageDrawable(new LogoArt(15,LogoArt.tone(15)));}else bindLogo(row.image,c);}
   long ms=android.os.SystemClock.elapsedRealtime()-began;if(ms>24&&began-lastSlowRowLog>2000){lastSlowRowLog=began;android.util.Log.w("ToadTVPerf","Row bind "+ms+" ms; images disabled="+disableChannelImages);}
   return row.view;
  }
 }
 long lastSlowRowLog=0;
 void setRowText(TextView view,String text){if(!text.contentEquals(view.getText()))view.setText(text);}
 void bindChannelText(Playlist.Channel c,TextView star,TextView name,TextView detail){
  boolean fav=favoriteChannel(c);setRowText(star,fav?"★":"☆");int color=fav?ACCENT:MUTED;if(star.getCurrentTextColor()!=color)star.setTextColor(color);setRowText(name,displayName(c));
  String value=rowDetails.get(c);if(value==null){String sources=c.urls.size()>1?"  •  "+c.urls.size()+" sources":"";
   if(listMoving()){int height=0;for(String url:c.urls)height=Math.max(height,c.resolutionHints.getOrDefault(url,0));value=c.category+(height>0?" • "+height+"p advertised":"")+sources;}
   else{String epg="Filtered".equals(category)&&!onlyFav&&!globalSearch?null:guideFor(c);value=c.category+qualityLabel(c)+sources+(epg==null?"":"\n"+epg)+(GeoAvailability.aggregate(c.urls,geoStates)==GeoAvailability.State.AVAILABLE?"  •  Reachable":"");if(rowDetails.size()>=2048)rowDetails.clear();rowDetails.put(c,value);}
  }setRowText(detail,value);
 }
 boolean currentChannelRow(ChannelRow row,int childIndex){
  if(list==null||!(list.getAdapter() instanceof ChannelAdapter)||row.channel==null)return false;
  ChannelAdapter adapter=(ChannelAdapter)list.getAdapter();int pos=list.getFirstVisiblePosition()+childIndex;
  return pos>=0&&pos<adapter.getCount()&&adapter.getItem(pos)==row.channel;
 }
 void refreshVisibleChannelRows(){if(list==null||playing||browsingCategories||listMoving())return;for(int i=0;i<list.getChildCount();i++){View v=list.getChildAt(i);if(v!=null&&v.getTag() instanceof ChannelRow){ChannelRow row=(ChannelRow)v.getTag();if(currentChannelRow(row,i))bindChannelText(row.channel,row.star,row.name,row.detail);}}}
 final Map<String,Boolean> logoDark=new HashMap<>();
 boolean listMoving(){return listScrolling||android.os.SystemClock.elapsedRealtime()-lastListInput<450;}
 void bindLogo(ImageView icon,Playlist.Channel c){
  if(disableChannelImages){icon.setImageDrawable(null);icon.setVisibility(View.GONE);return;}
  int i=LogoArt.index(c.category);icon.setBackground(tileBackground(0xff0b1c27,BORDER));icon.setImageDrawable(new LogoArt(i,LogoArt.tone(i)));icon.setContentDescription(c.name+" logo");
  if(Playlist.valid(c.logo)&&showCachedLogo(icon,c.logo))return;
  for(String url:c.logoUrls)if(showCachedLogo(icon,url))return;
  if(listMoving()){scheduleLogoRefresh();return;}long now=System.currentTimeMillis();
  if(Playlist.valid(c.logo)&&now-logoFailed.getOrDefault(c.logo,0L)>=300000L){fetchLogo(c.logo);return;}
  for(String url:c.logoUrls)if(now-logoFailed.getOrDefault(url,0L)>=300000L){fetchLogo(url);break;}
 }
 boolean showCachedLogo(ImageView icon,String url){Bitmap bitmap=logos.get(url);if(bitmap==null||bitmap.isRecycled())return false;icon.setImageBitmap(bitmap);icon.setBackground(Boolean.TRUE.equals(logoDark.get(url))?tileBackground(0xff0b1c27,BORDER):tileBackground(0xffe7edf1,0xff8fa7b6));return true;}
 String normalizedLogoUrl(String url){
  try{Uri u=Uri.parse(url);if("github.com".equalsIgnoreCase(u.getHost())){String path=u.getEncodedPath();if(path!=null&&path.contains("/blob/"))return "https://raw.githubusercontent.com"+path.replaceFirst("/blob/","/");}return url;}catch(Exception e){return url;}
 }
 void refreshVisibleLogos(){logoUiScheduled=false;if(disableChannelImages||destroyed||playing||browsingCategories||list==null||"Filtered".equals(category)&&!onlyFav&&!globalSearch)return;if(listMoving()){scheduleLogoRefresh();return;}for(int i=0;i<list.getChildCount();i++){View v=list.getChildAt(i);if(v!=null&&v.getTag() instanceof ChannelRow){ChannelRow row=(ChannelRow)v.getTag();if(currentChannelRow(row,i))bindLogo(row.image,row.channel);}}}
 void scheduleLogoRefresh(){if(disableChannelImages||destroyed||logoUiScheduled)return;logoUiScheduled=true;handler.postDelayed(()->refreshVisibleLogos(),750);}
 void fetchLogo(String url){
  Long failedAt=logoFailed.get(url);if(failedAt!=null&&System.currentTimeMillis()-failedAt<300000L)return;
  if(disableChannelImages||destroyed||!logoPending.add(url))return;
  try{logoPool.execute(()->{Bitmap bitmap=null;try{if(disableChannelImages){runOnUiThread(()->logoPending.remove(url));return;}HttpURLConnection h=(HttpURLConnection)new URL(normalizedLogoUrl(url)).openConnection();h.setConnectTimeout(5500);h.setReadTimeout(6500);h.setInstanceFollowRedirects(true);h.setRequestProperty("User-Agent","ToadTV/"+appVersion()+" (Android; channel logos)");h.setRequestProperty("Accept","image/*,application/octet-stream;q=0.8,*/*;q=0.2");
   try{if(h.getResponseCode()==200){try(InputStream in=h.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] a=new byte[8192];int n;while((n=in.read(a))!=-1){if(disableChannelImages||out.size()+n>512000)throw new IOException("Logo cancelled or too large");out.write(a,0,n);}bitmap=LogoArt.decode(out.toByteArray());}}}finally{h.disconnect();}}catch(Exception ignored){}catch(OutOfMemoryError e){android.util.Log.w("ToadTV","Logo decode exceeded memory");}
   final Bitmap result=bitmap;boolean needsDark=false;try{needsDark=result!=null&&LogoArt.needsDarkBackground(result);}catch(RuntimeException ignored){}final boolean dark=needsDark;runOnUiThread(()->{logoPending.remove(url);if(disableChannelImages||destroyed)return;if(result==null){if(logoFailed.size()>512)logoFailed.clear();logoFailed.put(url,System.currentTimeMillis());}else{logoFailed.remove(url);if(logoDark.size()>2000)logoDark.clear();logoDark.put(url,dark);logos.put(url,result);}scheduleLogoRefresh();});
  });}catch(RejectedExecutionException e){logoPending.remove(url);}
 }
 Map<Playlist.Channel,String> originalCategories=new java.util.IdentityHashMap<>();volatile long editRevision=0;long libraryRevision=0;
 String overrideKey(Playlist.Channel c){return "channel.category."+c.key();}
 String infoKey(Playlist.Channel c,String field){return "channel.info."+field+"."+c.key();}
  Object savedOverride(Map<String,?> saved,Playlist.Channel c,String prefix){
  Object v=saved.get(prefix+c.key());if(v instanceof String&&!((String)v).isEmpty())return v;
  for(String key:c.mergedKeys){v=saved.get(prefix+key);if(v instanceof String&&!((String)v).isEmpty())return v;}return null;
 }
 String savedInfo(Map<String,?> saved,Playlist.Channel c,String field){Object v=savedOverride(saved,c,"channel.info."+field+".");return v instanceof String?(String)v:"";}
 void applyChannelInfo(Playlist.Channel c,Map<String,?> saved){c.customName=savedInfo(saved,c,"name");c.customCity=savedInfo(saved,c,"city");c.customState=savedInfo(saved,c,"state");}
 boolean channelFiltering(){return prefs.getBoolean("channelFiltering",true);}
 void setChannelFiltering(boolean value){++editRevision;++libraryRevision;prefs.edit().putBoolean("channelFiltering",value).apply();ChannelPosition pos=list!=null&&!browsingCategories?new ChannelPosition(list.getSelectedItemPosition(),list.hasFocus()&&list.getSelectedItemPosition()>=0):null;applyCategoryOverrides();if("Filtered".equals(category)&&!browsingCategories&&!onlyFav&&!globalSearch&&rejected.isEmpty()&&!playing)home();else if(pos!=null)refreshPreservingPosition(pos);else refreshGeoUi();if(!value&&!loading&&!refreshRunning)scanGeoChannels(false);renderSettings();}
 boolean resolveChannelOverride(Playlist.Channel c,boolean originallyRejected,Map<String,?> saved,boolean filtering){return resolveChannelOverride(c,originallyRejected,saved,filtering,originalCategories);}
 boolean resolveChannelOverride(Playlist.Channel c,boolean originallyRejected,Map<String,?> saved,boolean filtering,Map<Playlist.Channel,String> originals){
  String original=originals.get(c);if(original==null){original=c.category;originals.put(c,original);}
  c.category=original;applyChannelInfo(c,saved);
  Object value=savedOverride(saved,c,"channel.category.");String dest=Playlist.categoryOverride(original,value instanceof String?(String)value:"");
  if(!dest.isEmpty()&&!"Filtered".equals(dest))c.category=dest;
  if(!Playlist.ADULTS.equals(c.category)&&(!c.customName.isEmpty()||!c.category.equals(original))&&Playlist.foreignLanguage(c.customName.isEmpty()?c.name:c.customName,c.group,c.id))c.category="Foreign";
  return Playlist.excludedByAutomaticFilter(filtering,originallyRejected,dest,Playlist.knownUhdChannel(c));
 }
 void applyCategoryOverrides(){displayNames.clear();cleanDisplayNames.clear();rowDetails.clear();guideMatches.clear();categoryIndex.clear();
  ArrayList<Playlist.Channel> accepted=new ArrayList<>(),excluded=new ArrayList<>();
  Map<String,?> saved=prefs.getAll();boolean filtering=channelFiltering();Map<String,List<Playlist.Channel>> custom=new LinkedHashMap<>();
  for(int pass=0;pass<2;pass++){for(Playlist.Channel c:pass==0?originalAccepted:originalRejected){
   if(c==null)continue;
   boolean exclude=resolveChannelOverride(c,pass==1,saved,filtering);
   for(String key:c.customSources.keySet()){Playlist.Channel copy=Playlist.customCopy(c,key);if(!copy.urls.isEmpty())custom.computeIfAbsent(key,k->new ArrayList<>()).add(copy);}
   if(exclude)excluded.add(c);else accepted.add(c);
  }}
  Playlist.sortChannels(accepted,null);Playlist.sortChannels(excluded,null);channels=accepted;rejected=excluded;for(Map.Entry<String,List<Playlist.Channel>> e:custom.entrySet()){List<Playlist.Channel> merged=Playlist.merge(e.getValue());Playlist.sortChannels(merged,null);e.setValue(merged);}customChannels=custom;for(Playlist.Channel c:channels)categoryIndex.computeIfAbsent(c.category,k->new ArrayList<>()).add(c);for(Map.Entry<String,List<Playlist.Channel>> e:categoryIndex.entrySet())if(Playlist.localCategory(e.getKey()))Playlist.sortChannels(e.getValue(),e.getKey());localProjection=buildLocalProjection(categoryIndex);
 }
 // The original lists retain station identities; only affected view indexes are changed.
 // Resolve by saved identity rather than the dialog's possibly stale adapter object.
 boolean updateEditedChannel(Collection<String> keys){
  final long began=android.os.SystemClock.uptimeMillis();
  ArrayList<Playlist.Channel> affected=new ArrayList<>();Set<Playlist.Channel> originallyRejected=Collections.newSetFromMap(new IdentityHashMap<Playlist.Channel,Boolean>());
  for(Playlist.Channel c:originalAccepted)if(c!=null&&keys.contains(c.key()))affected.add(c);
  for(Playlist.Channel c:originalRejected)if(c!=null&&keys.contains(c.key())){affected.add(c);originallyRejected.add(c);}
  if(affected.isEmpty())return false;
  // Remove from old indexes before changing the location/category sort keys.
  Set<String> customKeys=new LinkedHashSet<>(),localKeys=new LinkedHashSet<>();
  for(Playlist.Channel c:affected){
   if(Playlist.localCategory(c.category))localKeys.add(c.category);
   channels.remove(c);rejected.remove(c);
   List<Playlist.Channel> old=categoryIndex.get(c.category);if(old!=null)old.remove(c);
   customKeys.addAll(c.customSources.keySet());
  }
  Map<String,?> saved=prefs.getAll();boolean filtering=channelFiltering();
  for(Playlist.Channel c:affected){
   boolean excluded=resolveChannelOverride(c,originallyRejected.contains(c),saved,filtering);
   if(!excluded&&Playlist.localCategory(c.category))localKeys.add(c.category);
   displayNames.remove(c);cleanDisplayNames.remove(c);rowDetails.remove(c);guideMatches.remove(c);
   if(excluded)Playlist.insertSorted(rejected,c,null);
   else{Playlist.insertSorted(channels,c,null);Playlist.insertSorted(categoryIndex.computeIfAbsent(c.category,k->new ArrayList<>()),c,c.category);}
  }
  if(!localKeys.isEmpty()){
   Iterator<Map.Entry<Playlist.Channel,Playlist.Channel>> oldProjection=localProjection.entrySet().iterator();while(oldProjection.hasNext()){Map.Entry<Playlist.Channel,Playlist.Channel> entry=oldProjection.next();if(localKeys.contains(entry.getKey().category)||affected.contains(entry.getKey())){Playlist.Channel old=entry.getValue();if(old!=null){displayNames.remove(old);cleanDisplayNames.remove(old);rowDetails.remove(old);guideMatches.remove(old);}oldProjection.remove();}}
   for(String key:localKeys){List<Playlist.Channel> rows=categoryIndex.get(key);if(rows!=null)localProjection.putAll(Playlist.localEditProjection(rows));}
  }
  // Only custom playlists that contain the edited station need to be regenerated.
  for(String source:customKeys){
   ArrayList<Playlist.Channel> members=new ArrayList<>();
   for(List<Playlist.Channel> group:Arrays.asList(originalAccepted,originalRejected))for(Playlist.Channel c:group){if(c==null||!c.customSources.containsKey(source))continue;Playlist.Channel copy=Playlist.customCopy(c,source);if(!copy.urls.isEmpty())members.add(copy);}
   List<Playlist.Channel> merged=Playlist.merge(members);Playlist.sortChannels(merged,null);customChannels.put(source,merged);
  }
  android.util.Log.i("ToadTVPerf","Channel edit indexes "+(android.os.SystemClock.uptimeMillis()-began)+" ms; rows="+affected.size()+" custom playlists="+customKeys.size());
  return true;
 }
 void finishChannelEdit(Playlist.Channel c,ChannelPosition p,String message){
  final Set<String> keys=new LinkedHashSet<>(editKeys(c));++editRevision;++libraryRevision;
  // Dialog dismissal and focus changes must finish before touching the adapter.
  handler.post(()->{
   if(destroyed)return;
   try{
    if(!updateEditedChannel(keys)){Toast.makeText(this,"Edit saved; channel will update on next refresh",0).show();return;}
    if(p!=null&&p.valid()){
     refreshPreservingPosition(p);
     if(list!=null){if(shown.isEmpty()&&search!=null)search.requestFocus();else refreshVisibleChannelRows();}
    }else if(!playing){if(browsingCategories)filter();else requestManualListRefresh();}
    Toast.makeText(this,message,0).show();
   }catch(RuntimeException e){android.util.Log.e("ToadTV","Channel edit application failed",e);Toast.makeText(this,"Edit saved. Reopen or refresh channels to apply.",Toast.LENGTH_LONG).show();}
  });
 }
 void channelActions(Playlist.Channel c,int position){
  final ChannelPosition p=new ChannelPosition(position,true);
  if(Playlist.ADULTS.equals(c.category)&&(!adultsUnlocked||originalCategories.get(c)==null||Playlist.ADULTS.equals(originalCategories.get(c)))){toggleFav(c);refreshPreservingPosition(p);return;}
  String[] actions={favoriteChannel(c)?"Remove favorite":"Add favorite","Move to category","Reset to original category","Edit channel name / location","Reset channel name / location"};
  new AlertDialog.Builder(this).setTitle(displayName(c)).setItems(actions,(dialog,i)->{if(i==0){toggleFav(c);refreshPreservingPosition(p);}else if(i==1)chooseChannelCategory(c,p);else if(i==2){SharedPreferences.Editor edit=prefs.edit();for(String key:editKeys(c))edit.remove("channel.category."+key);edit.apply();dialog.dismiss();finishChannelEdit(c,p,"Original category restored");}else if(i==3)editChannelInfo(c,p);else resetChannelInfo(c,p);}).show();
 }
 void resetChannelInfo(Playlist.Channel c,ChannelPosition p){
  SharedPreferences.Editor edit=prefs.edit();for(String key:editKeys(c))edit.remove("channel.info.name."+key).remove("channel.info.city."+key).remove("channel.info.state."+key);edit.apply();finishChannelEdit(c,p,"Original name and location restored");
 }
 void editChannelInfo(Playlist.Channel c,ChannelPosition p){
  ScrollView scroll=new ScrollView(this);LinearLayout form=new LinearLayout(this);form.setOrientation(1);form.setPadding(dp(20),dp(10),dp(20),dp(12));scroll.addView(form);
  form.addView(secondary("Channel name",14));EditText name=new EditText(this);name.setSingleLine(true);name.setText(Playlist.channelName(c));name.setHint("Channel name");name.setSelectAllOnFocus(true);form.addView(name);
  String[] location=Playlist.channelLocation(c);form.addView(secondary("City",14));EditText city=new EditText(this);city.setSingleLine(true);city.setHint("City name");city.setText(location[1]);form.addView(city);
  form.addView(secondary("State",14));Spinner state=new Spinner(this,Spinner.MODE_DIALOG);ArrayList<String> states=new ArrayList<>();states.add("Unknown / automatic");for(int i=0;i<Playlist.STATE_CODES.length;i++)states.add(Playlist.STATE_NAMES[i]+" ("+Playlist.STATE_CODES[i]+")");ArrayAdapter<String> stateAdapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,states);stateAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);state.setAdapter(stateAdapter);int selectedState=Arrays.asList(Playlist.STATE_CODES).indexOf(location[0]);state.setSelection(selectedState+1);state.setFocusable(true);form.addView(state,new LinearLayout.LayoutParams(-1,dp(52)));
  form.addView(secondary("Custom names and locations are saved on this device. Choose Unknown / automatic to use the source location.",12));
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Edit channel").setView(scroll).setPositiveButton("Save",null).setNegativeButton("Cancel",null).create();
  dialog.setOnShowListener(d->{dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{String n=name.getText().toString().trim(),ct=city.getText().toString().trim();int si=state.getSelectedItemPosition();if(si<0||si>Playlist.STATE_CODES.length){Toast.makeText(this,"Select a valid state",0).show();return;}if(n.isEmpty()){name.setError("Enter a channel name");name.requestFocus();return;}if(si>0&&ct.isEmpty()){city.setError("Enter a city");city.requestFocus();return;}if(si<=0&&!ct.isEmpty()&&!ct.equals(location[1])){city.setError("Select a state for this city");return;}
   SharedPreferences.Editor edit=prefs.edit();for(String key:editKeys(c)){if(!n.equals(Playlist.channelName(c))||c.mergedKeys.isEmpty()){if(n.equals(c.name))edit.remove("channel.info.name."+key);else edit.putString("channel.info.name."+key,n);}if(si>0){edit.putString("channel.info.city."+key,ct).putString("channel.info.state."+key,Playlist.STATE_CODES[si-1]);}else edit.remove("channel.info.city."+key).remove("channel.info.state."+key);}edit.apply();dialog.dismiss();finishChannelEdit(c,p,"Channel updated");
  });});dialog.show();if(dialog.getWindow()!=null)dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
 }
 void chooseChannelCategory(Playlist.Channel c,ChannelPosition p){
  ArrayList<String> choices=new ArrayList<>();for(String name:Playlist.CATEGORIES)if(!Playlist.UHD.equals(name)&&!Playlist.CUSTOM.equals(name))choices.add(name);
  new AlertDialog.Builder(this).setTitle("Move "+Playlist.channelName(c)+" to").setItems(choices.toArray(new String[0]),(dialog,i)->{String dest=choices.get(i);SharedPreferences.Editor edit=prefs.edit();for(String key:editKeys(c))edit.putString("channel.category."+key,dest);if(Playlist.ADULTS.equals(dest))edit.putBoolean("category.visible."+dest,true);edit.apply();dialog.dismiss();finishChannelEdit(c,p,"Moved to "+dest);}).show();
 }
 void toggleFav(Playlist.Channel c){boolean remove=favoriteChannel(c);for(String key:editKeys(c)){if(remove)favorites.remove(key);else favorites.add(key);}prefs.edit().putStringSet("favorites",new HashSet<>(favorites)).apply();Toast.makeText(this,remove?"Removed from favorites":"Added to favorites",0).show();}
 static final int PROMOTED_START=10;
 void migratePromotedSources(){if(prefs.getBoolean("promotedSourcesV1",false))return;Set<String> next=enabled(),disabled=disabledCustomUrls();ArrayList<String> custom=customUrls();for(int i=PROMOTED_START;i<SOURCES.length;i++){String url=SOURCES[i];if(custom.contains(url)&&disabled.contains(url))continue;if(i==PROMOTED_START&&!custom.contains(url))continue;next.add(""+i);}prefs.edit().putStringSet("sources",next).putBoolean("promotedSourcesV1",true).apply();}
 void annotatePlaylistSource(List<Playlist.Channel> rows,String url,Set<String> custom,Set<String> enabledSources){if(url.equals(SOURCES[PROMOTED_START]))for(Playlist.Channel c:rows){c.category=Playlist.ADULTS;c.explicitAdultSource=true;}for(int i=0;i<SOURCES.length;i++)if(SOURCES[i].equals(url)&&enabledSources.contains(""+i))Playlist.markOrigin(rows,"builtin:"+i);if(custom.contains(url)){String key=customCategoryKey(url);Playlist.markCustom(rows,key);Playlist.markOrigin(rows,key);}}
 Set<String> enabled(){return new HashSet<>(prefs.getStringSet("sources",new HashSet<>(Arrays.asList("0","1","2","5","6","7"))));}
 void settings(){
  if(settingsDialog!=null&&settingsDialog.isShowing())return;
  final String previousTab=activeNav;updateNav("Settings");settingsTabs.clear();settingsDialog=new Dialog(this,R.style.ToadTheme);LinearLayout panel=column();settingsDialog.setContentView(panel);
  LinearLayout header=row();header.addView(brand());header.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));header.addView(button("Close",v->settingsDialog.dismiss()));panel.addView(header);
  panel.addView(heading("Settings",25));LinearLayout tabs=row();
  for(String tab:new String[]{"General","Playback","Appearance","Categories","About"}){Button b=button(tab,v->{settingsTab=tab;renderSettings();});settingsTabs.put(tab,b);addButton(tabs,b);}panel.addView(tabs);
  ScrollView scroll=new ScrollView(this);settingsItems=new LinearLayout(this);settingsItems.setOrientation(1);scroll.addView(settingsItems,new ScrollView.LayoutParams(-1,-2));panel.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  qualityHeight=prefs.getInt("qualityHeight",0);settingsTab="General";renderSettings();settingsDialog.setOnDismissListener(d->{settingsDialog=null;settingsItems=null;scanSettingStatuses.clear();guideSettingStatus=null;refreshSettingStatuses.clear();settingsTabs.clear();if("Settings".equals(activeNav))updateNav(previousTab);filter();});settingsDialog.show();updateScanKeepAwake();Window w=settingsDialog.getWindow();if(w!=null){w.setLayout(-1,-1);w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(BG));}
 }
 static final int EXPORT_STORAGE_PERMISSION=4103,IMPORT_STORAGE_PERMISSION=4104;
 File pendingExportFolder,pendingImportFolder;
 static final String MANAGEMENT_FILENAME="ToadTV-channel-management.json";
 boolean managementIoBusy=false,managementReloadPending=false;
 final ExecutorService managementIo=Executors.newSingleThreadExecutor();
 File managementFolder()throws IOException{
  File folder=getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);if(folder==null)folder=new File(getFilesDir(),"channel-backups");
  if(!folder.isDirectory()&&!folder.mkdirs())throw new IOException("Backup folder unavailable");return folder;
 }
 void chooseManagementExport(){
  if(managementIoBusy||destroyed){if(!destroyed)Toast.makeText(this,"A backup operation is running",0).show();return;}
  ArrayList<String> choices=new ArrayList<>();ArrayList<Runnable> actions=new ArrayList<>();
  choices.add("Downloads");actions.add(()->openSharedExport(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)));
  choices.add("ToadTV backup folder");actions.add(()->{try{File folder=managementFolder();browseExportFolder(folder,folder);}catch(IOException e){exportPickerError("Backup folder unavailable");}});
  if(legacyBackupStorage()){choices.add("Browse shared internal storage");actions.add(()->openSharedExport(Environment.getExternalStorageDirectory()));}
  choices.add("Quick save to ToadTV backup folder");actions.add(()->exportManagement(null));
  new AlertDialog.Builder(this).setTitle("Export channel management • Choose folder").setItems(choices.toArray(new String[0]),(dialog,i)->actions.get(i).run()).setNegativeButton("Cancel",null).show();
 }
 String managementExportName(){return "ToadTV-channel-management-"+new java.text.SimpleDateFormat("yyyyMMdd-HHmmss",Locale.US).format(new Date())+".json";}
 void exportPickerError(String message){if(destroyed)return;new AlertDialog.Builder(this).setTitle("Cannot save backup").setMessage(message+"\n\nNo backup was saved.").setPositiveButton("Choose another location",(d,i)->chooseManagementExport()).setNegativeButton("Cancel",null).show();}
 void openSharedExport(File folder){
  if(!legacyBackupStorage()){browseScopedExport(Environment.DIRECTORY_DOWNLOADS+"/");return;}
  if(Build.VERSION.SDK_INT>=23&&checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)!=android.content.pm.PackageManager.PERMISSION_GRANTED){pendingExportFolder=folder;requestPermissions(new String[]{android.Manifest.permission.WRITE_EXTERNAL_STORAGE},EXPORT_STORAGE_PERMISSION);return;}
  File root=Environment.getExternalStorageDirectory();if(root==null||folder==null){exportPickerError("Shared storage unavailable");return;}
  if(!folder.isDirectory()&&!folder.mkdirs()){exportPickerError("The selected folder cannot be created");return;}
  browseExportFolder(root,folder);
 }
 @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){
  super.onRequestPermissionsResult(request,permissions,results);
  if(request==IMPORT_STORAGE_PERMISSION){File folder=pendingImportFolder;pendingImportFolder=null;if(destroyed)return;if(folder!=null&&checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE)==android.content.pm.PackageManager.PERMISSION_GRANTED){openSharedImport(folder);}else storagePermissionDenied(false);return;}
  if(request==EXPORT_STORAGE_PERMISSION){File folder=pendingExportFolder;pendingExportFolder=null;if(destroyed)return;if(folder!=null&&checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)==android.content.pm.PackageManager.PERMISSION_GRANTED)openSharedExport(folder);else storagePermissionDenied(true);}
 }
 void storagePermissionDenied(boolean exporting){
  android.util.Log.i("ToadTVStorage","Storage permission not granted; SDK="+Build.VERSION.SDK_INT+" legacy="+legacyBackupStorage()+" export="+exporting);
  new AlertDialog.Builder(this).setTitle("Shared storage permission not granted").setMessage("Fire OS did not grant file access. Your channel edits are unchanged. You can use ToadTV's backup folder without this permission. On Fire TV, storage access may also be available under Settings > Applications > Manage Installed Applications > ToadTV > Permissions.").setPositiveButton("ToadTV backup folder",(d,i)->{try{File folder=managementFolder();browseBackupFolder(folder,folder,exporting);}catch(IOException e){if(exporting)exportPickerError("Backup folder unavailable");else importPickerError("Backup folder unavailable");}}).setNeutralButton("Choose location",(d,i)->{if(exporting)chooseManagementExport();else chooseManagementImport();}).setNegativeButton("Cancel",null).show();
 }
 void browseExportFolder(File root,File folder){browseBackupFolder(root,folder,true);}
 void newExportFolder(File root,File current){
  EditText name=new EditText(this);name.setSingleLine(true);name.setHint("Folder name");
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle("New folder").setView(name).setPositiveButton("Create",null).setNegativeButton("Cancel",(d,i)->browseExportFolder(root,current)).create();
  dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{try{File next=new File(current,safePathComponent(name.getText().toString())).getCanonicalFile();if(!next.getPath().startsWith(current.getPath()+File.separator)||(!next.isDirectory()&&!next.mkdir()))throw new IOException("Folder unavailable");dialog.dismiss();browseExportFolder(root,next);}catch(Exception e){name.setError("Use a valid, writable folder name");}}));dialog.show();
 }
 static String safePathComponent(String raw){String name=raw.trim();if(name.isEmpty()||name.equals(".")||name.equals("..")||name.length()>180||name.matches(".*[\\\\/:*?\"<>|\\p{Cntrl}].*"))throw new IllegalArgumentException("Invalid file or folder name");return name;}
 String safeBackupFilename(String raw){String name=safePathComponent(raw);return name.toLowerCase(Locale.ROOT).endsWith(".json")?name:name+".json";}
 void showExportFilename(File folder){
  EditText name=new EditText(this);name.setSingleLine(true);name.setText(managementExportName());name.setSelectAllOnFocus(true);
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Save channel backup").setMessage(folder.getAbsolutePath()).setView(name).setPositiveButton("Save",null).setNegativeButton("Cancel",null).create();
  dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{try{File file=new File(folder,safeBackupFilename(name.getText().toString()));if(file.exists()){new AlertDialog.Builder(this).setTitle("Replace existing backup?").setMessage(file.getName()).setPositiveButton("Replace",(x,y)->{dialog.dismiss();exportManagementTo(null,file,null,null);}).setNegativeButton("Cancel",null).show();}else{dialog.dismiss();exportManagementTo(null,file,null,null);}}catch(IllegalArgumentException e){name.setError("Enter a valid JSON filename");}}));dialog.show();
 }
 void browseScopedExport(String relative){
  if(managementIoBusy||destroyed)return;managementIoBusy=true;
  managementIo.execute(()->{
   final Set<String> folders=new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
   try{if(Build.VERSION.SDK_INT>=29)for(String path:SharedDownloadsApi29.folders(getContentResolver())){if(path==null||!path.startsWith(relative)||path.equals(relative))continue;String rest=path.substring(relative.length());int slash=rest.indexOf('/');if(slash>0){String child=rest.substring(0,slash);try{folders.add(safePathComponent(child));}catch(IllegalArgumentException ignored){}}}}catch(Exception ignored){}
   runOnUiThread(()->{managementIoBusy=false;if(destroyed)return;ArrayList<String> labels=new ArrayList<>();ArrayList<Runnable> actions=new ArrayList<>();
    labels.add("Save in this folder");actions.add(()->showScopedExportFilename(relative));
    labels.add("Create a new folder");actions.add(()->newScopedExportFolder(relative));
    labels.add("Choose another location");actions.add(()->chooseManagementExport());
    if(!relative.equals(Environment.DIRECTORY_DOWNLOADS+"/")){int slash=relative.lastIndexOf('/',relative.length()-2);if(slash>=0){String parent=relative.substring(0,slash+1);labels.add(".. (Parent folder)");actions.add(()->browseScopedExport(parent));}}
    for(String folder:folders){labels.add(folder+"/");actions.add(()->browseScopedExport(relative+folder+"/"));}
    new AlertDialog.Builder(this).setTitle(relative+" • Shared storage").setItems(labels.toArray(new String[0]),(d,i)->actions.get(i).run()).setNegativeButton("Cancel",null).show();
   });
  });
 }
 void newScopedExportFolder(String relative){
  EditText name=new EditText(this);name.setSingleLine(true);name.setHint("Folder name");
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle("New folder").setView(name).setPositiveButton("Continue",null).setNegativeButton("Cancel",(d,i)->browseScopedExport(relative)).create();
  dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{try{String next=relative+safePathComponent(name.getText().toString())+"/";dialog.dismiss();browseScopedExport(next);}catch(IllegalArgumentException e){name.setError("Enter a valid folder name");}}));dialog.show();
 }
 void showScopedExportFilename(String relative){
  EditText name=new EditText(this);name.setSingleLine(true);name.setText(managementExportName());name.setSelectAllOnFocus(true);
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Save channel backup").setMessage(relative).setView(name).setPositiveButton("Save",null).setNegativeButton("Cancel",(d,i)->browseScopedExport(relative)).create();
  dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{try{String filename=safeBackupFilename(name.getText().toString());dialog.dismiss();exportManagementTo(null,null,relative,filename);}catch(IllegalArgumentException e){name.setError("Enter a valid JSON filename");}}));dialog.show();
 }
 @android.annotation.TargetApi(29) static final class SharedDownloadsApi29 {
  static Set<String> folders(ContentResolver resolver){Set<String> out=new LinkedHashSet<>();Uri base=android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI;try(android.database.Cursor cursor=resolver.query(base,new String[]{android.provider.MediaStore.MediaColumns.RELATIVE_PATH},null,null,null)){if(cursor!=null)while(cursor.moveToNext()){String path=cursor.getString(0);if(path!=null)out.add(path);}}return out;}
  static String write(ContentResolver resolver,byte[] bytes,String relative,String filename)throws IOException{
   ContentValues values=new ContentValues();values.put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME,filename);values.put(android.provider.MediaStore.MediaColumns.MIME_TYPE,"application/json");values.put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH,relative);values.put(android.provider.MediaStore.MediaColumns.IS_PENDING,1);
   Uri uri=resolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI,values);if(uri==null)throw new IOException("Cannot create shared download");
   boolean success=false;try{try(OutputStream output=resolver.openOutputStream(uri,"w")){if(output==null)throw new IOException("Cannot open shared download");output.write(bytes);output.flush();}
    values.clear();values.put(android.provider.MediaStore.MediaColumns.IS_PENDING,0);if(resolver.update(uri,values,null,null)<1)throw new IOException("Cannot finalize shared download");success=true;
    try(android.database.Cursor cursor=resolver.query(uri,new String[]{android.provider.MediaStore.MediaColumns.DISPLAY_NAME,android.provider.MediaStore.MediaColumns.RELATIVE_PATH},null,null,null)){if(cursor!=null&&cursor.moveToFirst())return cursor.getString(1)+cursor.getString(0);}catch(RuntimeException ignored){}
    return relative+filename;
   }finally{if(!success)try{resolver.delete(uri,null,null);}catch(RuntimeException ignored){}}
  }
 }
 static final class ImportEntry {
  final String label;final File file;final Uri uri;final boolean folder;
  ImportEntry(String label,File file,Uri uri,boolean folder){this.label=label;this.file=file;this.uri=uri;this.folder=folder;}
 }
 boolean isBackupFile(String name){return name!=null&&name.toLowerCase(Locale.ROOT).endsWith(".json");}
 @android.annotation.TargetApi(29) static final class BackupStorageApi29 {
  static boolean legacy(){return Environment.isExternalStorageLegacy();}
 }
 boolean legacyBackupStorage(){return Build.VERSION.SDK_INT<29||BackupStorageApi29.legacy();}
 void chooseManagementImport(){
  if(managementIoBusy||destroyed){if(!destroyed)Toast.makeText(this,"A backup operation is running",0).show();return;}
  ArrayList<String> choices=new ArrayList<>();ArrayList<Runnable> actions=new ArrayList<>();
  choices.add(legacyBackupStorage()?"Downloads":"Downloads (accessible backups)");actions.add(()->openSharedImport(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)));
  choices.add("ToadTV backup folder");actions.add(()->{try{File folder=managementFolder();browseImportFolder(folder,folder);}catch(IOException e){importPickerError("Backup folder unavailable");}});
  if(legacyBackupStorage()){choices.add("Browse shared internal storage");actions.add(()->openSharedImport(Environment.getExternalStorageDirectory()));}
  choices.add("Enter local file path");actions.add(()->showImportPath());
  new AlertDialog.Builder(this).setTitle("Import channel management • Choose file").setItems(choices.toArray(new String[0]),(d,i)->actions.get(i).run()).setNegativeButton("Cancel",null).show();
 }
 void openSharedImport(File folder){
  if(!legacyBackupStorage()){browseSharedDownloads();return;}
  if(Build.VERSION.SDK_INT>=23&&checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE)!=android.content.pm.PackageManager.PERMISSION_GRANTED){pendingImportFolder=folder;requestPermissions(new String[]{android.Manifest.permission.READ_EXTERNAL_STORAGE},IMPORT_STORAGE_PERMISSION);return;}
  File root=Environment.getExternalStorageDirectory();if(root==null||folder==null){importPickerError("Shared storage unavailable");return;}browseImportFolder(root,folder);
 }
 void importPickerError(String message){if(destroyed)return;new AlertDialog.Builder(this).setTitle("Cannot browse backups").setMessage(message+"\n\nNo channel edits were changed.").setPositiveButton("Choose another location",(d,i)->chooseManagementImport()).setNegativeButton("Cancel",null).show();}
 void browseImportFolder(File root,File folder){browseBackupFolder(root,folder,false);}
 void browseBackupFolder(File root,File folder,boolean exporting){
  if(managementIoBusy||destroyed)return;managementIoBusy=true;
  managementIo.execute(()->{try{
   File base=root.getCanonicalFile(),current=folder.getCanonicalFile();if(!current.equals(base)&&!current.getPath().startsWith(base.getPath()+File.separator))throw new IOException("Folder outside storage");
   File[] children=current.listFiles();if(children==null)throw new IOException("Folder unavailable");
   ArrayList<ImportEntry> entries=new ArrayList<>();for(File child:children){if(child.isHidden())continue;boolean directory=child.isDirectory();if(!directory&&(exporting||!isBackupFile(child.getName())))continue;if(!directory&&!child.isFile())continue;
    File resolved=child.getCanonicalFile();if(!resolved.getPath().startsWith(base.getPath()+File.separator))continue;
    entries.add(new ImportEntry(child.getName()+(directory?"/":""),resolved,null,directory));
   }
   Collections.sort(entries,(x,y)->x.folder!=y.folder?(x.folder?-1:1):x.label.compareToIgnoreCase(y.label));
   runOnUiThread(()->{managementIoBusy=false;if(destroyed)return;ArrayList<String> labels=new ArrayList<>();ArrayList<Runnable> actions=new ArrayList<>();
    if(exporting){labels.add("Save in this folder");actions.add(()->showExportFilename(current));labels.add("Create a new folder");actions.add(()->newExportFolder(base,current));}
    labels.add("Choose another location");actions.add(()->{if(exporting)chooseManagementExport();else chooseManagementImport();});
    if(!current.equals(base)){labels.add(".. (Parent folder)");actions.add(()->browseBackupFolder(base,current.getParentFile(),exporting));}
    for(ImportEntry entry:entries){labels.add(entry.label);actions.add(()->{if(entry.folder)browseBackupFolder(base,entry.file,exporting);else importManagement(null,entry.file);});}
    if(entries.isEmpty()&&!exporting){labels.add("No JSON backups in this folder");actions.add(()->browseImportFolder(base,current));}
    new AlertDialog.Builder(this).setTitle(current.getAbsolutePath()).setItems(labels.toArray(new String[0]),(d,i)->actions.get(i).run()).setNegativeButton("Cancel",null).show();
   });
  }catch(Exception e){runOnUiThread(()->{managementIoBusy=false;if(exporting)exportPickerError("This folder is unavailable or cannot be read. Check storage permissions.");else importPickerError("This folder is unavailable or cannot be read. Check storage permissions.");});}});
 }
 @android.annotation.TargetApi(29) static final class ImportDownloadsApi29 {
  static List<ImportEntry> list(ContentResolver resolver)throws IOException{
   ArrayList<ImportEntry> out=new ArrayList<>();Uri base=android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI;
   String[] columns={android.provider.MediaStore.MediaColumns._ID,android.provider.MediaStore.MediaColumns.DISPLAY_NAME,android.provider.MediaStore.MediaColumns.RELATIVE_PATH};
   try(android.database.Cursor cursor=resolver.query(base,columns,android.provider.MediaStore.MediaColumns.DISPLAY_NAME+" LIKE ?",new String[]{"%.json"},android.provider.MediaStore.MediaColumns.RELATIVE_PATH+" ASC, "+android.provider.MediaStore.MediaColumns.DISPLAY_NAME+" ASC")){
    if(cursor==null)throw new IOException("Downloads unavailable");
    while(cursor.moveToNext()){String name=cursor.getString(1),relative=cursor.getString(2);if(name==null||!name.toLowerCase(Locale.ROOT).endsWith(".json"))continue;
     out.add(new ImportEntry((relative==null?"":relative)+name,null,ContentUris.withAppendedId(base,cursor.getLong(0)),false));}
   }return out;
  }
 }
 void browseSharedDownloads(){
  if(managementIoBusy||destroyed)return;managementIoBusy=true;
  managementIo.execute(()->{try{
   List<ImportEntry> entries=Build.VERSION.SDK_INT>=29?ImportDownloadsApi29.list(getContentResolver()):Collections.emptyList();
   runOnUiThread(()->{managementIoBusy=false;if(destroyed)return;ArrayList<String> labels=new ArrayList<>();ArrayList<Runnable> actions=new ArrayList<>();
    labels.add("Choose another location");actions.add(()->chooseManagementImport());
    for(ImportEntry entry:entries){labels.add(entry.label);actions.add(()->importManagement(entry.uri,null));}
    if(entries.isEmpty()){labels.add("No accessible JSON backups • check ToadTV backup folder");actions.add(()->chooseManagementImport());}
    new AlertDialog.Builder(this).setTitle("Shared Downloads • accessible backups").setItems(labels.toArray(new String[0]),(d,i)->actions.get(i).run()).setNegativeButton("Cancel",null).show();
   });
  }catch(Exception e){runOnUiThread(()->{managementIoBusy=false;importPickerError("Shared Downloads cannot be read. Try the ToadTV backup folder.");});}});
 }
 void showImportPath(){
  try{File folder=managementFolder();EditText path=new EditText(this);path.setSingleLine(true);path.setText(new File(folder,MANAGEMENT_FILENAME).getAbsolutePath());path.setSelectAllOnFocus(true);
   new AlertDialog.Builder(this).setTitle("Import JSON file").setMessage("Enter a readable local JSON file path.").setView(path).setPositiveButton("Import",(d,i)->{String value=path.getText().toString().trim();if(!value.isEmpty())importManagement(null,new File(value));}).setNegativeButton("Cancel",null).show();
  }catch(IOException e){importPickerError("Backup folder unavailable");}
 }
 byte[] encodeManagement(Map<String,?> saved)throws Exception{
  Map<String,Map<String,String>> rows=ChannelManagement.collect(saved);org.json.JSONArray channelsJson=new org.json.JSONArray();
  for(Map.Entry<String,Map<String,String>> row:rows.entrySet()){org.json.JSONObject item=new org.json.JSONObject();item.put("id",row.getKey());for(String field:ChannelManagement.FIELDS)if(row.getValue().containsKey(field))item.put(field,row.getValue().get(field));channelsJson.put(item);}
  org.json.JSONObject rootJson=new org.json.JSONObject();rootJson.put("format",ChannelManagement.FORMAT);rootJson.put("version",ChannelManagement.VERSION);rootJson.put("channels",channelsJson);
  byte[] bytes=rootJson.toString(2).getBytes(StandardCharsets.UTF_8);if(bytes.length>ChannelManagement.MAX_BYTES)throw new IOException("Backup exceeds 4 MB");return bytes;
 }
 Map<String,Map<String,String>> decodeManagement(InputStream input)throws Exception{
  if(input==null)throw new IOException("Cannot open file");
  ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[8192];int n;while((n=input.read(buf))!=-1){if(out.size()+n>ChannelManagement.MAX_BYTES)throw new IOException("Backup exceeds 4 MB");out.write(buf,0,n);}
  String content=new String(out.toByteArray(),StandardCharsets.UTF_8);if(content.startsWith("\ufeff"))content=content.substring(1);
  org.json.JSONTokener tokener=new org.json.JSONTokener(content);Object rootValue=tokener.nextValue();if(!(rootValue instanceof org.json.JSONObject)||tokener.nextClean()!=0)throw new IOException("Invalid backup JSON");
  org.json.JSONObject doc=(org.json.JSONObject)rootValue;
  if(!ChannelManagement.FORMAT.equals(doc.opt("format"))||!(doc.opt("version") instanceof Number)||((Number)doc.opt("version")).doubleValue()!=ChannelManagement.VERSION)throw new IOException("Unsupported ToadTV backup format or version");
  org.json.JSONArray rows=doc.getJSONArray("channels");if(rows.length()>ChannelManagement.MAX_CHANNELS)throw new IOException("Too many edited channels");
  Map<String,Map<String,String>> parsed=new LinkedHashMap<>();
  for(int i=0;i<rows.length();i++){org.json.JSONObject item=rows.getJSONObject(i);Object identity=item.opt("id");if(!(identity instanceof String))throw new IOException("Missing channel identifier");String id=(String)identity;ChannelManagement.validateId(id);if(parsed.containsKey(id))throw new IOException("Duplicate channel identifier");Map<String,String> fields=new LinkedHashMap<>();
   Iterator<String> keys=item.keys();while(keys.hasNext()){String field=keys.next();if("id".equals(field))continue;Object v=item.opt(field);if(!(v instanceof String))throw new IOException("Invalid channel override");ChannelManagement.validateField(field,(String)v);fields.put(field,(String)v);}
   if(fields.isEmpty())throw new IOException("Empty channel override");parsed.put(id,fields);
  }return parsed;
 }
 void exportManagement(Uri uri){exportManagementTo(uri,null,null,null);}
 void exportManagementTo(Uri uri,File selectedFile,String relative,String filename){
  if(managementIoBusy||destroyed)return;managementIoBusy=true;final Map<String,?> saved=prefs.getAll();
  managementIo.execute(()->{try{
   byte[] bytes=encodeManagement(saved);int count=ChannelManagement.collect(saved).size();String location;
   if(uri!=null){try(OutputStream output=getContentResolver().openOutputStream(uri,"w")){if(output==null)throw new IOException("Cannot create document");output.write(bytes);output.flush();}location=uri.toString();}
   else if(relative!=null&&Build.VERSION.SDK_INT>=29){location=SharedDownloadsApi29.write(getContentResolver(),bytes,relative,filename);}
   else{File file=selectedFile!=null?selectedFile:new File(managementFolder(),managementExportName());android.util.AtomicFile atomic=new android.util.AtomicFile(file);FileOutputStream output=null;try{output=atomic.startWrite();output.write(bytes);atomic.finishWrite(output);}catch(IOException e){if(output!=null)atomic.failWrite(output);throw e;}location=file.getAbsolutePath();}
   final String message=count+" edited channels exported.\n\n"+location;runOnUiThread(()->{managementIoBusy=false;if(!destroyed)new AlertDialog.Builder(this).setTitle("Export complete").setMessage(message).setPositiveButton("OK",null).show();});
  }catch(Exception e){managementError("Export failed",e);}});
 }
 void importManagement(Uri uri,File file){
  if(managementIoBusy||destroyed)return;managementIoBusy=true;
  managementIo.execute(()->{try(InputStream input=uri!=null?getContentResolver().openInputStream(uri):new FileInputStream(file)){
   Map<String,Map<String,String>> rows=decodeManagement(input);Map<String,String> changes=ChannelManagement.flatten(rows);
   runOnUiThread(()->{managementIoBusy=false;if(destroyed)return;
    // Use explicit buttons instead of setMessage + setItems; old Fire OS AlertDialog
    // implementations may hide the item list when a message is also present.
    new AlertDialog.Builder(this).setTitle("Import "+rows.size()+" edited channels").setMessage("Merge: add these changes and overwrite matching fields only.\n\nReplace: remove all existing channel-management edits and use this backup instead.\n\nPlaylist sources, favorites, passwords and parental PIN remain unchanged. Edits for missing channels are kept for future loads.").setPositiveButton("Merge",(d,i)->applyManagementImport(changes,false,rows.size())).setNeutralButton("Replace all",(d,i)->new AlertDialog.Builder(this).setTitle("Replace all channel edits?").setMessage("This removes saved category, title and location changes that are not in this file. Other settings stay intact.").setPositiveButton("Replace",(x,y)->applyManagementImport(changes,true,rows.size())).setNegativeButton("Cancel",null).show()).setNegativeButton("Cancel",null).show();
   });
  }catch(Exception e){managementError("Import failed",e);}});
 }
 void managementError(String title,Exception error){android.util.Log.w("ToadTV","Channel backup operation failed: "+error.getClass().getSimpleName());runOnUiThread(()->{managementIoBusy=false;if(!destroyed)new AlertDialog.Builder(this).setTitle(title).setMessage("The file could not be read, written or validated. No channel edits were changed. Check the selected location and permissions.").setPositiveButton("OK",null).show();});}
 void applyManagementImport(Map<String,String> changes,boolean replace,int count){
  SharedPreferences.Editor edit=prefs.edit();if(replace)for(String key:prefs.getAll().keySet())if(ChannelManagement.isOverride(key))edit.remove(key);
  for(Map.Entry<String,String> e:changes.entrySet())edit.putString(e.getKey(),e.getValue());
  // Preserve the existing parental PIN and category visibility settings.
  ++editRevision;++libraryRevision;edit.apply();managementReloadPending=true;
  Toast.makeText(this,count+" channel edits imported; updating saved library",Toast.LENGTH_LONG).show();
  refresh(false);
 }
 void settingRow(String label,String description,Runnable action){
  LinearLayout item=row();item.setPadding(dp(14),dp(10),dp(14),dp(10));item.setBackground(interactive(CARD,false));item.setFocusable(true);item.setClickable(true);item.setMinimumHeight(dp(66));
  LinearLayout words=new LinearLayout(this);words.setOrientation(1);words.addView(heading(label,16));TextView descriptionView=secondary(description,13);words.addView(descriptionView);if("Refresh program guide".equals(label))guideSettingStatus=descriptionView;if("Check built-in stream health".equals(label))scanSettingStatuses.put(Playlist.SCOPE_BUILTIN,descriptionView);if("Check custom stream health".equals(label))scanSettingStatuses.put(Playlist.SCOPE_CUSTOM,descriptionView);if("Refresh built-in channels".equals(label))refreshSettingStatuses.put(Playlist.SCOPE_BUILTIN,descriptionView);if("Refresh custom channels".equals(label))refreshSettingStatuses.put(Playlist.SCOPE_CUSTOM,descriptionView);item.addView(words,new LinearLayout.LayoutParams(0,-2,1));TextView arrow=heading("›",24);arrow.setTextColor(ACCENT);item.addView(arrow);item.setOnClickListener(v->action.run());LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(8);settingsItems.addView(item,p);
 }
 String appVersion(){try{return getPackageManager().getPackageInfo(getPackageName(),0).versionName;}catch(Exception e){return "Unknown";}}
 void renderSettings(){if(settingsItems==null)return;guideSettingStatus=null;scanSettingStatuses.clear();refreshSettingStatuses.clear();for(Map.Entry<String,Button> e:settingsTabs.entrySet())styleTab(e.getValue(),e.getKey().equals(settingsTab));settingsItems.removeAllViews();settingsItems.addView(heading(settingsTab,20));switch(settingsTab){
  case "Playback":
   stabilityRow("Enhanced buffering","buffer");stabilityRow("Automatic reconnection","reconnect");stabilityRow("Automatic source switching","failover");stabilityRow("Adaptive quality recovery","adaptive");stabilityRow("Prefer highest resolution sources","uhd");stabilityRow("Live-edge recovery","live");stabilityRow("Prioritize reliable sources","health");stabilityRow("Pause background scans during playback","scan");stabilityRow("Playback watchdog","watchdog");
   settingRow("Preferred quality",qualityHeight==0?"Auto • adaptive resolution":"Up to "+qualityHeight+"p",()->chooseQuality());
   settingRow("Start in fullscreen",prefs.getBoolean("autoFullscreen",false)?"On":"Off",()->{prefs.edit().putBoolean("autoFullscreen",!prefs.getBoolean("autoFullscreen",false)).apply();renderSettings();});
   settingRow("Playback controls","Select or tap to reveal controls in fullscreen. Back exits fullscreen.",()->new AlertDialog.Builder(this).setTitle("Playback controls").setMessage("Menu toggles fullscreen. Select or tap the video to show controls. Back exits fullscreen, then returns to the channel list.").setPositiveButton("OK",null).show());break;
  case "Categories":
   settingRow("Export channel management","Save category moves, titles, cities and states to a JSON file",()->chooseManagementExport());
   settingRow("Import channel management","Merge or replace saved channel edits from a JSON file",()->chooseManagementImport());
   settingsItems.addView(secondary("Enabled categories remain visible even when no channels are available.",13));
   for(String name:categoryKeys()){Switch toggle=new Switch(this);toggle.setText(categoryTitle(name));toggle.setTextColor(FG);toggle.setTextSize(16);toggle.setPadding(dp(14),dp(10),dp(14),dp(10));toggle.setMinHeight(dp(56));toggle.setBackground(interactive(CARD,false));toggle.setFocusable(true);toggle.setChecked(categoryEnabled(name));toggle.setOnCheckedChangeListener((button,checked)->{prefs.edit().putBoolean("category.visible."+name,checked).apply();if(!checked&&Playlist.ADULTS.equals(name))adultsUnlocked=false;if(checked&&!Playlist.ADULTS.equals(name)&&!loading)scanGeoChannels(false);if(!checked&&!browsingCategories&&!onlyFav&&!globalSearch&&name.equals(category)&&!playing)home();else filter();});LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(6);settingsItems.addView(toggle,lp);}break;
  case "Appearance":
   Switch disableImages=new Switch(this);disableImages.setText("Disable channel images");disableImages.setTextColor(FG);disableImages.setTextSize(16);disableImages.setPadding(dp(14),dp(10),dp(14),dp(10));disableImages.setMinHeight(dp(56));disableImages.setBackground(interactive(CARD,false));disableImages.setChecked(disableChannelImages);disableImages.setFocusable(true);settingsItems.addView(disableImages,new LinearLayout.LayoutParams(-1,-2));settingsItems.addView(secondary("On: text-only channel rows; no logo downloads. Home category artwork is unchanged.",13));disableImages.setOnCheckedChangeListener((v,checked)->{disableChannelImages=checked;prefs.edit().putBoolean("disableChannelImages",checked).apply();if(checked){logoPool.getQueue().clear();logoPending.clear();logos.evictAll();logoDark.clear();}if(list!=null&&!playing&&!browsingCategories){ChannelPosition position=new ChannelPosition(list.getSelectedItemPosition(),list.hasFocus()&&list.getSelectedItemPosition()>=0);list.setAdapter(new ChannelAdapter(shown));restoreChannelPosition(position);}if(!checked)scheduleLogoRefresh();});
   settingRow("Home screen","Category browser • all enabled categories, including empty ones",()->{settingsDialog.dismiss();home();});break;
  case "About":
   settingRow("ToadTV "+appVersion(),"Media3 ExoPlayer • Android and Fire TV",()->new AlertDialog.Builder(this).setTitle("ToadTV "+appVersion()).setMessage("No account, telemetry or app-inserted ads. Use only authorized streams. Availability varies by source and location.").setPositiveButton("OK",null).show());
   settingRow("Source policy","Public and user-provided authorized streams only",()->new AlertDialog.Builder(this).setTitle("Source policy").setMessage("Geo-blocked channels are hidden when all sources explicitly report a regional restriction. Uncertain checks remain visible. No geographic restriction bypass.").setPositiveButton("OK",null).show());break;
  default:
   settingRow("Channel filtering",channelFiltering()?"On • automatic channel selection":"Off • show automatically excluded channels",()->setChannelFiltering(!channelFiltering()));
   settingRow("Playlist sources","Choose enabled public M3U sources",()->sourceSettings());settingRow("Custom playlists",activeCustomUrls().size()+" / "+customUrls().size()+" enabled • Add, edit or delete",()->customPlaylists());settingRow("Playlist load status",playlistFailureCount()+" failed • View details and disable sources",()->playlistLoadStatus());settingRow("Check built-in stream health",scanDescription(Playlist.SCOPE_BUILTIN),()->audit(Playlist.SCOPE_BUILTIN));settingRow("Check custom stream health",scanDescription(Playlist.SCOPE_CUSTOM),()->audit(Playlist.SCOPE_CUSTOM));settingRow("Adults Only PIN","Set or change local parental PIN",()->adultPin(()->setAdultPin(true)));settingRow("XMLTV guide","Configure the optional program guide URL",()->editUrl("Public XMLTV guide URL","epg",()->loadGuide(true)));settingRow("Refresh built-in channels",refreshDescription(Playlist.SCOPE_BUILTIN),()->refresh(true,null,Playlist.SCOPE_BUILTIN));settingRow("Refresh custom channels",refreshDescription(Playlist.SCOPE_CUSTOM),()->refresh(true,null,Playlist.SCOPE_CUSTOM));settingRow("Program guide sources","View individual guide status and errors",()->showGuideDetails());settingRow("Refresh program guide",guideStatus,()->{loadGuide(true);Toast.makeText(this,guideStatus,Toast.LENGTH_LONG).show();});
 }}
 ArrayList<String> customUrls(){ArrayList<String> result=new ArrayList<>();String legacy=prefs.getString("custom","").trim();if(Playlist.valid(legacy))result.add(legacy);for(String line:prefs.getString("customUrls","").split("\\r?\\n")){String url=line.trim();if(Playlist.valid(url)&&!result.contains(url))result.add(url);}return result;}
 Set<String> disabledCustomUrls(){return new HashSet<>(prefs.getStringSet("customDisabled",Collections.emptySet()));}
 ArrayList<String> activeCustomUrls(){ArrayList<String> urls=customUrls();urls.removeAll(disabledCustomUrls());return urls;}
 String customNameKey(String url){return "customPlaylistName."+UUID.nameUUIDFromBytes(url.getBytes(StandardCharsets.UTF_8));}
 static String customCategoryKey(String url){return "custom:"+UUID.nameUUIDFromBytes(url.getBytes(StandardCharsets.UTF_8));}
 boolean isCustomCategory(String key){return key!=null&&key.startsWith("custom:");}
 void ensureCustomTitles(){Set<String> used=new HashSet<>();SharedPreferences.Editor edit=prefs.edit();ArrayList<String> urls=customUrls();for(int i=0;i<urls.size();i++){String url=urls.get(i),title=prefs.getString(customNameKey(url),"").trim();if(title.isEmpty())title="Playlist "+(i+1);String base=title;int n=2;while(!used.add(title.toLowerCase(Locale.ROOT)))title=base+" ("+(n++)+")";edit.putString(customNameKey(url),title);}edit.apply();}
 String categoryTitle(String key){if(!isCustomCategory(key))return key;for(String url:customUrls())if(customCategoryKey(url).equals(key))return "Custom: "+prefs.getString(customNameKey(url),"Playlist");return "Custom playlist";}
 List<String> categoryKeys(){ArrayList<String> keys=new ArrayList<>();for(String key:Playlist.CATEGORIES)if(!Playlist.CUSTOM.equals(key)){keys.add(key);if("NFL".equals(key))keys.add(NflGameCenter.CATEGORY);}for(String url:activeCustomUrls())keys.add(customCategoryKey(url));return keys;}
 List<Playlist.Channel> customRows(String key){List<Playlist.Channel> rows=customChannels.get(key);return rows==null?Collections.emptyList():rows;}
 boolean customCategoryActive(String key){for(String url:activeCustomUrls())if(customCategoryKey(url).equals(key))return true;return false;}

 void customPlaylists(){
  ensureCustomTitles();ArrayList<String> original=customUrls(),draft=new ArrayList<>(original);Set<String> disabled=disabledCustomUrls();ArrayList<String> originalActive=activeCustomUrls();Map<String,String> names=new HashMap<>();for(String url:draft)names.put(url,prefs.getString(customNameKey(url),""));
  Dialog dialog=new Dialog(this,R.style.ToadTheme);
  LinearLayout body=column();body.setPadding(dp(16),dp(10),dp(16),dp(10));dialog.setContentView(body);
  LinearLayout header=row();header.addView(heading("Custom playlists",24),new LinearLayout.LayoutParams(0,-2,1));header.addView(button("Cancel",v->dialog.dismiss()));body.addView(header);
  TextView summary=secondary("",14);body.addView(summary);
  ListView entries=new ListView(this);entries.setFocusable(true);entries.setItemsCanFocus(false);entries.setDivider(new android.graphics.drawable.ColorDrawable(BG));entries.setDividerHeight(dp(6));entries.setPadding(0,dp(4),0,dp(4));entries.setClipToPadding(false);body.addView(entries,new LinearLayout.LayoutParams(-1,0,1));
  BaseAdapter adapter=new BaseAdapter(){
   public int getCount(){return draft.size();}public Object getItem(int position){return draft.get(position);}public long getItemId(int position){return position;}
   public View getView(int position,View convertView,ViewGroup parent){
    LinearLayout item;TextView name,address,status;
    if(convertView==null){item=new LinearLayout(MainActivity.this);item.setOrientation(LinearLayout.VERTICAL);item.setPadding(dp(12),dp(7),dp(12),dp(7));item.setLayoutParams(new AbsListView.LayoutParams(-1,-2));item.setBackground(tileBackground(CARD,BORDER));
     name=heading("",17);address=text("",15);address.setSingleLine(false);address.setHorizontallyScrolling(false);address.setEllipsize(null);address.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_SIMPLE);address.setHyphenationFrequency(android.text.Layout.HYPHENATION_FREQUENCY_NONE);address.setTextDirection(View.TEXT_DIRECTION_LTR);status=secondary("",13);item.addView(name,new LinearLayout.LayoutParams(-1,-2));item.addView(address,new LinearLayout.LayoutParams(-1,-2));item.addView(status,new LinearLayout.LayoutParams(-1,-2));item.setTag(new TextView[]{name,address,status});
    }else{item=(LinearLayout)convertView;TextView[] views=(TextView[])item.getTag();name=views[0];address=views[1];status=views[2];}
    String url=draft.get(position),label=names.get(url);name.setText(label==null||label.isEmpty()?"Playlist "+(position+1):label);address.setText(url);status.setText(disabled.contains(url)?"Disabled":playlistStatusLine(url));status.setTextColor(disabled.contains(url)?MUTED:prefs.getBoolean(playlistResultKey(url)+".failed",false)?0xffffa3a3:ACCENT);return item;
   }
  };
  entries.setAdapter(adapter);entries.setSelector(tileBackground(0x224dba67,ACCENT));entries.setDrawSelectorOnTop(true);
  Runnable redraw=()->{int selected=entries.getSelectedItemPosition(),enabledCount=0;for(String url:draft)if(!disabled.contains(url))enabledCount++;adapter.notifyDataSetChanged();if(selected>=0&&!draft.isEmpty())entries.setSelection(Math.min(selected,draft.size()-1));summary.setText(draft.isEmpty()?"No playlists. Select Add playlist to get started.":draft.size()+" playlists • "+enabledCount+" enabled • Select a playlist for details or actions.");};
  LinearLayout actions=row();
  Button add=button("Add playlist",v->{if(draft.size()>=20){Toast.makeText(this,"Maximum 20 custom playlists",0).show();return;}editCustomPlaylist(draft,names,disabled,-1,redraw);});addButton(actions,add);
  Button saveButton=button("Save",v->{SharedPreferences.Editor save=prefs.edit().remove("custom").putString("customUrls",android.text.TextUtils.join("\n",draft));for(String url:original)if(!draft.contains(url))save.remove(customNameKey(url));for(String url:draft)save.putString(customNameKey(url),names.get(url)==null?"":names.get(url));disabled.retainAll(draft);save.putStringSet("customDisabled",new HashSet<>(disabled));save.apply();displayNames.clear();cleanDisplayNames.clear();rowDetails.clear();dialog.dismiss();renderSettings();if(!originalActive.equals(activeCustomUrls())){if(isCustomCategory(category)&&!customCategoryActive(category)&&!playing&&!browsingCategories)home();else if(!playing&&!browsingCategories&&isCustomCategory(category))channelScreen();else filter();refresh(true);}else if(!playing&&!browsingCategories&&isCustomCategory(category))channelScreen();else filter();Toast.makeText(this,"Custom playlists saved",0).show();});addButton(actions,saveButton);body.addView(actions);
  entries.setOnItemClickListener((list,view,position,id)->{if(position<0||position>=draft.size())return;String url=draft.get(position),name=names.get(url),title=name==null||name.isEmpty()?"Playlist "+(position+1):name;new AlertDialog.Builder(this).setTitle(title).setItems(new String[]{"Load details",disabled.contains(url)?"Enable playlist":"Disable playlist","Edit playlist","Delete playlist"},(d,i)->{if(i==0){AlertDialog detail=new AlertDialog.Builder(this).setTitle(title).setMessage(url+"\n\n"+(disabled.contains(url)?"Disabled • last known result\n\n":"")+playlistDetails(url)).setPositiveButton("OK",null).show();if(detail.getWindow()!=null)detail.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);}else if(i==1){if(!disabled.remove(url))disabled.add(url);redraw.run();}else if(i==2)editCustomPlaylist(draft,names,disabled,position,redraw);else new AlertDialog.Builder(this).setTitle("Delete playlist?").setMessage("Only this playlist will be removed. Other playlists will remain. Select Save in the playlist manager to apply.").setPositiveButton("Delete",(confirm,which)->{draft.remove(position);names.remove(url);disabled.remove(url);redraw.run();}).setNegativeButton("Cancel",null).show();}).show();});
  redraw.run();dialog.show();Window w=dialog.getWindow();if(w!=null){w.setLayout(-1,-1);w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(BG));w.setFlags(WindowManager.LayoutParams.FLAG_SECURE,WindowManager.LayoutParams.FLAG_SECURE);}if(draft.isEmpty())add.requestFocus();else entries.requestFocus();
 }
 void editCustomPlaylist(ArrayList<String> draft,Map<String,String> names,Set<String> disabled,int position,Runnable redraw){
  String old=position<0?"":draft.get(position);
  LinearLayout fields=new LinearLayout(this);fields.setOrientation(LinearLayout.VERTICAL);fields.setPadding(dp(20),dp(8),dp(20),dp(8));
  EditText name=new EditText(this);name.setSingleLine(true);name.setHint("Playlist title (required)");name.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);name.setText(names.get(old)==null?"":names.get(old));fields.addView(name,new LinearLayout.LayoutParams(-1,-2));
  EditText address=new EditText(this);address.setSingleLine(true);address.setHint("https://…/playlist.m3u or stream.m3u8");address.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);address.setText(old);fields.addView(address,new LinearLayout.LayoutParams(-1,-2));
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle(position<0?"Add playlist":"Edit playlist").setView(fields).setPositiveButton(position<0?"Add":"Update",null).setNegativeButton("Cancel",null).create();
  dialog.setOnShowListener(d->{dialog.getButton(-1).setOnClickListener(v->{String title=name.getText().toString().trim();if(title.isEmpty()){name.setError("Enter a playlist title");return;}for(String other:draft)if(!other.equals(old)&&title.equalsIgnoreCase(names.get(other))){name.setError("Choose a unique playlist title");return;}String url=address.getText().toString().trim();if(!Playlist.valid(url)){address.setError("Enter a valid HTTP(S) playlist URL");return;}if(draft.contains(url)&&!url.equals(old)){address.setError("This playlist is already in the list");return;}if(position<0)draft.add(url);else{draft.set(position,url);if(!old.equals(url)){names.remove(old);if(disabled.remove(old))disabled.add(url);}}names.put(url,title);dialog.dismiss();redraw.run();});});
  dialog.show();if(dialog.getWindow()!=null)dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
 }
 String pinHash(String pin,String salt){try{javax.crypto.SecretKeyFactory f=javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1");byte[] bytes=f.generateSecret(new javax.crypto.spec.PBEKeySpec(pin.toCharArray(),android.util.Base64.decode(salt,2),30000,256)).getEncoded();return android.util.Base64.encodeToString(bytes,2);}catch(Exception e){return "";}}
 void setAdultPin(boolean changing){pinDialog(changing?"Change Adults Only PIN":"Set Adults Only PIN",pin->{byte[] random=new byte[16];new java.security.SecureRandom().nextBytes(random);String salt=android.util.Base64.encodeToString(random,2);String hash=pinHash(pin,salt);if(hash.isEmpty())return;prefs.edit().putString("adultSalt",salt).putString("adultHash",hash).apply();adultsUnlocked=false;Toast.makeText(this,"PIN saved. Select Adults Only to unlock.",0).show();});}
 interface PinAction{void run(String pin);}
 void pinDialog(String title,PinAction action){EditText edit=new EditText(this);edit.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD);edit.setHint("4–8 digit PIN");AlertDialog d=new AlertDialog.Builder(this).setTitle(title).setView(edit).setPositiveButton("Continue",null).setNegativeButton("Cancel",null).create();d.setOnShowListener(v->d.getButton(-1).setOnClickListener(b->{String pin=edit.getText().toString();if(!pin.matches("[0-9]{4,8}")){edit.setError("Enter 4–8 digits");return;}d.dismiss();action.run(pin);}));d.show();}
 void adultPin(Runnable after){String stored=prefs.getString("adultHash","");if(stored.isEmpty()){setAdultPin(false);return;}pinDialog("Adults Only • enter PIN",pin->{String hash=pinHash(pin,prefs.getString("adultSalt",""));if(!hash.isEmpty()&&java.security.MessageDigest.isEqual(hash.getBytes(StandardCharsets.UTF_8),stored.getBytes(StandardCharsets.UTF_8))){adultsUnlocked=true;after.run();}else Toast.makeText(this,"Incorrect PIN",0).show();});}
 void applyAdultMetadata(List<Playlist.Channel> all,boolean allowDownload){File cache=new File(getCacheDir(),"adult-metadata.json");try{String data;if(cache.exists()){data=read(cache);if(allowDownload&&System.currentTimeMillis()-cache.lastModified()>=604800000L)new Thread(()->{try{String fresh=Playlist.download("https://iptv-org.github.io/api/channels.json",25000000);new org.json.JSONArray(fresh);write(cache,fresh);}catch(Exception ignored){}}).start();}else{if(!allowDownload)return;try{data=Playlist.download("https://iptv-org.github.io/api/channels.json",25000000);new org.json.JSONArray(data);write(cache,data);}catch(Exception e){if(!cache.exists())return;data=read(cache);}}org.json.JSONArray a=new org.json.JSONArray(data);Set<String> ids=new HashSet<>();Map<String,String> countries=new HashMap<>();Map<String,org.json.JSONObject> locations=new HashMap<>();for(int i=0;i<a.length();i++){org.json.JSONObject j=a.optJSONObject(i);if(j!=null){String key=j.optString("id").toLowerCase(Locale.ROOT);if(j.optBoolean("is_nsfw"))ids.add(key);if(!key.isEmpty())locations.put(key,j);String country=j.optString("country","");if(!key.isEmpty()&&!country.isEmpty())countries.put(key,country);}}for(Playlist.Channel c:all){String id=c.id.toLowerCase(Locale.ROOT).split("@",2)[0];if(ids.contains(id))c.category=Playlist.ADULTS;String country=countries.get(id);if(country!=null)Playlist.applyCountryMetadata(c,country);org.json.JSONObject location=locations.get(id);if(location!=null)Playlist.applyLocation(c,location.optString("city",""),location.optString("subdivision",""));}}catch(Exception ignored){}}
 void audit(int scope){if(scope==Playlist.SCOPE_CUSTOM&&activeCustomUrls().isEmpty()){Toast.makeText(this,"No enabled custom playlists",0).show();return;}if(categoryBackgroundPaused&&!playing){if(settingsDialog!=null&&settingsDialog.isShowing())settingsDialog.dismiss();home();}if(refreshRunning||channels.isEmpty()){queuedAuditScope|=scope;updateScanStatus();if(!refreshRunning)refresh(true,null,scope);Toast.makeText(this,"Health check queued after refresh",0).show();return;}saveHealthCache();scanGeoChannels(true,scope);refreshGeoUi();updateScanStatus();Toast.makeText(this,scopeLabel(scope)+" stream health check requested",0).show();}

 String playlistResultKey(String url){return "playlistResult."+UUID.nameUUIDFromBytes(url.getBytes(StandardCharsets.UTF_8));}
 final Set<String> pendingPlaylists=new HashSet<>();
 int playlistTotal=0,playlistDone=0;
 String playlistStatus(String url){if(pendingPlaylists.contains(url))return "Checking / queued…";return prefs.getString(playlistResultKey(url)+".summary","Not checked yet");}
 String playlistStatusLine(String url){String status=playlistStatus(url);if(pendingPlaylists.contains(url)||!prefs.getBoolean(playlistResultKey(url)+".failed",false))return status;String detail=prefs.getString(playlistResultKey(url)+".detail","");return status+(detail.isEmpty()?"":" • "+detail.split("\\n",2)[0]);}
 final Map<Integer,TextView> refreshSettingStatuses=new HashMap<>();
 final Map<Integer,String> lastScopedRefresh=new HashMap<>();
 String refreshPhase="",lastRefreshResult="";
 int activeRefreshScope=Playlist.SCOPE_ALL,queuedRefreshScope=0;
 boolean activeRefreshForce=false;String activeRefreshRetry=null;String activeRefreshSignature="";
 String refreshDescription(int scope){if(refreshRunning&&(activeRefreshScope&scope)!=0)return playlistProgress();if(refreshQueued&&(queuedRefreshScope&scope)!=0)return "Refresh queued";String previous=lastScopedRefresh.get(scope);if(previous!=null)return previous;long finished=prefs.getLong("lastPlaylistRefresh."+scope,0);return finished>0?"Last completed "+java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,java.text.DateFormat.SHORT).format(new java.util.Date(finished))+" • Select to refresh":"Refresh now; other playlists remain saved";}
 String playlistProgress(){if(!refreshRunning)return "";return refreshPhase.isEmpty()?"Checking "+playlistDone+" / "+playlistTotal+" playlists":refreshPhase;}
 void updateRefreshUi(){for(Map.Entry<Integer,TextView> entry:refreshSettingStatuses.entrySet())entry.getValue().setText(refreshDescription(entry.getKey()));updateStatus(latestStatus);}
 void postRefreshPhase(String phase){runOnUiThread(()->{if(!destroyed&&refreshRunning){refreshPhase=phase;updateRefreshUi();}});}

 boolean hasPlaylistDiagnostics(List<String> urls){for(String url:urls)if(!prefs.contains(playlistResultKey(url)+".time"))return false;return true;}

 String playlistDetails(String url){String key=playlistResultKey(url);long at=prefs.getLong(key+".time",0),success=prefs.getLong(key+".success",0);return playlistStatus(url)+"\n"+prefs.getString(key+".detail","Refresh channels to check this playlist.")+(at==0?"":"\n\nLast checked: "+java.text.DateFormat.getDateTimeInstance().format(new java.util.Date(at)))+(success==0?"":"\nLast successful download: "+java.text.DateFormat.getDateTimeInstance().format(new java.util.Date(success)));}
 static String playlistError(Throwable error){
  Throwable e=error;while(e instanceof java.util.concurrent.ExecutionException&&e.getCause()!=null)e=e.getCause();
  if(e instanceof java.util.concurrent.TimeoutException||e instanceof java.net.SocketTimeoutException)return "Connection or download timed out";
  if(e instanceof java.net.UnknownHostException)return "DNS lookup failed; check the hostname or connection";
  if(e instanceof java.net.ConnectException)return "Could not connect to the server";
  if(e instanceof javax.net.ssl.SSLException)return "TLS/SSL certificate or handshake failed";
  String m=e.getMessage()==null?"":e.getMessage();
  if(m.matches("HTTP [0-9]{3}")){int code=Integer.parseInt(m.substring(5));return m+(code==401?" — authentication required":code==403?" — access forbidden":code==404?" — playlist not found":code==429?" — rate limited":code>=500?" — server error":"");}
  if(m.equals("Empty playlist"))return "No playable M3U entries found; the response may be empty or not an M3U playlist";
  if(m.equals("Download too large"))return "Playlist exceeds the 25 MB download limit";
  if(m.equals("Download deadline exceeded"))return "Playlist download exceeded its time limit";
  if(e instanceof java.io.FileNotFoundException)return "Playlist or cached file not found";
  return "Could not load playlist ("+e.getClass().getSimpleName()+")";
 }
 static class SourceResult {
  final List<Playlist.Channel> rows;final String summary,detail;final boolean failed,checked;boolean unchanged=false,cacheSaved=true;
  SourceResult(List<Playlist.Channel> rows,String summary,String detail,boolean failed){this(rows,summary,detail,failed,true);}
  SourceResult(List<Playlist.Channel> rows,String summary,String detail,boolean failed,boolean checked){this.rows=rows;this.summary=summary;this.detail=detail;this.failed=failed;this.checked=checked;}
 }
 List<Playlist.Channel> parsePlaylistSource(String url,String data)throws IOException{
  List<Playlist.Channel> rows=Playlist.parseSource(data,playlistCountry(url),url,prefs.getString(customNameKey(url),""));
  boolean direct=rows.size()==1&&Playlist.isDirectHls(rows.get(0));String key=playlistResultKey(url)+".directHls";
  if(!rows.isEmpty()&&prefs.getBoolean(key,false)!=direct)prefs.edit().putBoolean(key,direct).apply();
  return rows;
 }
 SourceResult cachedSource(String url,String reason){List<Playlist.Channel> rows=Collections.emptyList();try{File f=playlistFile(url);if(f.exists())rows=parsePlaylistSource(url,read(f));}catch(Exception ignored){}return new SourceResult(rows,rows.isEmpty()?"Failed":"Failed • cached channels retained",reason+(rows.isEmpty()?"\nNo usable cached playlist.":"\nUsing "+rows.size()+" cached entries."),true);}
 void saveSourceResult(SharedPreferences.Editor edit,String url,SourceResult result){String key=playlistResultKey(url);if(!result.checked&&prefs.contains(key+".time"))return;edit.putString(key+".summary",result.summary).putString(key+".detail",result.detail).putBoolean(key+".failed",result.failed);if(result.checked){long now=System.currentTimeMillis();edit.putLong(key+".time",now);if(!result.failed)edit.putLong(key+".success",now);}}
 String sourceLabel(String url){ArrayList<String> custom=customUrls();int i=custom.indexOf(url);if(i>=0){String name=prefs.getString(customNameKey(url),"");return name.isEmpty()?"Custom playlist "+(i+1):name;}for(int j=0;j<SOURCES.length;j++)if(SOURCES[j].equals(url))return SOURCE_NAMES[j];return Playlist.redact(url);}
 boolean sourceEnabled(String url){if(activeCustomUrls().contains(url))return true;Set<String> active=enabled();for(int i=0;i<SOURCES.length;i++)if(SOURCES[i].equals(url)&&active.contains(""+i))return true;return false;}
 ArrayList<String> allPlaylistUrls(){LinkedHashSet<String> urls=new LinkedHashSet<>(Arrays.asList(SOURCES));urls.addAll(customUrls());return new ArrayList<>(urls);}
 int playlistFailureCount(){int n=0;for(String url:allPlaylistUrls())if(sourceEnabled(url)&&prefs.getBoolean(playlistResultKey(url)+".failed",false))n++;return n;}
 void showPlaylistDetails(String name,String url,boolean disabled){new AlertDialog.Builder(this).setTitle(name).setMessage((disabled?"Disabled • last known result\n\n":"")+Playlist.redact(url)+"\n\n"+playlistDetails(url)).setPositiveButton("OK",null).show();}
 void togglePlaylistSource(String url){boolean on=sourceEnabled(url);Set<String> off=disabledCustomUrls(),en=enabled();if(customUrls().contains(url)){if(on)off.add(url);else off.remove(url);}for(int j=0;j<SOURCES.length;j++)if(SOURCES[j].equals(url)){if(on)en.remove(""+j);else en.add(""+j);}prefs.edit().putStringSet("customDisabled",off).putStringSet("sources",en).apply();renderSettings();refresh(true);}
 int playlistOrder(String url){return !sourceEnabled(url)?3:prefs.getBoolean(playlistResultKey(url)+".failed",false)?0:pendingPlaylists.contains(url)?1:2;}
 String playlistRow(String url){return sourceLabel(url)+"\n"+(sourceEnabled(url)?playlistStatusLine(url):"Disabled");}
 void playlistLoadStatus(){
  ArrayList<String> urls=allPlaylistUrls();Collections.sort(urls,(x,y)->Integer.compare(playlistOrder(x),playlistOrder(y)));
  ArrayList<String> labels=new ArrayList<>();for(String url:urls)labels.add(playlistRow(url));
  ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_list_item_1,labels);
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Playlist load status").setAdapter(adapter,(d,i)->playlistSourceDetail(urls.get(i))).setNeutralButton("Refresh all",(d,i)->{refresh(true);playlistLoadStatus();}).setNegativeButton("Close",null).create();
  Runnable repaint=new Runnable(){public void run(){if(destroyed||!dialog.isShowing())return;boolean changed=false;for(int i=0;i<urls.size();i++){String next=playlistRow(urls.get(i));if(!next.equals(labels.get(i))){labels.set(i,next);changed=true;}}if(changed)adapter.notifyDataSetChanged();String progress=playlistProgress();dialog.setTitle(progress.isEmpty()?"Playlist load status • "+playlistFailureCount()+" failed":progress);handler.postDelayed(this,750);}};
  dialog.setOnDismissListener(d->handler.removeCallbacks(repaint));dialog.show();repaint.run();
 }
 void playlistSourceDetail(String url){boolean on=sourceEnabled(url);AlertDialog.Builder b=new AlertDialog.Builder(this).setTitle(sourceLabel(url)).setMessage(Playlist.redact(url)+"\n\n"+(on?"Enabled":"Disabled")+"\n"+playlistDetails(url)).setPositiveButton(on?"Disable":"Enable",(d,i)->{togglePlaylistSource(url);playlistLoadStatus();}).setNegativeButton("Back",(d,i)->playlistLoadStatus());if(on)b.setNeutralButton("Retry playlist",(d,i)->{refresh(true,url);playlistLoadStatus();});b.show();}
 void sourceSettings(){Set<String> en=enabled();boolean[] checked=new boolean[SOURCES.length];for(int i=0;i<checked.length;i++)checked[i]=en.contains(""+i);new AlertDialog.Builder(this).setTitle("Public playlist sources").setMultiChoiceItems(SOURCE_NAMES,checked,(d,i,b)->checked[i]=b).setPositiveButton("Apply",(d,i)->{Set<String> next=new HashSet<>();for(int j=0;j<checked.length;j++)if(checked[j])next.add(""+j);prefs.edit().putStringSet("sources",next).apply();refresh(true);}).setNegativeButton("Cancel",null).show();}
 void editUrl(String title,String key,Runnable after){EditText edit=new EditText(this);edit.setSingleLine(true);edit.setText(prefs.getString(key,key.equals("epg")?DEFAULT_GUIDE:""));edit.setHint("https://… (empty removes)");new AlertDialog.Builder(this).setTitle(title).setView(edit).setPositiveButton("Save",(d,i)->{String url=edit.getText().toString().trim();if(!url.isEmpty()&&!Playlist.valid(url)){Toast.makeText(this,"Use a valid HTTP(S) URL",1).show();return;}prefs.edit().putString(key,url).apply();after.run();}).setNegativeButton("Cancel",null).show();}
 String read(File f)throws IOException{try(InputStream in=new FileInputStream(f);ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>30000000)throw new IOException("Cache too large");out.write(b,0,n);}return new String(out.toByteArray(),StandardCharsets.UTF_8);}}
 void write(File f,String text)throws IOException{File tmp=new File(f.getPath()+".tmp");try(OutputStream out=new FileOutputStream(tmp)){out.write(text.getBytes(StandardCharsets.UTF_8));}if(!tmp.renameTo(f)){tmp.delete();throw new IOException("Cache update failed");}}
 static final long LIBRARY_TTL=86400000L;
 boolean refreshRunning=false,refreshQueued=false;volatile boolean playlistRefreshBusy=false;
 String builtinUhdPlaylist(){return "#EXTM3U\n"+
 "#EXTINF:-1 tvg-id=\"Clarity4K.us@SD\" tvg-country=\"US\" group-title=\"USA Entertainment\",Clarity 4K\nhttps://pb-qyrvophnifz47.akamaized.net/Clarity_4K.m3u8\n"+
 "#EXTINF:-1 tvg-id=\"BloombergTV.us@Plus\" tvg-country=\"US\" group-title=\"USA Entertainment\",Bloomberg TV+\nhttps://66e4bbba.wurl.com/master/f36d25e7e52f1ba8d7e56eb859c636563214f541/TEctZ2JfQmxvb21iZXJnVFZQbHVzX0hMUw/playlist.m3u8\n"+
 "#EXTINF:-1 tvg-id=\"BloombergTV.us@Plus\" tvg-country=\"US\" group-title=\"USA Entertainment\",Bloomberg TV+\nhttps://bloomberg.com/media-manifest/streams/phoenix-us.m3u8\n";}
 List<Playlist.Channel> builtinUhdRows()throws IOException{return Playlist.parse(builtinUhdPlaylist(),"US");}
 File playlistFile(String url){return new File(getCacheDir(),"m3u-"+UUID.nameUUIDFromBytes(url.getBytes(StandardCharsets.UTF_8)));}
 String playlistCountry(String url){return (url.equals(SOURCES[2])||url.equals(SOURCES[7])||url.equals(SOURCES[11])||url.equals(SOURCES[13])||url.equals(SOURCES[15])||url.equals(SOURCES[22])||BUILTIN_UHD.equals(url))?"US":"";}
 List<String> publishedCustomUrls=null; Set<String> publishedPublicSources=null;
 String librarySignature(List<String> urls,List<String> custom){return UUID.nameUUIDFromBytes((android.text.TextUtils.join("\n",urls)+"\ncustom:\n"+android.text.TextUtils.join("\n",custom)+(custom.isEmpty()?"":"\nparser:hls-v1")+"\nparser:local-feed-v1").getBytes(StandardCharsets.UTF_8)).toString();}
 android.util.AtomicFile libraryFile(String signature){return new android.util.AtomicFile(new File(getFilesDir(),"library-v1-"+signature+".bin"));}
 void writeChannelList(DataOutputStream out,List<Playlist.Channel> list)throws IOException{
  out.writeInt(list.size());for(Playlist.Channel c:list){out.writeUTF(c.name);out.writeUTF(c.id);out.writeUTF(c.group);out.writeUTF(c.logo);out.writeUTF(c.country);out.writeUTF(c.category);out.writeUTF(c.city);out.writeUTF(c.state);out.writeBoolean(c.geoTagged);out.writeInt(c.urls.size());for(String u:c.urls)out.writeUTF(u);out.writeInt(c.logoUrls.size());for(String u:c.logoUrls)out.writeUTF(u);out.writeInt(c.customStreams.size());for(String u:c.customStreams)out.writeUTF(u);out.writeInt(c.resolutionHints.size());for(Map.Entry<String,Integer> e:c.resolutionHints.entrySet()){out.writeUTF(e.getKey());out.writeInt(e.getValue());}out.writeInt(c.streamOrigins.size());for(Map.Entry<String,Set<String>> e:c.streamOrigins.entrySet()){out.writeUTF(e.getKey());out.writeInt(e.getValue().size());for(String origin:e.getValue())out.writeUTF(origin);}out.writeInt(c.customSources.size());for(Map.Entry<String,Set<String>> e:c.customSources.entrySet()){out.writeUTF(e.getKey());out.writeInt(e.getValue().size());for(String u:e.getValue())out.writeUTF(u);}out.writeInt(c.mergedKeys.size());for(String alias:c.mergedKeys)out.writeUTF(alias);}
 }
 int libraryCount(DataInputStream in,int max)throws IOException{int n=in.readInt();if(n<0||n>max)throw new IOException("Invalid cached count");return n;}
 List<Playlist.Channel> readChannelList(DataInputStream in,int schema)throws IOException{
  int n=libraryCount(in,200000);ArrayList<Playlist.Channel> list=new ArrayList<>(n);for(int i=0;i<n;i++){
   String name=in.readUTF(),id=in.readUTF(),group=in.readUTF(),logo=in.readUTF(),country=in.readUTF(),cat=in.readUTF();
   Playlist.Channel c=new Playlist.Channel(name,id,group,logo,country,cat,in.readUTF(),in.readUTF(),in.readBoolean());
   int streams=libraryCount(in,10000);for(int j=0;j<streams;j++)c.urls.add(in.readUTF());c.logoUrls.clear();int art=libraryCount(in,10000);for(int j=0;j<art;j++)c.logoUrls.add(in.readUTF());int customCount=libraryCount(in,10000);for(int j=0;j<customCount;j++){String u=in.readUTF();if(c.urls.contains(u))c.customStreams.add(u);}int hintCount=libraryCount(in,10000);for(int h=0;h<hintCount;h++){String u=in.readUTF();int height=in.readInt();if(c.urls.contains(u)&&height>0&&height<=8640)c.resolutionHints.put(u,height);}int originCount=libraryCount(in,10000);for(int o=0;o<originCount;o++){String u=in.readUTF();int nOrigins=libraryCount(in,100);Set<String> origins=new LinkedHashSet<>();for(int k=0;k<nOrigins;k++)origins.add(in.readUTF());if(c.urls.contains(u)&&!origins.isEmpty())c.streamOrigins.put(u,origins);}int sourceCount=libraryCount(in,100);for(int j=0;j<sourceCount;j++){String key=in.readUTF();int sourceStreams=libraryCount(in,10000);Set<String> members=new LinkedHashSet<>();for(int k=0;k<sourceStreams;k++){String u=in.readUTF();if(c.urls.contains(u))members.add(u);}if(!members.isEmpty())c.customSources.put(key,members);}if(schema>=12){int aliases=libraryCount(in,10000);ArrayList<String> keys=new ArrayList<>(aliases);for(int k=0;k<aliases;k++)keys.add(in.readUTF());if(!keys.isEmpty())c.mergedKeys=Collections.unmodifiableList(keys);}if(!c.urls.isEmpty())list.add(c);
  }return list;
 }
 List<List<Playlist.Channel>> readLibrary(String signature){
  try(DataInputStream in=new DataInputStream(new BufferedInputStream(libraryFile(signature).openRead()))){int schema=in.readInt();if(schema!=9&&schema!=10&&schema!=11&&schema!=12)throw new IOException("Unsupported library cache");List<Playlist.Channel> good=readChannelList(in,schema),bad=readChannelList(in,schema);if(schema<11){for(Iterator<Playlist.Channel> it=bad.iterator();it.hasNext();){Playlist.Channel c=it.next();if(Playlist.isForeign(c)){c.category="Foreign";good.add(c);it.remove();}}for(List<Playlist.Channel> group:Arrays.asList(good,bad))for(Playlist.Channel c:group){if(!Playlist.ADULTS.equals(c.category)&&Playlist.isForeign(c))c.category="Foreign";if(c.urls.size()==1){int height=Playlist.advertisedHeight(c.name);if(height>0)c.resolutionHints.merge(c.urls.get(0),height,Math::max);}}List<List<Playlist.Channel>> migrated=Playlist.mergeLibraryBuckets(good,bad);saveLibrary(signature,migrated);return migrated;}if(schema<12){List<List<Playlist.Channel>> migrated=Playlist.mergeLibraryBuckets(good,bad);saveLibrary(signature,migrated);return migrated;}return Arrays.asList(good,bad);}catch(Exception e){return null;}
 }
 boolean saveLibrary(String signature,List<List<Playlist.Channel>> library){
  android.util.AtomicFile file=libraryFile(signature);FileOutputStream raw=null;try{raw=file.startWrite();DataOutputStream out=new DataOutputStream(new BufferedOutputStream(raw));out.writeInt(12);writeChannelList(out,library.get(0));writeChannelList(out,library.get(1));out.flush();file.finishWrite(raw);return true;}catch(Exception e){if(raw!=null)file.failWrite(raw);android.util.Log.w("ToadTV","Library cache write failed",e);return false;}
 }
 List<List<Playlist.Channel>> processLibrary(List<Playlist.Channel> all,boolean allowMetadataDownload){
  applyAdultMetadata(all,allowMetadataDownload);List<Playlist.Channel> accepted=new ArrayList<>(),excluded=new ArrayList<>();for(Playlist.Channel c:all){Playlist.separateNewsFeed(c);if(Playlist.ADULTS.equals(c.category)){if(c.explicitAdultSource)accepted.add(c);else if(!c.customStreams.isEmpty())accepted.add(Playlist.customCopy(c));}else if(Playlist.isForeign(c)){c.category="Foreign";accepted.add(c);}else if(Playlist.realUsChannel(c))accepted.add(c);else excluded.add(c);}return Playlist.mergeLibraryBuckets(accepted,excluded);
 }
 boolean usableLibrary(List<List<Playlist.Channel>> library){return library!=null&&(!library.get(0).isEmpty()||!library.get(1).isEmpty());}
 static final class PreparedLibrary {
  final List<List<Playlist.Channel>> raw;final Map<Playlist.Channel,String> originals=new IdentityHashMap<>();final Map<String,Integer> formats=new HashMap<>();final Map<String,List<Playlist.Channel>> categories=new HashMap<>(),custom=new LinkedHashMap<>();final List<Playlist.Channel> accepted=new ArrayList<>(),excluded=new ArrayList<>();Map<Playlist.Channel,Playlist.Channel> projection;final long editRevision;
  PreparedLibrary(List<List<Playlist.Channel>> raw,long rev){this.raw=raw;editRevision=rev;}
 }
 PreparedLibrary prepareLibrary(List<List<Playlist.Channel>> library){
  if(library==null)return null;
  final long start=android.os.SystemClock.elapsedRealtime(),rev=editRevision;final Map<String,?> saved=prefs.getAll();boolean filtering=!Boolean.FALSE.equals(saved.get("channelFiltering"));PreparedLibrary out=new PreparedLibrary(library,rev);
  for(int pass=0;pass<2;pass++)for(Playlist.Channel c:library.get(pass)){if(c==null)continue;
   for(Map.Entry<String,Integer> hint:c.resolutionHints.entrySet())out.formats.merge(hint.getKey(),hint.getValue(),Math::max);
   boolean exclude=resolveChannelOverride(c,pass==1,saved,filtering,out.originals);
   for(String key:c.customSources.keySet()){Playlist.Channel copy=Playlist.customCopy(c,key);if(!copy.urls.isEmpty())out.custom.computeIfAbsent(key,k->new ArrayList<>()).add(copy);}
   if(exclude)out.excluded.add(c);else out.accepted.add(c);
  }
  Playlist.sortChannels(out.accepted,null);Playlist.sortChannels(out.excluded,null);
  for(Map.Entry<String,List<Playlist.Channel>> entry:out.custom.entrySet()){List<Playlist.Channel> merged=Playlist.merge(entry.getValue());Playlist.sortChannels(merged,null);entry.setValue(merged);}
  for(Playlist.Channel c:out.accepted)out.categories.computeIfAbsent(c.category,k->new ArrayList<>()).add(c);
  for(Map.Entry<String,List<Playlist.Channel>> entry:out.categories.entrySet())if(Playlist.localCategory(entry.getKey()))Playlist.sortChannels(entry.getValue(),entry.getKey());
  out.projection=buildLocalProjection(out.categories);android.util.Log.i("ToadTVPerf","Prepared library off UI in "+(android.os.SystemClock.elapsedRealtime()-start)+" ms");return out;
 }
 boolean publishPreparedLibrary(PreparedLibrary ready,boolean clear){
  if(ready==null||(!clear&&!usableLibrary(ready.raw)))return false;
  // Preferences can change while an independent snapshot is being prepared.
  if(ready.editRevision!=editRevision){if(!managementReloadPending){refreshQueued=true;queuedRetry=null;queuedRefreshScope=Playlist.SCOPE_ALL;}android.util.Log.i("ToadTVPerf","Discarded stale library indexes after edit");return false;}
  long start=android.os.SystemClock.uptimeMillis();++libraryRevision;
  advertisedFormats=ready.formats;originalCategories=ready.originals;originalAccepted=ready.raw.get(0);originalRejected=ready.raw.get(1);channels=ready.accepted;rejected=ready.excluded;categoryIndex=ready.categories;customChannels=ready.custom;localProjection=ready.projection;
  displayNames.clear();cleanDisplayNames.clear();rowDetails.clear();guideMatches.clear();
  loading=false;refreshGeoUi();android.util.Log.i("ToadTVPerf","Library UI swap "+(android.os.SystemClock.uptimeMillis()-start)+" ms");return true;
 }
 synchronized void bumpRawRevision(){prefs.edit().putLong("playlistRawRevision",prefs.getLong("playlistRawRevision",0)+1).apply();}
 SourceResult loadPlaylistSource(String url,boolean force,String retryUrl)throws IOException{
  if(BUILTIN_UHD.equals(url)){List<Playlist.Channel> rows=builtinUhdRows();SourceResult result=new SourceResult(rows,"Loaded • "+rows.size()+" entries","Built-in playlist",false);result.unchanged=true;return result;}
  File f=playlistFile(url);String key=playlistResultKey(url);
  boolean targeted=retryUrl!=null&&!retryUrl.equals(url);
  if((targeted||(!force&&prefs.contains(key+".time")&&System.currentTimeMillis()-f.lastModified()<LIBRARY_TTL))&&f.exists()){try{List<Playlist.Channel> cached=parsePlaylistSource(url,read(f));if(!cached.isEmpty()){boolean failed=prefs.getBoolean(key+".failed",false);SourceResult result=new SourceResult(cached,failed?"Failed • cached channels retained":"Cached • "+cached.size()+" entries",failed?prefs.getString(key+".detail","Previous download failed; using cached playlist."):"Using saved playlist.",failed,false);result.unchanged=true;return result;}}catch(Exception ignored){}}
  if(targeted)return new SourceResult(Collections.emptyList(),prefs.getString(key+".summary","Not checked yet"),prefs.getString(key+".detail","No saved playlist. Use Refresh all."),prefs.getBoolean(key+".failed",false),false);
  String etag=f.exists()?prefs.getString(key+".etag",""):"",modified=f.exists()?prefs.getString(key+".modified",""):"";
  Playlist.DownloadResult response=Playlist.downloadConditional(url,25000000,etag,modified);
  String data=response.notModified?read(f):response.body;
  boolean same=response.notModified;
  if(!same&&f.exists())try{same=data.equals(read(f));}catch(IOException ignored){}
  List<Playlist.Channel> parsed=parsePlaylistSource(url,data);if(parsed.isEmpty())throw new IOException("Empty playlist");
  boolean saved=same;if(!same)try{write(f,data);bumpRawRevision();saved=true;}catch(IOException ignored){}
  if(saved){SharedPreferences.Editor validators=prefs.edit();if(!response.notModified){validators.putString(key+".etag",response.etag).putString(key+".modified",response.modified);}validators.apply();f.setLastModified(System.currentTimeMillis());}
  boolean directHls=parsed.size()==1&&Playlist.isDirectHls(parsed.get(0));SourceResult loaded=new SourceResult(parsed,directHls?"Loaded • HLS stream":(same?"Unchanged • ":"Loaded • ")+parsed.size()+" entries",directHls?"HLS manifest detected; the original URL is used as one playable channel.":same?"Server or saved content confirms the playlist is unchanged.":"Playlist downloaded and parsed successfully.",false);loaded.unchanged=same;loaded.cacheSaved=saved;return loaded;
 }
 void publishPlaylistProgress(String url,SourceResult result,List<String> custom,Set<String> en){runOnUiThread(()->{if(destroyed||!custom.equals(activeCustomUrls())||!en.equals(enabled()))return;SharedPreferences.Editor edit=prefs.edit();saveSourceResult(edit,url,result);edit.apply();if(pendingPlaylists.remove(url))playlistDone++;refreshPhase=scopeLabel(activeRefreshScope)+" • "+playlistDone+" / "+playlistTotal+" playlists";updateRefreshUi();});}
 void refresh(boolean force){refresh(force,null,Playlist.SCOPE_ALL);}
 String queuedRetry=null;
 void refresh(boolean force,String retryUrl){refresh(force,retryUrl,Playlist.SCOPE_ALL);}
 void refresh(boolean force,String retryUrl,int scope){

  Set<String> en=enabled();final ArrayList<String> customSnapshot=activeCustomUrls();ArrayList<String> urls=new ArrayList<>();for(int i=0;i<SOURCES.length;i++)if(en.contains(""+i))urls.add(SOURCES[i]);for(String url:customSnapshot)if(!urls.contains(url))urls.add(url);
  final Set<String> customSourceUrls=new HashSet<>(customSnapshot);
  final Set<String> selectedUrls=new LinkedHashSet<>();
  for(String url:urls){boolean builtin=false;for(int i=0;i<SOURCES.length;i++)if(en.contains(""+i)&&SOURCES[i].equals(url)){builtin=true;break;}if(Playlist.scopeMatches(scope,builtin,customSourceUrls.contains(url))&&(retryUrl==null||retryUrl.equals(url)))selectedUrls.add(url);}
  if(force&&scope!=Playlist.SCOPE_ALL&&selectedUrls.isEmpty()){Toast.makeText(this,"No enabled "+scopeLabel(scope).toLowerCase(Locale.ROOT)+" playlists",0).show();return;}
  final String signature=librarySignature(urls,customSnapshot),attemptKey="libraryAttempt."+signature,coverageKey="libraryCoverage."+signature;
  final boolean configChanged=(publishedCustomUrls!=null&&!publishedCustomUrls.equals(customSnapshot))||(publishedPublicSources!=null&&!publishedPublicSources.equals(en));
  if(refreshRunning){if(force){
   boolean covered=signature.equals(activeRefreshSignature)&&activeRefreshForce&&(activeRefreshScope&scope)==scope&&(activeRefreshRetry==null||java.util.Objects.equals(activeRefreshRetry,retryUrl));
   if(covered){Toast.makeText(this,"Refresh already running",0).show();}
   else{if(!refreshQueued){queuedRetry=retryUrl;queuedRefreshScope=scope;}else{queuedRefreshScope|=scope;if(!java.util.Objects.equals(queuedRetry,retryUrl))queuedRetry=null;}refreshQueued=true;Toast.makeText(this,scopeLabel(scope)+" refresh queued",0).show();}
   updateRefreshUi();
  }return;}
  final boolean managementRequested=managementReloadPending;final boolean managementOnly=managementRequested&&!force;managementReloadPending=false;
  refreshRunning=true;activeRefreshScope=scope;activeRefreshForce=force;activeRefreshRetry=retryUrl;activeRefreshSignature=signature;loading=channels.isEmpty()&&rejected.isEmpty();logoFailed.clear();
  final long refreshStarted=android.os.SystemClock.elapsedRealtime();final boolean havePublishedLibrary=!configChanged&&publishedCustomUrls!=null&&publishedPublicSources!=null&&!channels.isEmpty();
  refreshPhase=managementOnly?"Applying imported channel edits…":force?"Starting "+scopeLabel(scope).toLowerCase(Locale.ROOT)+" playlist refresh…":"Loading saved channels…";pendingPlaylists.clear();pendingPlaylists.addAll(selectedUrls);playlistTotal=selectedUrls.size();playlistDone=0;if(loading)latestStatus="Loading saved channels…";updateRefreshUi();
  // Do not compete with guide downloads or start another health check during refresh.
  handler.removeCallbacks(autoScanTask);handler.removeCallbacks(autoGuideTask);handler.removeCallbacks(guideRefresh);
  if(guideLoading&&!guideManual&&activeGuidePool!=null&&guideLocalGeneration!=guideGeneration){++guideGeneration;activeGuidePool.shutdownNow();activeGuidePool=null;guideLoading=false;guideDeferred=true;}
  playlistRefreshBusy=true;
  new Thread(()->{
   ArrayList<String> errs=new ArrayList<>();Map<String,SourceResult> sourceResults=new LinkedHashMap<>();boolean published=false;List<List<Playlist.Channel>> result=null;
   try{
    if(!force||configChanged||!havePublishedLibrary||managementRequested){
     List<List<Playlist.Channel>> cached=readLibrary(signature);
     if(usableLibrary(cached)){
      final PreparedLibrary ready=prepareLibrary(cached);runOnUiThread(()->{if(!destroyed&&customSnapshot.equals(activeCustomUrls())&&en.equals(enabled())&&publishPreparedLibrary(ready,false)){publishedCustomUrls=new ArrayList<>(customSnapshot);publishedPublicSources=new HashSet<>(en);}});published=true;
     }else{
      // One-time migration from the previous raw M3U cache without waiting for the network.
      ArrayList<Playlist.Channel> raw=new ArrayList<>();Set<String> cachedCoverage=new HashSet<>();long oldest=System.currentTimeMillis();boolean allFresh=!urls.isEmpty();
      for(String url:urls){if(BUILTIN_UHD.equals(url)){List<Playlist.Channel> rows=builtinUhdRows();annotatePlaylistSource(rows,url,customSourceUrls,en);raw.addAll(rows);cachedCoverage.add(url);continue;}File f=playlistFile(url);if(!f.exists()){allFresh=false;continue;}try{List<Playlist.Channel> rows=parsePlaylistSource(url,read(f));if(rows.isEmpty()){allFresh=false;continue;}annotatePlaylistSource(rows,url,customSourceUrls,en);raw.addAll(rows);cachedCoverage.add(url);oldest=Math.min(oldest,f.lastModified());if(System.currentTimeMillis()-f.lastModified()>=LIBRARY_TTL)allFresh=false;}catch(Exception e){allFresh=false;}}
      if(!raw.isEmpty()){cached=processLibrary(raw,false);if(usableLibrary(cached)){boolean saved=saveLibrary(signature,cached);if(saved){SharedPreferences.Editor edit=prefs.edit().putStringSet(coverageKey,cachedCoverage);if(allFresh)edit.putLong(attemptKey,oldest);edit.apply();}final PreparedLibrary ready=prepareLibrary(cached);runOnUiThread(()->{if(!destroyed&&customSnapshot.equals(activeCustomUrls())&&en.equals(enabled())&&publishPreparedLibrary(ready,false)){publishedCustomUrls=new ArrayList<>(customSnapshot);publishedPublicSources=new HashSet<>(en);}});published=true;}}
     }
     long last=prefs.getLong(attemptKey,0L),now=System.currentTimeMillis();
     if(managementOnly&&published)return;
     if(!force&&published&&last>0&&now>=last&&now-last<LIBRARY_TTL&&hasPlaylistDiagnostics(urls))return;
    }
    // Do not retry broken sources on every launch. Manual refresh always bypasses the interval.
    postRefreshPhase(scopeLabel(scope)+" • 0 / "+selectedUrls.size()+" playlists");
    if(urls.isEmpty()){result=Arrays.asList(new ArrayList<Playlist.Channel>(),new ArrayList<Playlist.Channel>());saveLibrary(signature,result);return;}
    ArrayList<Playlist.Channel> all=new ArrayList<>();Set<String> coverage=new HashSet<>();
    android.app.ActivityManager am=(android.app.ActivityManager)getSystemService(ACTIVITY_SERVICE);final int workers=Build.VERSION.SDK_INT<=25?2:am!=null&&(am.isLowRamDevice()||am.getMemoryClass()<=192)?3:5;ExecutorService downloads=Executors.newFixedThreadPool(Math.max(1,Math.min(workers,urls.size())));
    CompletionService<Map.Entry<String,SourceResult>> completion=new ExecutorCompletionService<>(downloads);Map<String,Future<Map.Entry<String,SourceResult>>> jobs=new LinkedHashMap<>();final long deadline=android.os.SystemClock.elapsedRealtime()+18000L*Math.max(1,(urls.size()+workers-1)/workers);
    try{
     for(String url:urls)jobs.put(url,completion.submit(()->{
      SourceResult loaded;try{loaded=loadPlaylistSource(url,force,selectedUrls.contains(url)?null:"__cache_only__");}catch(Exception e){loaded=cachedSource(url,playlistError(e));}
      return new AbstractMap.SimpleImmutableEntry<>(url,loaded);
     }));
     while(sourceResults.size()<urls.size()){
      long remaining=deadline-android.os.SystemClock.elapsedRealtime();if(remaining<=0)break;
      Future<Map.Entry<String,SourceResult>> next=completion.poll(remaining,TimeUnit.MILLISECONDS);if(next==null)break;
      Map.Entry<String,SourceResult> entry=next.get();String url=entry.getKey();SourceResult loaded=entry.getValue();sourceResults.put(url,loaded);if(selectedUrls.contains(url))publishPlaylistProgress(url,loaded,customSnapshot,en);
     }
     for(String url:urls){SourceResult loaded=sourceResults.get(url);if(loaded==null){jobs.get(url).cancel(true);loaded=cachedSource(url,"Playlist refresh deadline exceeded");sourceResults.put(url,loaded);if(selectedUrls.contains(url))publishPlaylistProgress(url,loaded,customSnapshot,en);}if(loaded.failed)errs.add(sourceLabel(url)+": "+loaded.summary);List<Playlist.Channel> rows=loaded.rows;if(!rows.isEmpty()){annotatePlaylistSource(rows,url,customSourceUrls,en);coverage.add(url);all.addAll(rows);}}
    }finally{downloads.shutdownNow();jobs.clear();}
    postRefreshPhase("Combining and deduplicating channels…");
    boolean unchanged=!sourceResults.isEmpty()&&sourceResults.size()==urls.size();
    for(SourceResult source:sourceResults.values())if(source.failed||!source.unchanged){unchanged=false;break;}
    Set<String> priorCoverage=new HashSet<>(prefs.getStringSet(coverageKey,Collections.emptySet()));
    // If every source is confirmed identical, keep the already published merged cache.
    boolean durable=true;for(SourceResult source:sourceResults.values())if(!source.cacheSaved){durable=false;break;}long rawRevision=durable?prefs.getLong("playlistRawRevision",0):-2;String revisionKey="libraryRawRevision."+signature;
    if(unchanged&&(published||havePublishedLibrary)&&!configChanged&&coverage.equals(priorCoverage)&&durable&&rawRevision>=0&&prefs.getLong(revisionKey,-1)==rawRevision){result=null;android.util.Log.i("ToadTVPerf","Playlist content unchanged; skipped full merge");}
    else result=processLibrary(all,scope==Playlist.SCOPE_ALL&&retryUrl==null);
    // Preserve a usable snapshot when some sources fail rather than replacing it with an incomplete library.
    Set<String> previousCoverage=new HashSet<>(prefs.getStringSet(coverageKey,Collections.emptySet()));
    if(result==null&&unchanged){/* Existing snapshot already represents these playlists. */}
    else if(retryUrl==null&&!coverage.containsAll(previousCoverage)){if(published)result=null;else{List<List<Playlist.Channel>> prior=readLibrary(signature);if(usableLibrary(prior))result=prior;else if(usableLibrary(result)&&saveLibrary(signature,result))prefs.edit().putStringSet(coverageKey,coverage).apply();}}
    else if((retryUrl==null||coverage.containsAll(previousCoverage))&&usableLibrary(result)&&saveLibrary(signature,result))prefs.edit().putStringSet(coverageKey,coverage).putLong(revisionKey,rawRevision).apply();else if(retryUrl!=null&&!coverage.containsAll(previousCoverage)){List<List<Playlist.Channel>> prior=readLibrary(signature);if(usableLibrary(prior))result=prior;}
    if(scope==Playlist.SCOPE_ALL&&retryUrl==null)prefs.edit().putLong(attemptKey,System.currentTimeMillis()).apply();
   }catch(Exception e){android.util.Log.e("ToadTV","Library refresh failed",e);synchronized(errs){errs.add("Library refresh failed");}}
   finally{
    PreparedLibrary prepared=null;try{if(result==null&&configChanged)result=readLibrary(signature);if(result!=null)prepared=prepareLibrary(result);}catch(RuntimeException e){android.util.Log.e("ToadTV","Library preparation failed",e);errs.add("Library refresh failed");}final PreparedLibrary ready=prepared;final ArrayList<String> errors; synchronized(errs){errors=new ArrayList<>(new LinkedHashSet<>(errs));}int checks=0,failuresCount=0;for(Map.Entry<String,SourceResult> source:sourceResults.entrySet())if(selectedUrls.contains(source.getKey())){checks++;if(source.getValue().failed)failuresCount++;}final int checkedSources=checks;final int failedSources=failuresCount;sourceResults.clear();
    runOnUiThread(()->{if(destroyed)return;loading=false;refreshRunning=false;playlistRefreshBusy=false;refreshPhase="";pendingPlaylists.clear();playlistTotal=0;playlistDone=0;if(!customSnapshot.equals(activeCustomUrls())||!en.equals(enabled())){refreshQueued=false;queuedRetry=null;queuedRefreshScope=0;refresh(true);return;}failures=errors;if(checkedSources==0&&failures.isEmpty())for(String url:urls)if(prefs.getBoolean(playlistResultKey(url)+".failed",false))failures.add(sourceLabel(url)+": "+playlistStatus(url));boolean customChanged=(publishedCustomUrls!=null&&!publishedCustomUrls.equals(customSnapshot))||(publishedPublicSources!=null&&!publishedPublicSources.equals(en));boolean applied=ready!=null&&publishPreparedLibrary(ready,urls.isEmpty()||customChanged);if(applied){publishedCustomUrls=new ArrayList<>(customSnapshot);publishedPublicSources=new HashSet<>(en);}else refreshGeoUi();
     if((force||managementRequested)&&!playing&&!browsingCategories&&list!=null)requestManualListRefresh();
     int checked=checkedSources;int failedCount=failedSources;long seconds=(android.os.SystemClock.elapsedRealtime()-refreshStarted)/1000;lastRefreshResult=checked==0&&errors.isEmpty()?"Saved channels loaded":errors.contains("Library refresh failed")?"Refresh incomplete • saved channels retained":"Last "+scopeLabel(scope).toLowerCase(Locale.ROOT)+" refresh: "+checked+" playlists • "+failedCount+" failed • "+seconds+"s";if(checked>0){SharedPreferences.Editor timestamps=prefs.edit();long finished=System.currentTimeMillis();for(int group:new int[]{Playlist.SCOPE_BUILTIN,Playlist.SCOPE_CUSTOM})if((scope&group)!=0){lastScopedRefresh.put(group,lastRefreshResult);timestamps.putLong("lastPlaylistRefresh."+group,finished);}if(scope==Playlist.SCOPE_ALL&&retryUrl==null)timestamps.putLong("lastPlaylistRefresh",finished);timestamps.apply();}updateRefreshUi();if(force)Toast.makeText(this,lastRefreshResult,Toast.LENGTH_LONG).show();android.util.Log.i("ToadTVPerf",lastRefreshResult);
     if(refreshQueued){refreshQueued=false;String next=queuedRetry;int nextScope=queuedRefreshScope==0?Playlist.SCOPE_ALL:queuedRefreshScope;queuedRetry=null;queuedRefreshScope=0;refresh(true,next,nextScope);return;}
     if(managementReloadPending){refresh(false);return;}
     if(channels.isEmpty()&&rejected.isEmpty())updateStatus("No channels loaded. Check connection and playlist sources.");
     else if(playing)latestStatus=channels.size()+" channels";
     if(applied||geoPending==0)deferScan(scope);guideDeferred=true;scheduleBackgroundJobs();if(scanPlan!=null&&!categoryBackgroundPaused){handler.removeCallbacks(scanPlan);handler.postDelayed(scanPlan,100);}
    });
   }
  }).start();
 }
 static final String DEFAULT_GUIDE=Guide.DEFAULT_URL;
 String guideStatus="Not loaded"; TextView playerGuide;final Map<String,String> guideFeedStatus=new LinkedHashMap<>();
 final Map<Playlist.Channel,String> guideMatches=new IdentityHashMap<>();
 String guideFor(Playlist.Channel c){if(guideMatches.containsKey(c))return guideMatches.get(c);String value=lookupGuide(c);if(guideMatches.size()>=4096)guideMatches.clear();guideMatches.put(c,value);return value;}
 String lookupGuide(Playlist.Channel c){if(Playlist.limitedLocalFeed(c))return "Local news stream • Network programming not available";String v=guide.get(Guide.key(c.id.split("@",2)[0]));if(v==null)v=guide.get(Guide.matchKey(c.id.split("@",2)[0]));if(v==null)v=guide.get(Guide.matchKey(c.name.replaceAll("\\([^)]*\\b[0-9]{3,4}[pi]\\b[^)]*\\)","").trim()));if(v==null)v=guide.get(Guide.key(GeoAvailability.clean(c.name).replaceAll("(?i)\\b(?:ABC|CBS|FOX|NBC)\\s+","").replaceAll("\\([^)]*\\)","").trim()));if(v==null)v=guide.get(Guide.key(c.name));return v;}
 void updatePlayerGuide(){if(playing&&current!=null&&playerGuide!=null){String v=guideFor(current);playerGuide.setText(v==null?"Guide: "+guideStatus:v);}}
 final Runnable guideRefresh=()->loadGuide();
 ExecutorService activeGuidePool;boolean guideManual=false;boolean guideDeferred=false,scanDeferred=false;volatile boolean categoryBackgroundPaused=false;
 volatile int guideGeneration=0,guideLocalGeneration=-1;long guideLastFinished=0;String guideActiveUrl="";
 void perfPhase(String phase){Runtime runtime=Runtime.getRuntime();android.util.Log.i("ToadTVPerf",phase+" heapMiB="+((runtime.totalMemory()-runtime.freeMemory())/1048576)+" maxMiB="+(runtime.maxMemory()/1048576)+" scanPending="+geoPending+" guideLoading="+guideLoading);}
 final Runnable autoScanTask=()->{if(destroyed||healthPaused||categoryBackgroundPaused||refreshRunning||geoPending>0||scanPlan!=null)return;if(queuedAuditScope!=0){int scope=queuedAuditScope;queuedAuditScope=0;scanGeoChannels(true,scope);}else if(scanDeferred){int scope=deferredScanScope==0?Playlist.SCOPE_ALL:deferredScanScope;scanGeoChannels(false,scope);}};
 final Runnable autoGuideTask=()->{if(!destroyed&&!healthPaused&&!playlistRefreshBusy&&!categoryBackgroundPaused&&guideDeferred)loadGuide(false);};
 void scheduleBackgroundJobs(){if(destroyed||healthPaused||categoryBackgroundPaused)return;handler.removeCallbacks(autoScanTask);handler.removeCallbacks(autoGuideTask);if(scanDeferred||queuedAuditScope!=0)handler.postDelayed(autoScanTask,queuedAuditScope!=0?200:5000);if(guideDeferred)handler.postDelayed(autoGuideTask,20000);}
 void pauseCategoryBackground(){
  categoryBackgroundPaused=true;if(scanPlan!=null)handler.removeCallbacks(scanPlan);handler.removeCallbacks(autoScanTask);handler.removeCallbacks(autoGuideTask);handler.removeCallbacks(drainScanResults);handler.removeCallbacks(guideRefresh);
  if(guideLoading&&!guideManual&&activeGuidePool!=null&&guideLocalGeneration!=guideGeneration){++guideGeneration;activeGuidePool.shutdownNow();activeGuidePool=null;guideLoading=false;guideDeferred=true;setGuideStatus(guide.isEmpty()?"Deferred while browsing":"Using previously loaded guide");}
  else if(!guideLoading)guideDeferred=true;
  updateScanKeepAwake();
 }
 void resumeCategoryBackground(){
  categoryBackgroundPaused=false;updateScanKeepAwake();if(scanPlan!=null){handler.removeCallbacks(scanPlan);handler.postDelayed(scanPlan,350);}if(geoPending>0){handler.removeCallbacks(drainScanResults);handler.postDelayed(drainScanResults,1200);}
  scheduleBackgroundJobs();
 }
 TextView guideSettingStatus;
 void setGuideStatus(String value){guideStatus=value;updatePlayerGuide();if(guideSettingStatus!=null)guideSettingStatus.setText(value);}
 void showGuideDetails(){
  StringBuilder details=new StringBuilder();String[] feeds=Guide.feeds(prefs.getString("epg",DEFAULT_GUIDE));String[] names=Guide.feedNames(feeds);
  for(int i=0;i<feeds.length;i++){if(details.length()>0)details.append("\n\n");String name=names[i];details.append(name).append(" • ").append(guideFeedStatus.getOrDefault(name,"Not checked yet")).append("\n").append("Custom".equals(name)?Playlist.redact(feeds[i]):feeds[i]);}
  new AlertDialog.Builder(this).setTitle("Program guide sources").setMessage(details.toString()).setPositiveButton("OK",null).show();
 }
 void loadGuide(){loadGuide(false);}
 void loadGuide(boolean force){
  if(destroyed)return;if(!force&&(playlistRefreshBusy||categoryBackgroundPaused||healthPaused)){guideDeferred=true;return;}guideDeferred=false;String configured=prefs.getString("epg",DEFAULT_GUIDE);final String url=configured.isEmpty()?DEFAULT_GUIDE:configured;
  if(guideLoading&&url.equals(guideActiveUrl))return;
  if(!force&&url.equals(guideActiveUrl)&&guideLastFinished>0&&android.os.SystemClock.elapsedRealtime()-guideLastFinished<900000L){handler.removeCallbacks(guideRefresh);handler.postDelayed(guideRefresh,900000L-(android.os.SystemClock.elapsedRealtime()-guideLastFinished));return;}
  handler.removeCallbacks(guideRefresh);if(activeGuidePool!=null)activeGuidePool.shutdownNow();guideActiveUrl=url;final int generation=++guideGeneration;guideLoading=true;guideManual=force;perfPhase("guide-start"); 
  final String[] feeds=Guide.feeds(url);
  final String[] names=Guide.feedNames(feeds);
  guideFeedStatus.clear();for(String name:names)guideFeedStatus.put(name,"Queued");guideFeedStatus.put(names[0],"Loading…");setGuideStatus("Loading "+names[0]+" (0/"+feeds.length+")");
  final ExecutorService pool=Executors.newSingleThreadExecutor();activeGuidePool=pool;final CompletionService<Map.Entry<Integer,Map<String,String>>> completion=new ExecutorCompletionService<>(pool);
  final long now=System.currentTimeMillis();
  for(int i=0;i<feeds.length;i++){final int n=i;completion.submit(()->{try{
   android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND);
   Map<String,String> data;
   if(Guide.LOCAL_URL.equals(feeds[n])){
    if(generation!=guideGeneration||Thread.currentThread().isInterrupted())throw new java.io.InterruptedIOException("Guide canceled");
    guideLocalGeneration=generation;
    data=Guide.loadLocal(new File(getCacheDir(),"local-guide-v1.xml.gz"),(phase,bytes,total)->{
     String message=phase+" • "+String.format(Locale.US,"%.1f",bytes/1000000.0)+" MB"+(total>0?" / "+String.format(Locale.US,"%.1f",total/1000000.0)+" MB":"");
     runOnUiThread(()->{if(destroyed||generation!=guideGeneration||!guideLoading)return;guideFeedStatus.put(names[n],message);setGuideStatus("Local ("+n+"/"+feeds.length+") • "+message);});
    });
   }else data=Guide.download(feeds[n],System.currentTimeMillis(),feeds.length==1?100:45);
   return new AbstractMap.SimpleImmutableEntry<>(n,data);
  }catch(Exception e){android.util.Log.w("ToadTV","Guide "+names[n]+" failed",e);return new AbstractMap.SimpleImmutableEntry<Integer,Map<String,String>>(n,Collections.singletonMap("",e.getMessage()==null?e.getClass().getSimpleName():e.getMessage()));}});}
  new Thread(()->{
   Map<String,String> entries=new HashMap<>();ArrayList<String> errors=new ArrayList<>();int done=0;final long deadline=android.os.SystemClock.elapsedRealtime()+Guide.refreshBudgetSeconds(feeds)*1000L;
   try{while(done<feeds.length&&generation==guideGeneration&&!Thread.currentThread().isInterrupted()){long remaining=deadline-android.os.SystemClock.elapsedRealtime();if(remaining<=0){errors.add("Remaining feeds timed out");break;}Future<Map.Entry<Integer,Map<String,String>>> f=completion.poll(Math.min(1000,remaining),TimeUnit.MILLISECONDS);if(f==null)continue;Map.Entry<Integer,Map<String,String>> result=f.get();done++;Map<String,String> data=result.getValue();final String name=names[result.getKey()];final String outcome;if(data.containsKey("")){outcome="Failed: "+data.get("");errors.add(name+": "+data.get(""));}else if(data.isEmpty()){outcome="No current entries";errors.add(name+": no current entries");}else{outcome="Loaded • "+data.size()+" entries";entries.putAll(data);}
    final Map<String,String> partial=new HashMap<>(entries);final int progress=done;runOnUiThread(()->{if(destroyed||generation!=guideGeneration)return;guideFeedStatus.put(name,outcome);if(progress<names.length&&"Queued".equals(guideFeedStatus.get(names[progress])))guideFeedStatus.put(names[progress],"Loading…");guide=partial;guideMatches.clear();rowDetails.clear();if(progress>=names.length||!Guide.LOCAL_URL.equals(feeds[progress])||guideLocalGeneration!=generation)setGuideStatus((progress<names.length?"Loading "+names[progress]:"Finishing guides")+" ("+progress+"/"+feeds.length+") • "+partial.size()+" entries");refreshGeoUi();});
   }}catch(Exception e){errors.add(e.getClass().getSimpleName());}finally{pool.shutdownNow();}
   if(generation!=guideGeneration||Thread.currentThread().isInterrupted())return;
   final Map<String,String> ready=new HashMap<>(entries);final String issues=android.text.TextUtils.join("; ",errors);
   runOnUiThread(()->{if(destroyed||generation!=guideGeneration)return;guideLoading=false;guideLocalGeneration=-1;activeGuidePool=null;guideLastFinished=android.os.SystemClock.elapsedRealtime();for(String name:names){String state=guideFeedStatus.get(name);if(state==null||(!state.startsWith("Loaded")&&!state.startsWith("Failed")&&!state.equals("No current entries")))guideFeedStatus.put(name,"Failed: refresh ended before completion");}guide=ready;perfPhase("guide-finished");guideMatches.clear();rowDetails.clear();int matched=ready.size();setGuideStatus(ready.isEmpty()?"Unavailable: "+(issues.isEmpty()?"No current entries":issues):matched+" guide entries"+(issues.isEmpty()?"":" • Partial: "+issues));refreshGeoUi();handler.postDelayed(guideRefresh,900000L);});
  }).start();
 }


 void start(Playlist.Channel c){if(Playlist.ADULTS.equals(c.category)&&!adultsUnlocked){adultPin(()->start(c));return;}healthPlaybackActive=true;fullscreen=false;current=c;attempt=0;recoveryAttempts=0;reconnections=0;sourceSwitches=0;recoveryHeight=0;qualityHeight=prefs.getInt("qualityHeight",0);if(stability("health")||stability("uhd")){int best=Integer.MIN_VALUE;for(int i=0;i<c.urls.size();i++){String u=c.urls.get(i);int score=sourceScore(u,qualityHeight);if(score>best){best=score;attempt=i;}}}playing=true;resumePlayback=false;muted=false;captions=prefs.getBoolean("captions",true);qualityHeight=prefs.getInt("qualityHeight",0);playerScreen();if(prefs.getBoolean("autoFullscreen",false))setFullscreen(true);tryStream();}
 LinearLayout playerPanel(){LinearLayout panel=new LinearLayout(this);panel.setOrientation(1);panel.setPadding(dp(10),dp(6),dp(10),dp(6));panel.setBackgroundColor(0xdf0b1521);return panel;}
 void playerScreen(){
  root=column();setContentView(root);playerFrame=new FrameLayout(this);playerFrame.setBackgroundColor(0xff000000);root.addView(playerFrame,new LinearLayout.LayoutParams(-1,0,1));
  video=new PlayerView(this);video.setUseController(false);video.setKeepScreenOn(true);video.setOnClickListener(v->{if(fullscreen){if(overlayVisible)hidePlayerOverlay();else showPlayerOverlay(true);}else setFullscreen(true);});video.setFocusable(true);
  playerFrame.addView(video,new FrameLayout.LayoutParams(-1,-1));
  playerTop=playerPanel();LinearLayout header=row();ImageView mark=new ImageView(this);mark.setImageResource(R.drawable.toad_mark);header.addView(mark,new LinearLayout.LayoutParams(dp(35),dp(35)));playerTitle=heading(displayName(current),19);playerTitle.setMaxLines(2);header.addView(playerTitle,new LinearLayout.LayoutParams(0,-2,1));playerTop.addView(header);
  playerStatus=secondary("Connecting…",13);playerTop.addView(playerStatus);playerGuide=secondary("",12);playerTop.addView(playerGuide);updatePlayerGuide();
  playerFrame.addView(playerTop,new FrameLayout.LayoutParams(-1,-2,Gravity.TOP));
  playerBottom=playerPanel();LinearLayout controls=row();Button back=button("Channels",v->stopToHome());addButton(controls,back);playButton=button("Play / pause",v->{if(engine==null){if(attempt<0)attempt=0;tryStream();}else if(engine.getPlayWhenReady())engine.pause();else engine.play();showPlayerOverlay(false);});addButton(controls,playButton);
  fullscreenButton=button("Fullscreen",v->setFullscreen(!fullscreen));addButton(controls,fullscreenButton);favoriteButton=button("Favorite",v->{toggleFav(current);updatePlayerButtons();showPlayerOverlay(false);});addButton(controls,favoriteButton);playerBottom.addView(controls);
  LinearLayout extras=row();sourceButton=button("Source",v->chooseSource());addButton(extras,sourceButton);qualityButton=button("Quality",v->chooseQuality());addButton(extras,qualityButton);muteButton=button("Mute",v->{muted=!muted;if(engine!=null)engine.setVolume(muted?0f:1f);updatePlayerButtons();showPlayerOverlay(false);});addButton(extras,muteButton);captionsButton=button("CC",v->{captions=!captions;prefs.edit().putBoolean("captions",captions).apply();applyCaptions();updatePlayerButtons();showPlayerOverlay(false);});addButton(extras,captionsButton);addButton(extras,button("Info",v->info()));playerBottom.addView(extras);
  playerBottom.addView(secondary("Select / Up: show controls   •   Back: hide controls / channels   •   Menu: fullscreen",11));
  playerFrame.addView(playerBottom,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM));overlayVisible=true;updatePlayerButtons();back.requestFocus();
 }
 void updatePlayerButtons(){if(playButton==null||current==null)return;playButton.setText(engine!=null&&engine.getPlayWhenReady()?"Pause":"Play");favoriteButton.setText(favoriteChannel(current)?"★ Saved":"☆ Favorite");sourceButton.setText("Source "+(Math.max(0,attempt)+1)+"/"+current.urls.size());qualityButton.setText(qualityHeight==0?"Auto":qualityHeight+"p");muteButton.setText(muted?"Unmute":"Mute");captionsButton.setText(captions?"CC on":"CC off");fullscreenButton.setText(fullscreen?"Exit full":"Fullscreen");}
 void applyCaptions(){if(engine!=null)engine.setTrackSelectionParameters(engine.getTrackSelectionParameters().buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_TEXT,!captions).build());}
 String streamOriginLabel(Playlist.Channel c,String url){Set<String> keys=c.streamOrigins.get(url);LinkedHashSet<String> labels=new LinkedHashSet<>();if(keys!=null)for(String key:keys){if(key.startsWith("builtin:")){try{int index=Integer.parseInt(key.substring(8));if(index>=0&&index<SOURCE_NAMES.length)labels.add(SOURCE_NAMES[index]);}catch(NumberFormatException ignored){}}else if(isCustomCategory(key))labels.add(categoryTitle(key));}return labels.isEmpty()?"Playlist unknown":android.text.TextUtils.join(" • ",labels);}
 String streamResolutionLabel(String url){String key=healthKey(url);GeoAvailability.Quality a=playedFormats.get(key),b=manifestFormats.get(key);if(a!=null&&(b==null||a.height>=b.height))return formatText(a)+" (observed)";if(b!=null&&b.height>0)return formatText(b)+" (manifest)";int h=sourceHeight(url);return h>0?h+"p (advertised, unverified)":"Resolution unknown";}
 String streamAvailabilityLabel(String url){GeoAvailability.State state=geoStates.get(url);String status=state==GeoAvailability.State.AVAILABLE?"Reachable":state==null||state==GeoAvailability.State.UNKNOWN?"Not confirmed":state==GeoAvailability.State.RESTRICTED?"Region restricted":"Unavailable";if(cooldowns.getOrDefault(url,0L)>System.currentTimeMillis())status+=" • Cooling down";if(current!=null&&Playlist.localCategory(current.category)&&!Playlist.limitedLocalFeed(current))status+=" • Broadcast content unverified";return status;}
 void chooseSource(){
  if(current==null||current.urls.isEmpty())return;handler.removeCallbacks(hideOverlay);final Playlist.Channel channel=current;final int original=attempt;
  Dialog dialog=new Dialog(this,R.style.ToadTheme);LinearLayout panel=column();dialog.setContentView(panel);
  LinearLayout header=row();header.addView(heading("Stream sources",24),new LinearLayout.LayoutParams(0,-2,1));header.addView(button("Close",v->dialog.dismiss()));panel.addView(header);
  panel.addView(secondary(displayName(channel)+" • "+channel.urls.size()+" sources • Select to switch",14));
  ListView options=new ListView(this);options.setFocusable(true);options.setItemsCanFocus(false);options.setDivider(new android.graphics.drawable.ColorDrawable(BG));options.setDividerHeight(dp(6));options.setSelector(tileBackground(0x224dba67,ACCENT));options.setDrawSelectorOnTop(true);panel.addView(options,new LinearLayout.LayoutParams(-1,0,1));
  options.setAdapter(new BaseAdapter(){
   public int getCount(){return channel.urls.size();}public Object getItem(int pos){return channel.urls.get(pos);}public long getItemId(int pos){return pos;}
   public View getView(int pos,View reusable,ViewGroup parent){LinearLayout item;TextView name,detail,health;if(reusable==null){item=new LinearLayout(MainActivity.this);item.setOrientation(LinearLayout.VERTICAL);item.setPadding(dp(12),dp(8),dp(12),dp(8));item.setLayoutParams(new AbsListView.LayoutParams(-1,-2));name=heading("",17);detail=text("",14);health=secondary("",13);item.addView(name);item.addView(detail);item.addView(health);item.setTag(new TextView[]{name,detail,health});}else{item=(LinearLayout)reusable;TextView[] rows=(TextView[])item.getTag();name=rows[0];detail=rows[1];health=rows[2];}
    String url=channel.urls.get(pos);String host=Uri.parse(url).getHost();boolean selected=pos==original;item.setBackground(tileBackground(CARD,selected?ACCENT:BORDER));name.setText("Source "+(pos+1)+" • "+streamOriginLabel(channel,url)+(selected?" • Current":""));detail.setText(streamResolutionLabel(url)+(host==null||host.isEmpty()?"":" • "+host));health.setText(streamAvailabilityLabel(url));health.setTextColor(GeoAvailability.unavailable(geoStates.get(url))?0xffffa3a3:geoStates.get(url)==GeoAvailability.State.AVAILABLE?ACCENT:MUTED);return item;}
  });
  options.setOnItemClickListener((p,v,pos,id)->{if(current!=channel||pos<0||pos>=channel.urls.size()){dialog.dismiss();return;}attempt=pos;recoveryAttempts=0;recoveryHeight=0;dialog.dismiss();tryStream();});
  dialog.setOnDismissListener(d->showPlayerOverlay(false));dialog.show();Window w=dialog.getWindow();if(w!=null){w.setLayout(-1,-1);w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(BG));}options.requestFocus();options.setSelection(Math.max(0,Math.min(original,channel.urls.size()-1)));
 }

 void showPlayerOverlay(boolean focus){if(!playing||playerTop==null)return;overlayVisible=true;playerTop.setVisibility(View.VISIBLE);playerBottom.setVisibility(View.VISIBLE);handler.removeCallbacks(hideOverlay);if(focus&&playButton!=null)playButton.requestFocus();if(fullscreen)handler.postDelayed(hideOverlay,5500);}
 void hidePlayerOverlay(){if(!playing||!fullscreen||playerTop==null||playerBottom==null)return;handler.removeCallbacks(hideOverlay);overlayVisible=false;if(video!=null)video.requestFocus();playerTop.setVisibility(View.GONE);playerBottom.setVisibility(View.GONE);}
 void applyFullscreenSystemUi(){
  if(fullscreen)getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
 }
 void setFullscreen(boolean enable){
  if(!playing||video==null||fullscreen==enable)return;
  if(enable)previousSystemUi=getWindow().getDecorView().getSystemUiVisibility();fullscreen=enable;
  root.setPadding(enable?0:dp(16),enable?0:dp(10),enable?0:dp(16),enable?0:dp(10));root.setBackgroundColor(enable?0xff000000:BG);
  if(enable){applyFullscreenSystemUi();showPlayerOverlay(true);}else{handler.removeCallbacks(hideOverlay);getWindow().getDecorView().setSystemUiVisibility(previousSystemUi);showPlayerOverlay(false);fullscreenButton.requestFocus();}updatePlayerButtons();
 }
 // Handle Back on release so a hold can be distinguished without exiting first.
 boolean categoryBackDown=false,categoryBackHeld=false;long categoryBackDownTime=0;ListView categoryBackView;
 static final long CATEGORY_BACK_HOLD_MS=500L;
 boolean categoryBackActive(){return !destroyed&&!playing&&!fullscreen&&!browsingCategories&&list!=null&&search!=null&&(settingsDialog==null||!settingsDialog.isShowing());}
 final Runnable categoryBackHold=()->{if(categoryBackDown&&categoryBackActive()&&categoryBackView==list&&hasWindowFocus()){categoryBackHeld=true;focusChannelSearch();}};
 void cancelCategoryBack(){handler.removeCallbacks(categoryBackHold);categoryBackDown=false;categoryBackHeld=false;categoryBackDownTime=0;categoryBackView=null;}
 void focusChannelSearch(){if(!categoryBackActive())return;search.requestFocus();android.view.inputmethod.InputMethodManager ime=(android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);if(ime!=null&&root!=null)ime.hideSoftInputFromWindow(root.getWindowToken(),0);}
 boolean handleCategoryBack(KeyEvent event){
  if(event.getAction()==KeyEvent.ACTION_DOWN){
   if(categoryBackDown)return true;
   if(!categoryBackActive())return false;
   if(event.getRepeatCount()!=0)return true;
   categoryBackDown=true;categoryBackHeld=false;categoryBackDownTime=event.getDownTime();categoryBackView=list;
   handler.postDelayed(categoryBackHold,CATEGORY_BACK_HOLD_MS);return true;
  }
  if(event.getAction()==KeyEvent.ACTION_UP&&categoryBackDown){
   boolean valid=categoryBackActive()&&categoryBackView==list&&!event.isCanceled()&&hasWindowFocus();
   boolean held=categoryBackHeld||event.getEventTime()-categoryBackDownTime>=CATEGORY_BACK_HOLD_MS;
   boolean alreadyFocused=categoryBackHeld;cancelCategoryBack();
   if(valid){if(held){if(!alreadyFocused)focusChannelSearch();}else{android.util.Log.i("ToadTVPerf","Back release dispatch delay "+(android.os.SystemClock.uptimeMillis()-event.getEventTime())+" ms");home();}}
   return true;
  }
  return false;
 }
 @Override public boolean dispatchKeyEvent(KeyEvent event){
  int key=event.getKeyCode();
  if(key==KeyEvent.KEYCODE_BACK&&handleCategoryBack(event))return true;
  // Consume the complete Back gesture while playing. Freeze auto-hide until release
  // so a press begun with controls visible cannot accidentally leave playback.
  if(playing&&key==KeyEvent.KEYCODE_BACK){handler.removeCallbacks(hideOverlay);if(event.getAction()==KeyEvent.ACTION_UP){if(!event.isCanceled())onBackPressed();else if(fullscreen&&overlayVisible)handler.postDelayed(hideOverlay,5500);}return true;}
  if(!playing&&!browsingCategories&&event.getAction()==KeyEvent.ACTION_DOWN&&(key==KeyEvent.KEYCODE_DPAD_UP||key==KeyEvent.KEYCODE_DPAD_DOWN||key==KeyEvent.KEYCODE_PAGE_UP||key==KeyEvent.KEYCODE_PAGE_DOWN))noteListInput();
  if(!playing&&!browsingCategories&&search!=null&&list!=null&&key==KeyEvent.KEYCODE_DPAD_UP&&event.getAction()==KeyEvent.ACTION_DOWN&&list.hasFocus()&&list.getSelectedItemPosition()<=0){search.requestFocus();return true;}
  if(playing&&key==KeyEvent.KEYCODE_MENU){if(event.getAction()==KeyEvent.ACTION_UP&&!event.isCanceled())setFullscreen(!fullscreen);return true;}
  if(playing&&fullscreen&&!overlayVisible&&(key==KeyEvent.KEYCODE_DPAD_CENTER||key==KeyEvent.KEYCODE_ENTER||key==KeyEvent.KEYCODE_NUMPAD_ENTER||key==KeyEvent.KEYCODE_DPAD_UP||key==KeyEvent.KEYCODE_DPAD_DOWN||key==KeyEvent.KEYCODE_DPAD_LEFT||key==KeyEvent.KEYCODE_DPAD_RIGHT)){boolean reveal=key==KeyEvent.KEYCODE_DPAD_CENTER||key==KeyEvent.KEYCODE_ENTER||key==KeyEvent.KEYCODE_NUMPAD_ENTER||key==KeyEvent.KEYCODE_DPAD_UP;if(reveal&&event.getAction()==KeyEvent.ACTION_UP&&!event.isCanceled())showPlayerOverlay(true);return true;}
  if(playing&&fullscreen&&overlayVisible&&event.getAction()==KeyEvent.ACTION_DOWN){handler.removeCallbacks(hideOverlay);handler.postDelayed(hideOverlay,5500);}
  return super.dispatchKeyEvent(event);
 }
 @Override public void onWindowFocusChanged(boolean focused){super.onWindowFocusChanged(focused);if(!focused)cancelCategoryBack();if(focused&&fullscreen)applyFullscreenSystemUi();}
 @Override public void onConfigurationChanged(android.content.res.Configuration config){super.onConfigurationChanged(config);if(browsingCategories&&categoryGrid!=null)categoryGrid.setNumColumns(categoryColumns());}
 void chooseQuality(){
  String[] names={"Auto","Up to 2160p","Up to 1080p","Up to 720p","Up to 480p","Up to 360p"};int[] heights={0,2160,1080,720,480,360};
  handler.removeCallbacks(hideOverlay);new AlertDialog.Builder(this).setTitle("Video quality (maximum)").setItems(names,(d,i)->{qualityHeight=heights[i];recoveryHeight=0;prefs.edit().putInt("qualityHeight",qualityHeight).apply();applyQuality();updatePlayerButtons();renderSettings();}).setOnDismissListener(d->showPlayerOverlay(false)).show();
 }
 void applyQuality(){if(engine==null)return;int cap=recoveryHeight==0?qualityHeight:qualityHeight==0?recoveryHeight:Math.min(qualityHeight,recoveryHeight);int width=cap==0?Integer.MAX_VALUE:cap*16/9;int height=cap==0?Integer.MAX_VALUE:cap;engine.setTrackSelectionParameters(engine.getTrackSelectionParameters().buildUpon().setMaxVideoSize(width,height).build());}
 void cancelTimeout(){if(timeoutTask!=null){handler.removeCallbacks(timeoutTask);timeoutTask=null;}}
 void armTimeout(final int gen,final ExoPlayer target){cancelTimeout();timeoutTask=()->{if(playing&&gen==playGeneration&&target==engine&&target.getPlayWhenReady()&&target.getPlaybackState()!=Player.STATE_READY){if(current!=null&&attempt>=0&&attempt<current.urls.size())playbackFailed(current.urls.get(attempt));recover("Connection or buffering timed out",false);}};handler.postDelayed(timeoutTask,45000);}
 void releaseEngine(){if(reconnectTask!=null)handler.removeCallbacks(reconnectTask);if(watchdogTask!=null)handler.removeCallbacks(watchdogTask);++playGeneration;cancelTimeout();if(video!=null)video.setPlayer(null);ExoPlayer previous=engine;engine=null;if(previous!=null)previous.release();}
 int recoveryAttempts=0,reconnections=0,sourceSwitches=0,recoveryHeight=0;
 long lastPosition=-1,lastProgress=0,stableSince=0,bufferSince=0,bufferWindow=0; int bufferEvents=0; long bufferMillis=0; boolean playedOnce=false;
 final Map<String,Long> cooldowns=new HashMap<>();
 final Map<String,Integer> reliability=new HashMap<>();
 Runnable reconnectTask,watchdogTask;
 boolean stability(String key){return prefs.getBoolean("stability."+key,true);}
 void stabilityRow(String label,String key){settingRow(label,stability(key)?"On":"Off",()->{prefs.edit().putBoolean("stability."+key,!stability(key)).apply();renderSettings();});}
 void recover(String reason,boolean permanent){
  if(!playing||destroyed||healthPaused||current==null)return;
  if(stability("reconnect")&&!permanent&&recoveryAttempts<3){
   recoveryAttempts++;reconnections++;
   if(stability("adaptive")){int lower=nextRecoveryCap();if(lower>0)recoveryHeight=lower;}
   scheduleReconnect(reason,1000L*(1L<<recoveryAttempts));return;
  }
  if(attempt>=0&&attempt<current.urls.size()){String url=current.urls.get(attempt);cooldowns.put(url,System.currentTimeMillis()+300000L);reliability.put(url,Math.max(-20,reliability.getOrDefault(url,0)-3));}
  recoveryAttempts=0;
  if(stability("failover")){
   int best=-1,score=Integer.MIN_VALUE;long now=System.currentTimeMillis();
   for(int i=0;i<current.urls.size();i++){String u=current.urls.get(i);if(i==attempt||cooldowns.getOrDefault(u,0L)>now)continue;int rank=sourceScore(u,qualityHeight);if(rank>score){best=i;score=rank;}}
   if(best>=0){attempt=best;recoveryHeight=0;sourceSwitches++;scheduleReconnect(reason,1000);return;}
  }
  if(stability("reconnect")&&!permanent){scheduleReconnect(reason,30000);return;}
  releaseEngine();playerStatus.setText(reason+" • Use Next source to retry");updatePlayerButtons();
 }
 void scheduleReconnect(String reason,long delay){releaseEngine();final int gen=playGeneration;playerStatus.setText(reason+" • Reconnecting in "+delay/1000+"s");reconnectTask=()->{if(playing&&!destroyed&&!healthPaused&&gen==playGeneration)tryStream();};handler.postDelayed(reconnectTask,delay);}
 void watch(final ExoPlayer target,final int gen){playedOnce=false;stableSince=0;bufferSince=0;bufferWindow=0;bufferEvents=0;bufferMillis=0;lastPosition=-1;lastProgress=android.os.SystemClock.elapsedRealtime();watchdogTask=new Runnable(){public void run(){if(!playing||destroyed||engine!=target||gen!=playGeneration)return;long now=android.os.SystemClock.elapsedRealtime(),pos=target.getCurrentPosition();if(!target.getPlayWhenReady()||pos!=lastPosition){lastProgress=now;lastPosition=pos;}else if(stability("watchdog")&&now-lastProgress>45000){recover("Playback stalled",false);return;}if(target.isPlaying()){if(stableSince==0)stableSince=now;if(now-stableSince>=120000){recoveryAttempts=0;bufferEvents=0;bufferMillis=0;bufferWindow=now;}}else stableSince=0;if(stability("adaptive")&&playedOnce&&target.getPlayWhenReady()&&target.getPlaybackState()==Player.STATE_BUFFERING&&bufferSince>0&&(now-bufferSince>=12000||bufferEvents>=3&&bufferMillis+now-bufferSince>=8000)){int lower=nextRecoveryCap();if(lower>0&&(recoveryHeight==0||lower<recoveryHeight)){recoveryHeight=lower;applyQuality();bufferSince=now;bufferEvents=0;bufferMillis=0;}else{recover("Repeated buffering",false);return;}}handler.postDelayed(this,2000);}};handler.postDelayed(watchdogTask,2000);}
 void tryStream(){
  if(!playing||destroyed||video==null||current==null||current.urls.isEmpty())return;
  releaseEngine();if(attempt<0)attempt=0;final int gen=playGeneration;String url=current.urls.get(attempt);playerStatus.setText("Connecting • Source "+(attempt+1)+"/"+current.urls.size());
  try{
   DefaultHttpDataSource.Factory http=new DefaultHttpDataSource.Factory().setUserAgent("ToadTV/"+appVersion()).setConnectTimeoutMs(12000).setReadTimeoutMs(18000);
   DefaultMediaSourceFactory mediaSources=new DefaultMediaSourceFactory(new DefaultDataSource.Factory(this,http));
   final ExoPlayer target=new ExoPlayer.Builder(this).setMediaSourceFactory(mediaSources).setLoadControl(stability("buffer")?new androidx.media3.exoplayer.DefaultLoadControl.Builder().setBufferDurationsMs(Build.VERSION.SDK_INT<=25?15000:30000,Build.VERSION.SDK_INT<=25?30000:60000,4000,8000).setPrioritizeTimeOverSizeThresholds(Build.VERSION.SDK_INT>25).setTargetBufferBytes((Build.VERSION.SDK_INT<=25?16:48)*1024*1024).build():new androidx.media3.exoplayer.DefaultLoadControl.Builder().build()).build();engine=target;video.setPlayer(target);
   target.setAudioAttributes(new AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(),true);target.setHandleAudioBecomingNoisy(true);
   qualityHeight=prefs.getInt("qualityHeight",0);applyQuality();applyCaptions();target.setVolume(muted?0f:1f);updatePlayerButtons();
   target.addListener(new Player.Listener(){
    boolean active(){return playing&&gen==playGeneration&&engine==target&&!destroyed;}
    void render(){if(!active())return;VideoSize size=target.getVideoSize();String dimensions=size.width>0?" • "+size.width+"×"+size.height:"";androidx.media3.common.Format fmt=target.getVideoFormat();if(fmt!=null){if(fmt.frameRate>0)dimensions+=" • "+String.format(Locale.US,"%.1f",fmt.frameRate)+" fps";if(fmt.colorInfo!=null){int tr=fmt.colorInfo.colorTransfer;if(tr==C.COLOR_TRANSFER_ST2084)dimensions+=" • HDR (PQ)";else if(tr==C.COLOR_TRANSFER_HLG)dimensions+=" • HDR (HLG)";}}String state=target.getPlaybackState()==Player.STATE_BUFFERING?"Buffering":target.isPlaying()?"Playing":target.getPlaybackState()==Player.STATE_READY?"Paused":"Connecting";playerStatus.setText(state+dimensions+" • Source "+(attempt+1)+"/"+current.urls.size());updatePlayerButtons();}
    @Override public void onPlaybackStateChanged(int state){if(!active())return;if(state==Player.STATE_ENDED){handler.post(()->{if(active()){if(target.getDuration()==androidx.media3.common.C.TIME_UNSET)playbackFailed(url);recover("Stream ended",false);}});return;}long now=android.os.SystemClock.elapsedRealtime();if(state==Player.STATE_READY){cancelTimeout();if(bufferSince>0){bufferMillis+=now-bufferSince;bufferSince=0;}}else if(state==Player.STATE_BUFFERING&&target.getPlayWhenReady()){if(playedOnce&&bufferSince==0){if(now-bufferWindow>60000){bufferWindow=now;bufferEvents=0;bufferMillis=0;}bufferEvents++;bufferSince=now;}armTimeout(gen,target);}render();}
    @Override public void onIsPlayingChanged(boolean value){if(active()&&value){boolean firstPlay=!playedOnce;playedOnce=true;recordVideoFormat(target,url);recordPlaybackGeo(url,GeoAvailability.State.AVAILABLE);if(firstPlay)reliability.put(url,Math.min(20,reliability.getOrDefault(url,0)+1));cooldowns.remove(url);}render();}
    @Override public void onPlayWhenReadyChanged(boolean ready,int reason){if(!active())return;if(!ready)cancelTimeout();else if(target.getPlaybackState()==Player.STATE_BUFFERING)armTimeout(gen,target);render();}
    @Override public void onVideoSizeChanged(VideoSize size){if(active())recordVideoFormat(target,url);render();}
    @Override public void onTracksChanged(androidx.media3.common.Tracks tracks){if(active())recordVideoFormat(target,url);render();}
    @Override public void onPlayerError(PlaybackException error){handler.post(()->{if(active()){
 boolean classified=false;Throwable cause=error;while(cause!=null){if(cause instanceof androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException){androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException response=(androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException)cause;String body=response.responseBody==null?"":new String(response.responseBody,StandardCharsets.UTF_8);if(GeoAvailability.regionalDenial(response.responseCode,body))recordPlaybackGeo(url,GeoAvailability.State.RESTRICTED);else if(GeoAvailability.definitiveHttpFailure(response.responseCode))recordPlaybackGeo(url,GeoAvailability.State.OFFLINE);classified=true;break;}cause=cause.getCause();}
 if(!classified&&error.errorCode>=2000&&error.errorCode<4000)playbackFailed(url);if(error.errorCode==PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW&&stability("live")){target.seekToDefaultPosition();target.prepare();return;}recover("Playback error: "+error.getErrorCodeName(),classified);}});}
   });
   MediaItem.Builder item=new MediaItem.Builder().setUri(Uri.parse(url)).setLiveConfiguration(new MediaItem.LiveConfiguration.Builder().setTargetOffsetMs(20000).setMinPlaybackSpeed(1f).setMaxPlaybackSpeed(1f).build());if(Playlist.hlsUrl(url)||prefs.getBoolean(playlistResultKey(url)+".directHls",false)||(Playlist.isDirectHls(current)&&current.urls.size()==1))item.setMimeType(androidx.media3.common.MimeTypes.APPLICATION_M3U8);target.setMediaItem(item.build());target.prepare();target.play();armTimeout(gen,target);watch(target,gen);
  }catch(Exception e){handler.post(()->{if(playing&&gen==playGeneration)recover("Cannot open stream",false);});}
 }
 void nextSource(String reason){if(!playing)return;releaseEngine();if(attempt+1<current.urls.size()){attempt++;tryStream();}else{playerStatus.setText(reason+" • No more sources. Use Next source to retry.");attempt=-1;updatePlayerButtons();if(fullscreen)setFullscreen(false);}}
 void info(){handler.removeCallbacks(hideOverlay);int i=Math.max(0,attempt);new AlertDialog.Builder(this).setTitle("Stream diagnostics").setMessage("Channel: "+displayName(current)+"\nID: "+current.id+"\nCategory: "+current.category+"\nOriginal group: "+current.group+"\nSource: "+Playlist.redact(current.urls.get(i))+"\nOrigin: "+streamOriginLabel(current,current.urls.get(i))+"\nResolution: "+streamResolutionLabel(current.urls.get(i))+"\nAvailable sources: "+current.urls.size()+"\nPlayback engine: Media3 ExoPlayer 1.8.0\nQuality cap: "+(qualityHeight==0?"Auto":qualityHeight+"p")+"\nReconnects: "+reconnections+"\nSource switches: "+sourceSwitches+"\nBuffered: "+(engine==null?0:engine.getTotalBufferedDuration()/1000)+"s\n"+playerStatus.getText()).setPositiveButton("OK",null).setOnDismissListener(d->showPlayerOverlay(false)).show();}
 void stopToHome(){healthPlaybackActive=false;handler.removeCallbacks(hideOverlay);if(fullscreen){fullscreen=false;getWindow().getDecorView().setSystemUiVisibility(previousSystemUi);}resumePlayback=false;playing=false;releaseEngine();video=null;playerFrame=null;playerTop=null;playerBottom=null;playButton=null;channelScreen();}
 @Override public void onBackPressed(){cancelCategoryBack();if(playing){if(fullscreen&&overlayVisible)hidePlayerOverlay();else stopToHome();return;}if(!browsingCategories)home();else super.onBackPressed();}
 @Override protected void onStart(){super.onStart();healthPaused=false;if(scanPlan!=null&&!categoryBackgroundPaused){handler.removeCallbacks(scanPlan);handler.postDelayed(scanPlan,350);}if(!channels.isEmpty()&&!categoryBackgroundPaused){guideDeferred=true;scheduleBackgroundJobs();}updateScanKeepAwake();if(playing&&resumePlayback){resumePlayback=false;tryStream();showPlayerOverlay(false);}}
 @Override protected void onStop(){cancelCategoryBack();super.onStop();healthPaused=true;if(scanPlan!=null)handler.removeCallbacks(scanPlan);updateScanKeepAwake();handler.removeCallbacks(hideOverlay);if(playing){resumePlayback=engine==null||engine.getPlayWhenReady();releaseEngine();playerStatus.setText("Playback stopped • Play to reconnect");}}
 @Override public void onTrimMemory(int level){super.onTrimMemory(level);if(level>=android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW){logos.evictAll();logoDark.clear();rowDetails.clear();guideMatches.clear();perfPhase("memory-pressure level="+level);}}
 final NflVpn vpn=new NflVpn(this);
 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);vpn.activityResult(request,result,data);}
 @Override protected void onDestroy(){vpn.close();cancelCategoryCountJob();saveHealthCache();destroyed=true;++guideGeneration;if(activeGuidePool!=null){activeGuidePool.shutdownNow();activeGuidePool=null;}updateScanKeepAwake();resumePlayback=false;releaseEngine();logoPool.shutdownNow();managementIo.shutdownNow();++geoGeneration;geoPool.shutdownNow();scanResults.clear();handler.removeCallbacksAndMessages(null);super.onDestroy();}
}
