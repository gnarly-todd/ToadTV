package com.toadtv.player;

import android.app.*;
import android.content.*;
import android.net.VpnService;
import android.os.*;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import com.wireguard.android.backend.GoBackend;
import com.wireguard.android.backend.Tunnel;
import com.wireguard.config.Config;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;
import java.util.*;
import android.util.Base64;
import java.security.KeyStore;
import java.security.SecureRandom;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import org.json.*;

/** Explicitly authorized, app-scoped WireGuard client. No keys are bundled; saved profiles are encrypted on supported devices. */
final class NflVpn {
 private static final int CONSENT=7341, IMPORT=7342;
 private final MainActivity a;
 private final ExecutorService worker=Executors.newSingleThreadExecutor();
 private final Handler ui=new Handler(Looper.getMainLooper());
 private GoBackend backend;
 private Config pending;
 private boolean closed,busy,consentPending;
 private long generation;
 private EditText input;
 private TextView status;
 private Dialog controls;
 private String activeRegion="Custom";
 private final Map<String,String> memoryProfiles=new HashMap<>();
 private static final String[] REGIONS={"United Kingdom","Australia","New Zealand","Ireland","Germany","France","Spain","Brazil","Mexico","Sweden","Canada","Austria","Switzerland","Custom"};
 private static final String KEY_ALIAS="toadtv.vpn.profiles.v1";
 private SharedPreferences store(){return a.getSharedPreferences("vpn_profiles_private",Context.MODE_PRIVATE);}
 private static boolean trusted(String address){try{android.net.Uri u=android.net.Uri.parse(address);String h=u.getHost();return "https".equalsIgnoreCase(u.getScheme())&&h!=null&&(h.equals("vpnbook.com")||h.equals("www.vpnbook.com")||h.equals("vpnjantit.com")||h.equals("www.vpnjantit.com")||h.equals("grokssh.com")||h.equals("www.grokssh.com"));}catch(Exception e){return false;}}
 private javax.crypto.SecretKey profileKey()throws Exception{KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);java.security.Key existing=ks.getKey(KEY_ALIAS,null);if(existing instanceof javax.crypto.SecretKey)return (javax.crypto.SecretKey)existing;KeyGenerator gen=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");gen.init(new KeyGenParameterSpec.Builder(KEY_ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());return gen.generateKey();}
 private boolean saveProfile(String region,String raw)throws Exception{Config.parse(new ByteArrayInputStream(scope(raw,a.getPackageName()).getBytes(StandardCharsets.UTF_8)));memoryProfiles.put(region,raw);if(Build.VERSION.SDK_INT<23)return false;try{Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,profileKey());c.updateAAD(region.getBytes(StandardCharsets.UTF_8));String data=Base64.encodeToString(c.getIV(),Base64.NO_WRAP)+":"+Base64.encodeToString(c.doFinal(raw.getBytes(StandardCharsets.UTF_8)),Base64.NO_WRAP);return store().edit().putString("profile."+region,data).putLong("date."+region,System.currentTimeMillis()).commit();}catch(Exception e){return false;}}
 private String readProfile(String region)throws Exception{if(memoryProfiles.containsKey(region))return memoryProfiles.get(region);if(Build.VERSION.SDK_INT<23)return null;String data=store().getString("profile."+region,null);if(data==null)return null;String[] parts=data.split(":",2);Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,profileKey(),new GCMParameterSpec(128,Base64.decode(parts[0],Base64.NO_WRAP)));c.updateAAD(region.getBytes(StandardCharsets.UTF_8));return new String(c.doFinal(Base64.decode(parts[1],Base64.NO_WRAP)),StandardCharsets.UTF_8);}
 private void saved(){ArrayList<String> names=new ArrayList<>(),labels=new ArrayList<>();for(String region:REGIONS){if(memoryProfiles.containsKey(region)||store().contains("profile."+region)){names.add(region);long age=store().getLong("date."+region,0);labels.add(region+(age>0&&System.currentTimeMillis()-age>4*86400000L?" • renewal may be due":" • saved"));}}if(names.isEmpty()){message("No saved profiles. Generate one using Free VPN profiles.");return;}new AlertDialog.Builder(a).setTitle("Saved VPN profiles").setItems(labels.toArray(new String[0]),(d,index)->{String region=names.get(index);new AlertDialog.Builder(a).setTitle(region).setItems(new String[]{"Connect","Delete profile"},(x,action)->{if(action==1){memoryProfiles.remove(region);store().edit().remove("profile."+region).remove("date."+region).apply();message("Saved profile removed.");return;}try{String raw=readProfile(region);if(raw==null)throw new IOException();activeRegion=region;input.setText(raw);requestConnect();}catch(Exception e){message("Saved profile unavailable; regenerate it.");}}).show();}).show();}
 private void capture(String raw,Dialog page){if(input==null||raw==null||raw.length()>65536){message("No valid configuration found.");return;}try{Config.parse(new ByteArrayInputStream(scope(raw,a.getPackageName()).getBytes(StandardCharsets.UTF_8)));}catch(Exception e){message("No valid WireGuard config found. Generate it first or use Import .conf.");Toast.makeText(a,"No valid generated configuration found.",Toast.LENGTH_LONG).show();return;}new AlertDialog.Builder(a).setTitle("Save generated profile as").setItems(REGIONS,(d,i)->{activeRegion=REGIONS[i];try{boolean persisted=saveProfile(activeRegion,raw);input.setText(raw);page.dismiss();message(persisted?"Profile saved securely. Select Connect.":"Profile saved for this session. Select Connect.");}catch(Exception e){message("Profile could not be saved.");}}).setNegativeButton("Cancel",null).show();}
 private volatile Tunnel.State state=Tunnel.State.DOWN;
 private final Tunnel tunnel=new Tunnel(){
  @Override public String getName(){return "toadtv";}
  @Override public void onStateChange(Tunnel.State next){state=next;ui.post(()->{if(!closed&&!busy)message(next==Tunnel.State.UP?"Tunnel active (handshake not verified)":"Disconnected");});}
 };
 NflVpn(MainActivity activity){a=activity;}
 void show(){
  if(closed)return;
  if(controls!=null&&controls.isShowing())return;
  controls=new Dialog(a,android.R.style.Theme_Material_NoActionBar);
  LinearLayout root=a.column();root.addView(a.heading("ToadTV VPN",24));
  root.addView(a.secondary("WireGuard is built into ToadTV. Only ToadTV traffic uses the tunnel. Free providers may log activity or block streaming. Use profiles you trust; broadcaster conditions still apply.",14));
  status=a.secondary(state==Tunnel.State.UP?"Tunnel active (handshake not verified)":"Disconnected",15);root.addView(status);
  LinearLayout top=a.row();a.addButton(top,a.button("Free VPN profiles",v->chooseProvider()));a.addButton(top,a.button("Import .conf",v->pick()));a.addButton(top,a.button("Paste profile",v->paste()));a.addButton(top,a.button("Saved profiles",v->saved()));root.addView(top);
  input=new EditText(a);input.setTextColor(MainActivity.FG);input.setHintTextColor(MainActivity.MUTED);input.setHint("WireGuard configuration • private");input.setTextSize(13);input.setGravity(Gravity.TOP);input.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);input.setSingleLine(false);input.setHorizontallyScrolling(false);input.setBackgroundColor(MainActivity.CARD);root.addView(input,new LinearLayout.LayoutParams(-1,0,1));
  LinearLayout actions=a.row();a.addButton(actions,a.button("Connect",v->requestConnect()));a.addButton(actions,a.button("Save profile",v->{if(input==null)return;String raw=input.getText().toString();new AlertDialog.Builder(a).setTitle("Save profile region").setItems(REGIONS,(d,i)->{try{activeRegion=REGIONS[i];message(saveProfile(activeRegion,raw)?"Profile saved securely.":"Profile saved for this session.");}catch(Exception e){message("Invalid WireGuard configuration.");}}).show();}));a.addButton(actions,a.button("Disconnect",v->disconnect()));a.addButton(actions,a.button("Back",v->controls.dismiss()));root.addView(actions);
  root.addView(a.secondary("Free profile directory includes 13 NFL markets; VPN Jantit also advertises 62 countries. Profiles expire; slots and playback are not guaranteed. Android will ask for VPN permission.",12));
  controls.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);controls.setContentView(root);controls.setOnDismissListener(d->{if(input!=null)input.setText("");input=null;status=null;controls=null;});controls.show();controls.getWindow().setLayout(-1,-1);
 }
 private void message(String value){if(status!=null)status.setText(value);}
 private void chooseProvider(){
  String[] labels={"VPN Jantit • All available countries","VPNBook • UK / Germany / France","VPN Jantit • Australia","VPN Jantit • Ireland","GrokSSH • New Zealand (limited slots)","VPN Jantit • Spain","VPN Jantit • Brazil","VPN Jantit • Mexico","VPN Jantit • Sweden","VPN Jantit • Canada","VPN Jantit • Austria","VPN Jantit • Switzerland","VPN Jantit • server availability"};
  String[] sites={"https://www.vpnjantit.com/free-wireguard","https://www.vpnbook.com/freevpn/wireguard-vpn","https://www.vpnjantit.com/free-wireguard-australia","https://www.vpnjantit.com/free-wireguard-ireland","https://grokssh.com/wireguard/new-zealand/","https://www.vpnjantit.com/free-wireguard-spain","https://www.vpnjantit.com/free-wireguard-brazil","https://www.vpnjantit.com/free-wireguard-mexico","https://www.vpnjantit.com/free-wireguard-sweden","https://www.vpnjantit.com/free-wireguard-canada","https://www.vpnjantit.com/free-wireguard-austria","https://www.vpnjantit.com/free-wireguard-switzerland","https://www.vpnjantit.com/free-wireguard-server-status"};
  new AlertDialog.Builder(a).setTitle("Free WireGuard profile providers").setItems(labels,(d,index)->generator(sites[index])).setNegativeButton("Cancel",null).show();
 }
 private void generator(String address){
  if(!trusted(address))return;
  Dialog page=new Dialog(a,android.R.style.Theme_Material_NoActionBar);LinearLayout root=a.column();root.addView(a.heading("Free WireGuard profile generator",22));
  WebView web=new WebView(a);
  LinearLayout actions=a.row();a.addButton(actions,a.button("Back to VPN",v->page.dismiss()));a.addButton(actions,a.button("Capture generated profile",v->{
   if(!trusted(web.getUrl()))return;
   web.evaluateJavascript("(function(){var a=[];document.querySelectorAll('textarea,pre,code').forEach(function(e){if(e.getClientRects().length){var t=e.value||e.innerText||'';if(t.indexOf('[Interface]')>=0&&t.indexOf('[Peer]')>=0)a.push(t)}});return a.length?a[0]:''})()",result->{try{Object value=new JSONTokener(result).nextValue();if(value instanceof String)capture((String)value,page);}catch(Exception e){message("Unable to capture generated configuration.");}});
  }));a.addButton(actions,a.button("Paste copied config",v->{paste();page.dismiss();}));root.addView(actions);
  root.addView(a.secondary("Select a server, complete provider requirements, then capture the generated profile. Downloaded profiles are accepted when supported. No CAPTCHA or terms bypass.",13));
  root.addView(web,new LinearLayout.LayoutParams(-1,0,1));
  web.setDownloadListener((url,userAgent,disposition,mime,length)->{
   if(!trusted(web.getUrl())||!trusted(url)||length>65536){Toast.makeText(a,"Use Capture generated profile or Import .conf.",Toast.LENGTH_LONG).show();return;}
   String cookies=CookieManager.getInstance().getCookie(url);
   new Thread(()->{try{java.net.HttpURLConnection c=(java.net.HttpURLConnection)new java.net.URL(url).openConnection();c.setInstanceFollowRedirects(false);c.setConnectTimeout(10000);c.setReadTimeout(10000);if(cookies!=null)c.setRequestProperty("Cookie",cookies);if(userAgent!=null)c.setRequestProperty("User-Agent",userAgent);try{if(c.getResponseCode()!=200)throw new IOException();ByteArrayOutputStream bytes=new ByteArrayOutputStream();try(InputStream in=c.getInputStream()){byte[] buffer=new byte[4096];int n;while((n=in.read(buffer))!=-1){if(bytes.size()+n>65536)throw new IOException();bytes.write(buffer,0,n);}}String raw=bytes.toString("UTF-8");ui.post(()->{if(!closed&&page.isShowing())capture(raw,page);});}finally{c.disconnect();}}catch(Exception e){ui.post(()->{if(!closed&&page.isShowing())Toast.makeText(a,"Download unavailable. Try Capture generated profile.",Toast.LENGTH_LONG).show();});}},"ToadTV-profile-download").start();
  });
  WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
  web.setWebViewClient(new WebViewClient(){@Override public boolean shouldOverrideUrlLoading(WebView w,String url){return !trusted(url);}});
  web.setWebChromeClient(new WebChromeClient());page.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);page.setContentView(root);
  page.setOnDismissListener(d->{web.stopLoading();root.removeView(web);web.destroy();});page.show();page.getWindow().setLayout(-1,-1);web.loadUrl(address);
 }
 private void paste(){
  if(input==null)return;ClipboardManager clipboard=(ClipboardManager)a.getSystemService(Context.CLIPBOARD_SERVICE);
  if(clipboard!=null&&clipboard.hasPrimaryClip()){ClipData data=clipboard.getPrimaryClip();if(data!=null&&data.getItemCount()>0){CharSequence value=data.getItemAt(0).getText();if(value!=null&&value.length()<=65536){input.setText(value);message("Profile pasted. Select Connect.");return;}}}
  message("No text configuration found in clipboard.");
 }
 private void pick(){
  try{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);a.startActivityForResult(i,IMPORT);}
  catch(ActivityNotFoundException e){message("File picker unavailable on this device; use Paste profile.");}
 }
 void activityResult(int request,int result,Intent data){
  if(closed)return;
  if(request==IMPORT&&result==Activity.RESULT_OK&&data!=null&&data.getData()!=null){
   try(InputStream stream=a.getContentResolver().openInputStream(data.getData());ByteArrayOutputStream bytes=new ByteArrayOutputStream()){
    if(stream==null)throw new IOException("File unavailable");byte[] buffer=new byte[4096];int n;while((n=stream.read(buffer))!=-1){if(bytes.size()+n>65536)throw new IOException("Profile exceeds 64 KB");bytes.write(buffer,0,n);}if(input!=null){input.setText(bytes.toString("UTF-8"));message("Profile imported. Select Connect.");}
   }catch(Exception e){message("Unable to read configuration.");}
  }
  if(request==CONSENT){consentPending=false;Config config=pending;pending=null;if(result==Activity.RESULT_OK&&config!=null)connect(config);else message("VPN permission not granted.");}
 }
 static String scope(String raw,String packageName)throws IOException{
  if(raw.length()>65536)throw new IOException("Profile too large");StringBuilder out=new StringBuilder();boolean iface=false;
  for(String line:raw.split("\\r?\\n")){String t=line.trim().toLowerCase(Locale.ROOT);if(t.equals("[interface]")){if(iface)throw new IOException("Duplicate interface");iface=true;out.append(line).append('\n').append("IncludedApplications = ").append(packageName).append('\n');continue;}
   if(t.matches("^(includedapplications|excludedapplications)\\s*=.*"))continue;
   out.append(line).append('\n');
  }if(!iface)throw new IOException("Missing WireGuard interface");return out.toString();
 }
 private void requestConnect(){
  if(closed||busy||consentPending||input==null)return;
  try{
   String text=input.getText().toString();Config config=Config.parse(new ByteArrayInputStream(scope(text,a.getPackageName()).getBytes(StandardCharsets.UTF_8)));
   Intent consent=VpnService.prepare(a);if(consent!=null){pending=config;consentPending=true;try{a.startActivityForResult(consent,CONSENT);}catch(Exception e){pending=null;consentPending=false;throw e;}}else connect(config);
  }catch(Exception e){message("Invalid profile or VPN unavailable on this device. Check configuration and permission.");}
 }
 private void connect(Config config){
  if(closed||busy)return;busy=true;long task=++generation;message("Starting WireGuard…");if(input!=null)input.setText("");
  worker.execute(()->{String report;try{if(backend==null)backend=new GoBackend(a.getApplicationContext());if(backend.getState(tunnel)==Tunnel.State.UP)backend.setState(tunnel,Tunnel.State.DOWN,null);state=backend.setState(tunnel,Tunnel.State.UP,config);report=state==Tunnel.State.UP?"Tunnel active (handshake not verified). Return to broadcaster and reload.":"Tunnel did not start.";}catch(Exception e){report="VPN connection failed: "+e.getClass().getSimpleName();}catch(LinkageError e){report="WireGuard engine is not supported on this device.";}final String result=report;ui.post(()->{if(!closed&&task==generation){busy=false;message(result);}});});
 }
 void disconnect(){
  pending=null;consentPending=false;if(closed)return;long task=++generation;busy=true;message("Disconnecting…");worker.execute(()->{String result="Disconnected";try{if(backend!=null)state=backend.setState(tunnel,Tunnel.State.DOWN,null);}catch(Exception|LinkageError e){result="Could not confirm disconnect";}final String msg=result;ui.post(()->{if(!closed&&task==generation){busy=false;message(msg);}});});
 }
 void close(){if(closed)return;disconnect();closed=true;pending=null;worker.shutdown();ui.removeCallbacksAndMessages(null);}
}
