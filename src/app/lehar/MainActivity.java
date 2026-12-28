package app.lehar;
import android.app.Activity; import android.content.*; import android.content.pm.PackageManager; import android.net.Uri; import android.os.*; import android.view.*; import android.webkit.*;
import java.io.*; import java.util.*; import org.json.*;
public class MainActivity extends Activity implements Player.Ui {
  private static final String HOST = "lehar.local"; private WebView web; private Player p; private volatile boolean ready; private int top, bottom;
  private final Handler h = new Handler(Looper.getMainLooper());
  private static String audioPerm() { return Build.VERSION.SDK_INT >= 33 ? "android.permission.READ_MEDIA_AUDIO" : "android.permission.READ_EXTERNAL_STORAGE"; }
  private boolean tv; private Pair pair; static volatile boolean shown;
  private boolean allowed() { return checkSelfPermission(audioPerm()) == PackageManager.PERMISSION_GRANTED; }
  @Override protected void onCreate(Bundle b) {
    super.onCreate(b); p = Player.get(this);
    tv = ((android.app.UiModeManager) getSystemService(UI_MODE_SERVICE)).getCurrentModeType() == android.content.res.Configuration.UI_MODE_TYPE_TELEVISION || getPackageManager().hasSystemFeature("android.software.leanback");
    setRequestedOrientation(tv ? android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE : android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT); pair = new Pair(this, this); setVolumeControlStream(android.media.AudioManager.STREAM_MUSIC);
    Window w = getWindow(); fast(w); w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS); w.setStatusBarColor(0); w.setNavigationBarColor(0);
    web = new WebView(this); web.setBackgroundColor(0xff000000); setContentView(web); web.setOverScrollMode(View.OVER_SCROLL_NEVER);
    web.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    web.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() { public WindowInsets onApplyWindowInsets(View v, WindowInsets i) {
      float d = getResources().getDisplayMetrics().density; top = Math.round(i.getSystemWindowInsetTop() / d); bottom = Math.round(i.getSystemWindowInsetBottom() / d); insets(); return i.consumeSystemWindowInsets(); } });
    WebSettings s = web.getSettings(); s.setJavaScriptEnabled(true); s.setTextZoom(100); s.setAllowFileAccess(false); s.setAllowContentAccess(false);
    web.addJavascriptInterface(new Bridge(), "Native");
    s.setMediaPlaybackRequiresUserGesture(false);
    web.setWebChromeClient(new WebChromeClient() { @Override public void onPermissionRequest(final PermissionRequest q) {
      boolean cam = Arrays.asList(q.getResources()).contains(PermissionRequest.RESOURCE_VIDEO_CAPTURE) && HOST.equals(q.getOrigin().getHost()); if (!cam) { q.deny(); return; }
      if (checkSelfPermission("android.permission.CAMERA") == PackageManager.PERMISSION_GRANTED) q.grant(new String[]{PermissionRequest.RESOURCE_VIDEO_CAPTURE}); else { camera = q; requestPermissions(new String[]{"android.permission.CAMERA"}, 4); } } });
    web.setWebViewClient(new WebViewClient() {
      @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) { return serve(r.getUrl()); }
      @SuppressWarnings("deprecation") @Override public boolean shouldOverrideUrlLoading(WebView v, String u) { return true; }
    });
    web.loadUrl("https://" + HOST + "/index.html"); web.requestFocus(); take(getIntent());
  }
  /** Asks for the screen's fastest refresh rate, so scrolling runs at 90 or 120 frames where the phone has it. */
  private void fast(Window w) {
    try { Display.Mode now = getWindowManager().getDefaultDisplay().getMode(), best = now;
      for (Display.Mode m : getWindowManager().getDefaultDisplay().getSupportedModes()) if (m.getPhysicalWidth() == now.getPhysicalWidth() && m.getRefreshRate() > best.getRefreshRate()) best = m;
      WindowManager.LayoutParams a = w.getAttributes(); a.preferredDisplayModeId = best.getModeId(); w.setAttributes(a); } catch (Exception e) { }
  }
  private WebResourceResponse none() { return new WebResourceResponse("text/plain", "utf-8", 404, "Not found", new HashMap<String, String>(), new ByteArrayInputStream(new byte[0])); }
  private WebResourceResponse serve(Uri u) {
    String host = String.valueOf(u.getHost());
    if ("https".equals(u.getScheme()) && (host.equals("api.spotify.com") || host.equals("accounts.spotify.com") || host.endsWith(".scdn.co") || host.endsWith(".spotifycdn.com"))) return null;   // let it load normally
    if (!HOST.equals(host)) return none(); String f = u.getPath().substring(1);
    try {
      if (f.startsWith("cover/")) {
        String[] x = u.getEncodedPath().substring(7).split("/", 3); Map<String, String> hd = new HashMap<String, String>(); hd.put("Cache-Control", "max-age=604800");
        return new WebResourceResponse("image/jpeg", null, 200, "OK", hd, new Covers.Lazy(getCacheDir(), Uri.decode(x[2]), Integer.parseInt(x[1]), x[0].equals("g")));
      }
      if (f.startsWith("now/")) { byte[] b = MediaWatch.art; if (b == null) return none(); if (f.endsWith("/g")) b = Covers.fit(b, 600, true); return new WebResourceResponse("image/jpeg", null, 200, "OK", new HashMap<String, String>(), new ByteArrayInputStream(b)); }
      if (f.startsWith("art/")) {
        String[] x = f.split("/"); byte[] b = p.lib.art(x[1], Integer.parseInt(x[2])); if (b != null && x.length > 3 && x[3].equals("g")) b = Covers.fit(b, Integer.parseInt(x[2]), true); if (b == null) return none();
        Map<String, String> hd = new HashMap<String, String>(); hd.put("Cache-Control", "max-age=86400");
        return new WebResourceResponse("image/jpeg", null, 200, "OK", hd, new ByteArrayInputStream(b));
      }
      String m = f.endsWith(".html") ? "text/html" : f.endsWith(".js") ? "text/javascript" : f.endsWith(".css") ? "text/css" : "font/woff2";
      return new WebResourceResponse(m, m.startsWith("text") ? "utf-8" : null, getAssets().open(f));
    } catch (Exception e) { return none(); }
  }
  private PermissionRequest camera; private volatile String backup;
  private void go(Class<?> k) { try { Context.class.getMethod("startForegroundService", Intent.class).invoke(this, new Intent(this, k)); } catch (Exception e) { android.util.Log.e("Void", "start", e); } }
  @Override protected void onActivityResult(final int c, int res, Intent d) {
    if (res != RESULT_OK || d == null || d.getData() == null) return; final Uri u = d.getData();
    new Thread() { public void run() { try {
      if (c == 8 && backup != null) { OutputStream o = getContentResolver().openOutputStream(u, "wt"); o.write(backup.getBytes("UTF-8")); o.close(); backup = null; push("backed", "true"); }
      if (c == 9) push("restored", JSONObject.quote(new String(Library.bytes(getContentResolver().openInputStream(u)), "UTF-8")));
    } catch (Exception e) { push("backed", "false"); } } }.start();
  }
  private String auth;
  private void take(Intent i) { Uri u = i == null ? null : i.getData(); if (u != null && "lehar-login".equals(u.getScheme())) { auth = u.toString(); i.setData(null); sendAuth(); } }
  private void sendAuth() { if (ready && auth != null) { push("auth", JSONObject.quote(auth)); auth = null; } }
  @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); take(i); }
  private boolean view(String u, String pkg) { try { Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(u)); if (pkg != null) i.setPackage(pkg); startActivity(i); return true; } catch (Exception e) { return false; } }
  private void insets() { if (ready) push("insets", "[" + top + "," + bottom + "]"); }
  @Override public void push(final String fn, final String json) {
    h.post(new Runnable() { public void run() { if (ready && web != null) web.evaluateJavascript("App." + fn + "(" + json + ")", null); } });
  }
  private void scan() { new Thread() { public void run() { boolean ok = !tv && allowed(); push("library", "{\"ok\":" + ok + ",\"songs\":" + (ok ? p.scan() : "[]") + "}"); push("state", p.state()); } }.start(); }
  @Override public void onRequestPermissionsResult(int c, String[] a, int[] r) {
    if (c == 3) return;
    if (c == 4) { PermissionRequest q = camera; camera = null; if (q != null) { if (r.length > 0 && r[0] == PackageManager.PERMISSION_GRANTED) q.grant(new String[]{PermissionRequest.RESOURCE_VIDEO_CAPTURE}); else q.deny(); } return; }
    if (!allowed() && !shouldShowRequestPermissionRationale(audioPerm()) && c == 2)
      startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
    scan();
  }
  @Override protected void onStart() { super.onStart(); shown = true; p.ui = this; SleepService.ui = this; PartyService.ui = this; if (ready) scan(); }
  @Override protected void onStop() { shown = false; p.saveQueue(); super.onStop(); }
  @Override protected void onDestroy() { if (p.ui == this) p.ui = null; if (SleepService.ui == this) SleepService.ui = null; if (PartyService.ui == this) { PartyService.ui = null; stopService(new Intent(this, PartyService.class)); stopService(new Intent(this, HoldService.class)); } ready = false; pair.stop(); web.destroy(); web = null; super.onDestroy(); }
  @Override public void onBackPressed() {
    if (!ready) { super.onBackPressed(); return; }
    web.evaluateJavascript("App.back()", new ValueCallback<String>() { public void onReceiveValue(String v) { if (!"true".equals(v)) moveTaskToBack(true); } });
  }
  private final class Bridge {
    private List<String> ids(String j) { List<String> l = new ArrayList<String>(); try { JSONArray a = new JSONArray(j); for (int i = 0; i < a.length(); i++) l.add(a.getString(i)); } catch (Exception e) { } return l; }
    private void ui(Runnable r) { h.post(r); }
    @JavascriptInterface public void ready() { ready = true; insets(); scan(); ui(new Runnable() { public void run() { sendAuth(); } }); }
    @JavascriptInterface public void open(final String u) { if (u.startsWith("https://accounts.spotify.com/") || u.startsWith("https://developer.spotify.com/")) ui(new Runnable() { public void run() { view(u, null); } }); }
    @JavascriptInterface public boolean spotify() {
      if (!tv) return view("spotify:", "com.spotify.music");
      try { Intent i = getPackageManager().getLeanbackLaunchIntentForPackage("com.spotify.tv.android"); if (i != null) { startActivity(i); return true; } } catch (Exception e) { }
      return view("spotify:", "com.spotify.tv.android");
    }
    @JavascriptInterface public void sleepAt(double end, boolean fade, String label) {
      SleepService.end = (long) end; SleepService.fade = fade; SleepService.label = label; SleepService.ui = MainActivity.this;
      if (SleepService.me == null) ui(new Runnable() { public void run() { if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 3);
        try { Context.class.getMethod("startForegroundService", Intent.class).invoke(MainActivity.this, new Intent(MainActivity.this, SleepService.class)); } catch (Exception e) { android.util.Log.e("Void", "sleep", e); } } });
    }
    @JavascriptInterface public void hold(double at) { HoldService.at = (long) at; ui(new Runnable() { public void run() { if (HoldService.me != null) HoldService.me.aim(); else go(HoldService.class); } }); }
    @JavascriptInterface public void holdOff() { if (HoldService.me != null) ui(new Runnable() { public void run() { stopService(new Intent(MainActivity.this, HoldService.class)); } }); }
    @JavascriptInterface public void partyStart(String code) { PartyService.code = code; PartyService.can.clear(); ui(new Runnable() { public void run() { go(PartyService.class); } }); }
    @JavascriptInterface public void partyStop() { ui(new Runnable() { public void run() { stopService(new Intent(MainActivity.this, PartyService.class)); } }); }
    @JavascriptInterface public void partyState(String j) { PartyService.state = j; PartyService s = PartyService.me; if (s != null && s.party != null) s.party.state = j; }
    @JavascriptInterface public void partyCan(String uid, String j) { PartyService.can.put(uid, j); }
    @JavascriptInterface public void partyKick(String uid) { PartyService s = PartyService.me; if (s != null && s.party != null) s.party.kick(uid); }
    @JavascriptInterface public void partyReply(int id, String j) { PartyService s = PartyService.me; if (s != null && s.party != null) s.party.reply(id, j); }
    @JavascriptInterface public void partyFind(final String code) { new Thread() { public void run() { android.net.wifi.WifiManager.MulticastLock l = null; try { l = ((android.net.wifi.WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE)).createMulticastLock("void"); l.acquire(); } catch (Exception e) { }
      String a = Party.find(code, 9000); if (l != null && l.isHeld()) l.release(); push("partyfound", a == null ? "null" : "'" + a + "'"); } }.start(); }
    @JavascriptInterface public void partyCall(final int id, final String addr, final String path, final String code, final String who, final String uid, final String data) { new Thread() { public void run() { push("partyres", id + "," + JSONObject.quote(Party.call(addr, path, code, who, uid, data))); } }.start(); }
    @JavascriptInterface public void widget(final String t, final String a, final String u, final boolean on, final boolean grey) { new Thread() { public void run() { VoidWidget.set(getApplicationContext(), t, a, u, on, grey); } }.start(); }
    @JavascriptInterface public void setHistory(String j) { p.setHistory(j); }
    @JavascriptInterface public void backup(String j) { backup = j; ui(new Runnable() { public void run() { try { startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/json").putExtra(Intent.EXTRA_TITLE, "Void-backup.json"), 8); } catch (Exception e) { push("backed", "false"); } } }); }
    @JavascriptInterface public void restore() { ui(new Runnable() { public void run() { try { startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), 9); } catch (Exception e) { push("backed", "false"); } } }); }
    @JavascriptInterface public boolean ytPlay(String t, String a) { return MediaWatch.find(MainActivity.this, t, a); }
    @JavascriptInterface public boolean ytPress(String a, double ms) { return MediaWatch.press(MediaWatch.YT, a, (long) ms); }
    @JavascriptInterface public void ytAsk() { MediaWatch.again(); }
    /** Only the build that declares the listener can follow other players. Google Play Protect blocks downloaded apps that declare it, so the normal build does not. */
    @JavascriptInterface public boolean canWatch() { try { getPackageManager().getServiceInfo(new ComponentName(MainActivity.this, MediaWatch.class), 0); return true; } catch (Exception e) { return false; } }
    @JavascriptInterface public boolean watching() { return MediaWatch.allowed(MainActivity.this); }
    @JavascriptInterface public void watchAsk() { ui(new Runnable() { public void run() { try { startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")); } catch (Exception e) { } } }); }
    @JavascriptInterface public void appInfo() { ui(new Runnable() { public void run() { startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))); } }); }
    @JavascriptInterface public void awake(final boolean on) { ui(new Runnable() { public void run() { if (on) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); } }); }
    @JavascriptInterface public void openApp(final String u, final String pkg) { if ((pkg.equals("com.spotify.music") && u.startsWith("spotify:")) || (pkg.equals(MediaWatch.YT) && u.startsWith("https://music.youtube.com/"))) ui(new Runnable() { public void run() { view(u, pkg); } }); }
    /** Small lookups that ask apps to say who they are, which a web page cannot do. */
    @JavascriptInterface public void web(final int id, final String url) { new Thread() { public void run() { int st = 0; String body = ""; java.net.HttpURLConnection k = null;
      try { if (url.startsWith("https://lrclib.net/api/") || url.startsWith("https://musicbrainz.org/ws/2/")) { k = (java.net.HttpURLConnection) new java.net.URL(url).openConnection(); k.setInstanceFollowRedirects(false); k.setConnectTimeout(8000); k.setReadTimeout(15000); k.setRequestProperty("User-Agent", "Void/2.3 (personal music player for Android)"); k.setRequestProperty("Accept", "application/json"); st = k.getResponseCode(); InputStream in = st < 400 ? k.getInputStream() : k.getErrorStream(); if (in != null) body = new String(Library.bytes(in), "UTF-8"); } } catch (Exception e) { } finally { if (k != null) k.disconnect(); }
      push("webres", id + "," + st + "," + JSONObject.quote(body)); } }.start(); }
    @JavascriptInterface public void sleepNow() { SleepService.now(); }
    @JavascriptInterface public void sleepOff() { ui(new Runnable() { public void run() { stopService(new Intent(MainActivity.this, SleepService.class)); } }); }
    @JavascriptInterface public boolean fx() {
      Intent i = new Intent("android.media.action.DISPLAY_AUDIO_EFFECT_CONTROL_PANEL").putExtra("android.media.extra.PACKAGE_NAME", getPackageName()).putExtra("android.media.extra.CONTENT_TYPE", 0);
      try { startActivityForResult(i, 7); return true; } catch (Exception e) { }
      try { startActivity(new Intent(android.provider.Settings.ACTION_SOUND_SETTINGS)); return true; } catch (Exception e) { return false; }
    }
    @JavascriptInterface public String platform() { return tv ? "tv" : "phone"; }
    @JavascriptInterface public void pairStart() { pair.serve(); }
    @JavascriptInterface public void pairReply(boolean ok) { pair.reply(ok); }
    @JavascriptInterface public void pairFind() { pair.find(); }
    @JavascriptInterface public void pairSend(String addr, String msg) { pair.send(addr, msg); }
    @JavascriptInterface public void copy(final String t) { ui(new Runnable() { public void run() { ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Void", t)); } }); }
    @JavascriptInterface public void log(String l) { p.log(l.replace("\n", " ")); }
    @JavascriptInterface public void pause() { ui(new Runnable() { public void run() { if (p.engine.playing) p.pause(); } }); }
    @JavascriptInterface public void rescan() { scan(); }
    @JavascriptInterface public void allow(final boolean again) { ui(new Runnable() { public void run() {
      requestPermissions(Build.VERSION.SDK_INT >= 33 ? new String[]{audioPerm(), "android.permission.POST_NOTIFICATIONS"} : new String[]{audioPerm()}, again ? 2 : 1); } }); }
    @JavascriptInterface public String state() { return p.state(); }
    @JavascriptInterface public String history() { return p.history(); }
    @JavascriptInterface public String load(String k) { return p.load(k); }
    @JavascriptInterface public void save(String k, String v) { p.save(k, v); if (k.equals("settings")) try { p.apply(new JSONObject(v)); } catch (Exception e) { } }
    @JavascriptInterface public double angle() { return p.engine.spatial.angle; }
    @JavascriptInterface public void play(final String j, final int i) { ui(new Runnable() { public void run() { p.playQueue(ids(j), i); } }); }
    @JavascriptInterface public void toggle() { ui(new Runnable() { public void run() { p.toggle(); } }); }
    @JavascriptInterface public void next() { ui(new Runnable() { public void run() { p.next(); } }); }
    @JavascriptInterface public void prev() { ui(new Runnable() { public void run() { p.prev(); } }); }
    @JavascriptInterface public void jump(final int i) { ui(new Runnable() { public void run() { p.jump(i); } }); }
    @JavascriptInterface public void seek(double ms) { p.engine.seek((long) ms); }
    @JavascriptInterface public void insert(String id, boolean nextUp) { p.engine.insert(id, nextUp); p.changed(); }
    @JavascriptInterface public void remove(int i) { p.engine.remove(i); p.changed(); }
    @JavascriptInterface public void shuffle(boolean s) { p.engine.setShuffle(s); p.changed(); }
    @JavascriptInterface public void repeat(int r) { p.engine.repeat = r; p.changed(); }
    @JavascriptInterface public void tap() { ui(new Runnable() { public void run() { if (web != null) web.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY); } }); }
  }
}
