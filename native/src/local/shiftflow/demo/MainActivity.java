package local.shiftflow.demo;
import android.app.*;
import android.content.*;
import android.os.Bundle;
import android.provider.Settings;
import android.view.ViewGroup;
import android.webkit.*;
import android.graphics.Color;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import org.json.*;

public final class MainActivity extends Activity {
 private WebView web;
 private final android.os.Handler returnHandler96=new android.os.Handler(android.os.Looper.getMainLooper());
 private boolean resumed96;
 private final Runnable returnCallback96=()->{
  if(resumed96&&web!=null&&!isFinishing())web.evaluateJavascript("if(window.nativeReturned)window.nativeReturned();if(window.cashOpenFromNotification)window.cashOpenFromNotification()",null);
 };
 private void notifyReturn96(){returnHandler96.removeCallbacks(returnCallback96);if(resumed96)returnHandler96.postDelayed(returnCallback96,120);}
 private String pendingExport;
 private volatile boolean cashOpenPending;
 public static final String TARGET="com.mdaudit.qvalon.md";
 @Override public void onCreate(Bundle b){
  super.onCreate(b);refreshPinnedIcon98();
  cashOpenPending=getIntent()!=null&&getIntent().getBooleanExtra("cashOpen",false);if(getIntent()!=null)getIntent().removeExtra("cashOpen");CashReminder.channel(this);
  applyAppearance(getPreferences(MODE_PRIVATE).getString("appearance-v1","dark"));
  web=new WebView(this);applyAppearance(getPreferences(MODE_PRIVATE).getString("appearance-v1","dark"));setContentView(web,new ViewGroup.LayoutParams(-1,-1));
  WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setBlockNetworkLoads(true);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
  web.setWebViewClient(new WebViewClient(){
   @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return true;}
   @Override public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){
    String u=r.getUrl().toString();
    if(u.startsWith("data:image/webp;base64,")&&u.length()<=131072)return null;
    final String local="https://qvalon-auto.invalid/";
    if(u.startsWith(local)){
     String name=u.substring(local.length());
     if("module-art.webp".equals(name)||name.matches("season98/(spring|summer|autumn|winter)-(predawn|dawn|morning|noon|day|sunset|night)\\.webp")){
      try{return new WebResourceResponse("image/webp",null,getAssets().open(name));}catch(IOException ignored){}
     }
    }
    return new WebResourceResponse("text/plain","UTF-8",new ByteArrayInputStream(new byte[0]));
   }
  });
  web.setWebChromeClient(new WebChromeClient(){
   @Override public boolean onJsAlert(WebView w,String u,String m,JsResult r){new AlertDialog.Builder(MainActivity.this).setMessage(m).setPositiveButton("ОК",(d,i)->r.confirm()).setOnCancelListener(d->r.cancel()).show();return true;}
   @Override public boolean onJsConfirm(WebView w,String u,String m,JsResult r){new AlertDialog.Builder(MainActivity.this).setMessage(m).setPositiveButton("Подтвердить",(d,i)->r.confirm()).setNegativeButton("Отмена",(d,i)->r.cancel()).setOnCancelListener(d->r.cancel()).show();return true;}
  });
  web.addJavascriptInterface(new Bridge(),"Native");
  try(InputStream in=getAssets().open("index.html")){web.loadDataWithBaseURL("https://qvalon-auto.invalid/",read(in),"text/html","UTF-8",null);}
  catch(IOException e){note("Не удалось открыть локальную форму");}
 }
 private void applyAppearance(String theme){
  boolean light="light".equals(theme);
  int bg=Color.parseColor(light?"#edf2f5":"#0e1924"),nav=Color.parseColor(light?"#ffffff":"#152431");
  getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(nav);
  android.view.View decor=getWindow().getDecorView();
  int flags=decor.getSystemUiVisibility(),mask=android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
  decor.setSystemUiVisibility(light?flags|mask:flags&~mask);
  if(web!=null)web.setBackgroundColor(bg);
 }
 private static String read(InputStream in)throws IOException{return read(in,1000000);}
 private static String read(InputStream in,int maxBytes)throws IOException{ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1){if(out.size()+n>maxBytes)throw new IOException("Too large");out.write(buf,0,n);}return out.toString("UTF-8");}
 private void transferStartError(String msg){if(web!=null)web.evaluateJavascript("if(window.nativeTransferStartError)window.nativeTransferStartError("+JSONObject.quote(msg)+")",null);note(msg);}
 private void note(String msg){new AlertDialog.Builder(this).setMessage(msg).setPositiveButton("ОК",null).show();}
 private void openTarget(){if(!Deployment.LIVE_ENABLED){note("Демо: рабочий QVALON отключён.");return;}Intent i=getPackageManager().getLaunchIntentForPackage(TARGET);if(i==null){note("QVALON не установлен или недоступен.");return;}try{startActivity(i);}catch(Exception e){note("Не удалось открыть QVALON.");}}
 @Override protected void onResume(){super.onResume();resumed96=true;notifyReturn96();}
 @Override protected void onPause(){resumed96=false;returnHandler96.removeCallbacks(returnCallback96);super.onPause();}
 @Override protected void onNewIntent(Intent i){super.onNewIntent(i);if(i!=null&&i.getBooleanExtra("cashOpen",false)){cashOpenPending=true;i.removeExtra("cashOpen");}notifyReturn96();}
 @Override public void onBackPressed(){web.evaluateJavascript("if(window.closeCalendar98&&window.closeCalendar98()){true}else if(document.getElementById('cashScreen')?.classList.contains('open')){cashBack();true}else if(document.getElementById('morningScreen')?.classList.contains('open')){document.getElementById('closeMorning').click();true}else if(document.getElementById('historyScreen')?.classList.contains('open')){document.getElementById('closeHistory').click();true}else if(document.getElementById('planScreen')?.classList.contains('open')){document.getElementById('closePlan').click();true}else if(typeof shiftPage!=='undefined'&&shiftPage!=='home'){selectShiftPage('home');true}else{false}",v->{if(!"true".equals(v))super.onBackPressed();});}
 @Override protected void onActivityResult(int req,int res,Intent data){super.onActivityResult(req,res,data);
  if(req==10&&res==RESULT_OK&&data!=null&&data.getData()!=null){try(InputStream in=getContentResolver().openInputStream(data.getData())){String j=read(in,32*1024*1024);web.evaluateJavascript("window.nativeImportJson("+JSONObject.quote(j)+")",null);}catch(Exception e){note("Не удалось импортировать JSON.");}}
  if(req==11){String j=pendingExport;pendingExport=null;if(res==RESULT_OK&&data!=null&&data.getData()!=null&&j!=null){try(OutputStream out=getContentResolver().openOutputStream(data.getData(),"wt")){out.write(j.getBytes(StandardCharsets.UTF_8));note("Файл сохранён.");}catch(Exception e){note("Не удалось сохранить файл.");}}}
 }
 private static final String HOME_SHORTCUT="qvalon-auto-home";
 private android.content.pm.ShortcutManager shortcuts(){return getSystemService(android.content.pm.ShortcutManager.class);}
 private boolean pinned(){
  try{android.content.pm.ShortcutManager manager=shortcuts();if(manager!=null)for(android.content.pm.ShortcutInfo i:manager.getPinnedShortcuts())if(HOME_SHORTCUT.equals(i.getId()))return true;}catch(Exception e){}
  return false;
 }
 private void refreshPinnedIcon98(){
  try{
   if(getPreferences(MODE_PRIVATE).getInt("shortcut-icon-version",0)>=54||!pinned())return;
   android.content.pm.ShortcutManager manager=shortcuts();if(manager==null)return;
   Intent open=new Intent(Intent.ACTION_MAIN,null,this,MainActivity.class).addCategory(Intent.CATEGORY_LAUNCHER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
   android.content.pm.ShortcutInfo item=new android.content.pm.ShortcutInfo.Builder(this,HOME_SHORTCUT)
    .setShortLabel("ShiftFlow").setLongLabel("ShiftFlow")
    .setIcon(android.graphics.drawable.Icon.createWithResource(this,getApplicationInfo().icon)).setIntent(open).build();
   if(manager.updateShortcuts(java.util.Collections.singletonList(item)))getPreferences(MODE_PRIVATE).edit().putInt("shortcut-icon-version",54).apply();
  }catch(Exception ignored){}
 }
 private void pinHome(){
  try{
   android.content.pm.ShortcutManager manager=shortcuts();
   if(pinned()){android.widget.Toast.makeText(this,"Ярлык уже закреплён на главном экране",android.widget.Toast.LENGTH_SHORT).show();return;}
   if(manager==null||!manager.isRequestPinShortcutSupported()){note("Открой меню приложений Samsung, удерживай ShiftFlow и выбери «Добавить на главный экран».");return;}
   int icon=getApplicationInfo().icon;
   Intent open=new Intent(Intent.ACTION_MAIN,null,this,MainActivity.class).addCategory(Intent.CATEGORY_LAUNCHER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
   android.content.pm.ShortcutInfo shortcut=new android.content.pm.ShortcutInfo.Builder(this,HOME_SHORTCUT)
    .setShortLabel("ShiftFlow").setLongLabel("ShiftFlow")
    .setIcon(android.graphics.drawable.Icon.createWithResource(this,icon)).setIntent(open).build();
   if(!manager.requestPinShortcut(shortcut,null))note("Не удалось запросить закрепление. Используй меню приложений Samsung.");
  }catch(Exception e){note("Не удалось закрепить ярлык. Используй меню приложений Samsung.");}
 }
 @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] grants){super.onRequestPermissionsResult(request,permissions,grants);if(request==87)CashReminder.schedule(this);}
 final class Bridge{
  @JavascriptInterface public String readCashBook(){return CashStore.read(MainActivity.this);}
  @JavascriptInterface public boolean saveCashBook(String raw){boolean ok=CashStore.save(MainActivity.this,raw);if(ok)CashReminder.afterSave(MainActivity.this,raw);return ok;}
  @JavascriptInterface public void cashPrivacy(boolean enabled){runOnUiThread(()->{if(enabled)getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);else getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);});}
  @JavascriptInterface public boolean takeCashOpen(){boolean v=cashOpenPending;cashOpenPending=false;return v;}
  @JavascriptInterface public void cashSchedule(){CashReminder.schedule(MainActivity.this);}
  @JavascriptInterface public String cashReminderStatus(){try{return new JSONObject().put("notifications",CashReminder.notifications(MainActivity.this)).put("exact",CashReminder.exact(MainActivity.this)).toString();}catch(Exception e){return "{}";}}
  @JavascriptInterface public void cashRequestNotifications(){runOnUiThread(()->{
   if(android.os.Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},87);
   else if(!CashReminder.notifications(MainActivity.this))try{startActivity(new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,getPackageName()));}catch(Exception e){note("Открой разрешения уведомлений в настройках Android.");}
   else CashReminder.schedule(MainActivity.this);
  });}
  @JavascriptInterface public void cashRequestExactAlarm(){runOnUiThread(()->{if(android.os.Build.VERSION.SDK_INT>=31&&!CashReminder.exact(MainActivity.this))try{startActivity(new Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,android.net.Uri.parse("package:"+getPackageName())));}catch(Exception e){note("Открой настройки точных будильников Android.");}else CashReminder.schedule(MainActivity.this);});}

  @JavascriptInterface public String productImage99(String key){
   if(key==null||!key.matches("(cheesecake|bacon|ham|shake|icecream|cheese|coleslaw|tomatoes|onion|iceberg|arugula|wings|bites|strips-hs|strips-or|fillet-hs|fillet-or|drumstick|crab|patties|nuggets|shrimp)/(ample|normal|late|soon|today|expired|unknown)"))return "";
   try(InputStream in=getAssets().open("product99/"+key+".webp")){
    ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[4096];int n;
    while((n=in.read(buf))!=-1){if(out.size()+n>90000)return "";out.write(buf,0,n);}
    return "data:image/webp;base64,"+android.util.Base64.encodeToString(out.toByteArray(),android.util.Base64.NO_WRAP);
   }catch(IOException e){return "";}
  }
  @JavascriptInterface public String forestImage98(String key){
   if(key==null||!key.matches("(spring|summer|autumn|winter)-(predawn|dawn|morning|noon|day|sunset|night)"))return "";
   try(InputStream in=getAssets().open("season98/"+key+".webp")){
    ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[4096];int n;
    while((n=in.read(buf))!=-1){if(out.size()+n>90000)return "";out.write(buf,0,n);}
    return "data:image/webp;base64,"+android.util.Base64.encodeToString(out.toByteArray(),android.util.Base64.NO_WRAP);
   }catch(IOException e){return "";}
  }
  @JavascriptInterface public boolean readForest98(){return getPreferences(MODE_PRIVATE).getBoolean("forest-v1",true);}
  @JavascriptInterface public boolean saveForest98(boolean enabled){return getPreferences(MODE_PRIVATE).edit().putBoolean("forest-v1",enabled).commit();}
  @JavascriptInterface public String readAppearance(){return getPreferences(MODE_PRIVATE).getString("appearance-v1","dark");}
  @JavascriptInterface public void setAppearance(String theme){
   if(!"dark".equals(theme)&&!"light".equals(theme))return;
   getPreferences(MODE_PRIVATE).edit().putString("appearance-v1",theme).apply();
   runOnUiThread(()->applyAppearance(theme));
  }
  @JavascriptInterface public String appVersion(){
   try{return getPackageManager().getPackageInfo(getPackageName(),0).versionName;}catch(Exception e){return "";}
  }
  @JavascriptInterface public boolean homeShortcutPinned(){return pinned();}
  @JavascriptInterface public void pinHomeShortcut(){runOnUiThread(()->pinHome());}
  @JavascriptInterface public String readDraft(){return getPreferences(MODE_PRIVATE).getString("draft","");}
  @JavascriptInterface public boolean saveDraft(String j){if(j==null||j.length()>1000000)return false;try{new JSONObject(j);return getPreferences(MODE_PRIVATE).edit().putString("draft",j).commit();}catch(Exception e){return false;}}
  @JavascriptInterface public String readJournal(){return getPreferences(MODE_PRIVATE).getString("daily-journal-v1","");}
  @JavascriptInterface public boolean saveJournal(String v){
   if(v==null||v.length()>12000000)return false;
   try{JSONObject o=new JSONObject(v);if(o.optInt("version")!=1||!o.optString("activeDay").matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")||o.optJSONObject("days")==null)return false;
    return getPreferences(MODE_PRIVATE).edit().putString("daily-journal-v1",v).commit();
   }catch(Exception e){return false;}
  }
  @JavascriptInterface public String discovery(){return TaskNavigator.result;}
  @JavascriptInterface public String nativeFixtureReport(){return FixtureActivity.lastReport;}
  @JavascriptInterface public String actualFixtureReport(){return TransferFixtureActivity.report;}
  @JavascriptInterface public void runActualFixture(){runOnUiThread(()->{
   if(TaskNavigator.current==null){note("Включи службу ShiftFlow в специальных возможностях.");return;}
   String run=java.util.UUID.randomUUID().toString();
   if(!TaskNavigator.current.beginActualFixture(run)){note("Сначала заверши текущую операцию.");return;}
   try{startActivity(new Intent(MainActivity.this,TransferFixtureActivity.class).putExtra("run",run));}
   catch(Exception e){TaskNavigator.current.cancelActualFixture();note("Не удалось открыть стенд.");}
  });}
  @JavascriptInterface public void runNativeFixture(){runOnUiThread(()->{
   if(TaskNavigator.current==null){note("Для теста включи ранее настроенную службу ShiftFlow в специальных возможностях.");return;}
   String run=java.util.UUID.randomUUID().toString();
   if(!TaskNavigator.current.beginFixture(run)){note("Тест недоступен: дождись завершения текущей проверки.");return;}
   try{startActivity(new Intent(MainActivity.this,FixtureActivity.class).putExtra("fixtureRun",run));}
   catch(Exception e){TaskNavigator.current.cancelFixture();note("Не удалось запустить тестовый стенд.");}
  });}
  @JavascriptInterface public boolean transferScreenReady(){return TaskNavigator.screenReady(MainActivity.this);}
  @JavascriptInterface public String readTransferCheckpoint(){return getPreferences(MODE_PRIVATE).getString("transfer-checkpoint-v1","");}
  @JavascriptInterface public boolean saveTransferCheckpoint(String raw){
   if(raw==null||raw.length()>2048)return false;
   try{if(!raw.isEmpty()){JSONObject c=new JSONObject(raw);if(!c.optString("day").matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")||c.optInt("cursor",-1)<0||c.optInt("total",-1)<c.optInt("cursor")||c.optInt("total")>660)return false;}
    return getPreferences(MODE_PRIVATE).edit().putString("transfer-checkpoint-v1",raw).commit();
   }catch(Exception e){return false;}
  }
  @JavascriptInterface public boolean liveEnabled(){return Deployment.LIVE_ENABLED;}
  @JavascriptInterface public String transferHold94(){return TaskNavigator.accessHold94(MainActivity.this);}
  @JavascriptInterface public void reviewAccessHold94(){runOnUiThread(()->{
   String hold=TaskNavigator.accessHold94(MainActivity.this);if(hold.isEmpty()){note("Остановки по доступу нет.");return;}
   if(TaskNavigator.current!=null&&TaskNavigator.current.busy()){note("Сначала заверши текущую проверку.");return;}
   new AlertDialog.Builder(MainActivity.this).setTitle("Проверка доступа").setMessage(TransferAccessPolicy94.message(hold)+"\n\nСнимать остановку можно только после восстановления доступа в QVALON и подтверждения администратором допустимости автоматизации. Если ограничение действует, не повторяй перенос.").setNegativeButton("Оставить остановку",null).setPositiveButton("Доступ разрешён",(dialog,which)->{if(!TaskNavigator.releaseAccessHold94(MainActivity.this)){note("Остановку снять не удалось.");return;}if(web!=null)web.evaluateJavascript("if(window.nativeReturned)window.nativeReturned()",null);note("Остановка снята. Новая сверка запускается только вручную.");}).show();
  });}
  @JavascriptInterface public boolean actualTransferBusy(){return TaskNavigator.current!=null&&TaskNavigator.current.actualBusy();}
  @JavascriptInterface public String actualTransferProgress93(){TaskNavigator service=TaskNavigator.current;return service==null?"{\"status\":\"idle\"}":service.actualProgress93();}
  @JavascriptInterface public String actualTransferState(String d,String r,String e,String p,String id){return BatchTransfer.status(MainActivity.this,d,r,e,p,id);}
  @JavascriptInterface public void startActualTransfer(String payload){runOnUiThread(()->{
   String hold94=TaskNavigator.accessHold94(MainActivity.this);if(!hold94.isEmpty()){transferStartError(TransferAccessPolicy94.message(hold94));return;}
   if(!Deployment.LIVE_ENABLED){transferStartError("Демо: рабочий QVALON отключён.");return;}
   if(!TaskNavigator.screenReady(MainActivity.this)){transferStartError("Телефон заблокирован. Разблокируй и продолжи.");return;}
   if(TaskNavigator.current==null){transferStartError("Включи службу ShiftFlow в специальных возможностях.");return;}
   if(TaskNavigator.current.busy()){transferStartError("Уже выполняется операция.");return;}
   BatchTransfer transfer=null;
   try{
    transfer=BatchTransfer.fromSaved(MainActivity.this,payload,getPreferences(MODE_PRIVATE).getString("daily-journal-v1",""));
    Intent launch=getPackageManager().getLaunchIntentForPackage(TARGET);if(launch==null)throw new IllegalStateException("QVALON недоступен");
    JSONObject request95=new JSONObject(payload);
    if(!TaskNavigator.current.beginActual(transfer,request95.optString("queueSession95"),request95.optInt("queueIndex95",-1)))throw new IllegalStateException("Операция занята");
    startActivity(launch);
   }catch(Exception e){if(transfer!=null&&(TaskNavigator.current==null||!TaskNavigator.current.abortLaunch93(transfer,e.getMessage()==null?"Не удалось открыть QVALON":e.getMessage())))transfer.fail(e.getMessage());transferStartError(e.getMessage()==null?"Не удалось начать перенос":e.getMessage());}
  });}
  @JavascriptInterface public String sourceRecoveryState(){return BatchTransfer.recoveryStatus(MainActivity.this);}
  @JavascriptInterface public void restoreSourceRecord(){runOnUiThread(()->{
   String hold94=TaskNavigator.accessHold94(MainActivity.this);if(!hold94.isEmpty()){note(TransferAccessPolicy94.message(hold94));return;}
   if(!Deployment.LIVE_ENABLED){note("Демо: рабочий QVALON отключён.");return;}
   if(TaskNavigator.current==null){note("Включи службу ShiftFlow в специальных возможностях.");return;}
   if(TaskNavigator.current.busy()){note("Уже выполняется операция.");return;}
   BatchTransfer transfer=null;
   try{
    transfer=BatchTransfer.restoreSource(MainActivity.this);
    Intent launch=getPackageManager().getLaunchIntentForPackage(TARGET);if(launch==null)throw new IllegalStateException("QVALON недоступен");
    if(!TaskNavigator.current.beginActual(transfer))throw new IllegalStateException("Операция занята");
    startActivity(launch);
   }catch(Exception e){if(transfer!=null&&(TaskNavigator.current==null||!TaskNavigator.current.abortLaunch93(transfer,e.getMessage()==null?"Не удалось открыть QVALON":e.getMessage())))transfer.fail(e.getMessage());note(e.getMessage()==null?"Не удалось начать восстановление":e.getMessage());}
  });}
  @JavascriptInterface public String newBatchId(){return "local/"+java.util.UUID.randomUUID().toString();}
  @JavascriptInterface public void copyField(String label,String value){
   if(label==null||value==null||label.length()>160||value.length()>160||value.trim().isEmpty())return;
   runOnUiThread(()->{
    android.content.ClipboardManager c=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
    if(c==null)return;
    c.setPrimaryClip(ClipData.newPlainText("ShiftFlow",value));
    android.widget.Toast.makeText(MainActivity.this,"Значение скопировано. Вставь только в соответствующее поле.",android.widget.Toast.LENGTH_SHORT).show();
   });
  }
  @JavascriptInterface public void openQvalon(){runOnUiThread(()->openTarget());}
  @JavascriptInterface public void importJson(){runOnUiThread(()->{try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("application/json").addCategory(Intent.CATEGORY_OPENABLE),10);}catch(Exception e){note("Не удалось открыть выбор файла.");}});}
  @JavascriptInterface public void exportJson(String filename,String json){runOnUiThread(()->{if(json==null||json.length()>24000000){note("Архив слишком большой для экспорта.");return;}pendingExport=json;try{startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/json").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,filename.replaceAll("[^A-Za-z0-9_.-]","_")),11);}catch(Exception e){pendingExport=null;note("Не удалось открыть сохранение файла.");}});}
  @JavascriptInterface public void discover(String payload){runOnUiThread(()->{
   String hold94=TaskNavigator.accessHold94(MainActivity.this);if(!hold94.isEmpty()){note(TransferAccessPolicy94.message(hold94));return;}
   if(!Deployment.LIVE_ENABLED){note("Демо: рабочий QVALON отключён.");return;}
   final JSONObject t;try{t=new JSONObject(payload);ZonedDateTime now=ZonedDateTime.now(ZoneId.of("Europe/Moscow"));String day=now.toLocalDate().toString();if(!Deployment.RESTAURANT_ID.equals(t.getString("restaurant"))||!day.concat("T00:01").equals(t.getString("start"))||!day.concat("T23:59").equals(t.getString("deadline"))||t.getString("executor").trim().isEmpty()||now.toLocalTime().isBefore(LocalTime.of(0,1)))throw new Exception();}catch(Exception e){note("План не соответствует сегодняшней задаче.");return;}
   if(TaskNavigator.current==null){new AlertDialog.Builder(MainActivity.this).setTitle("Разрешение Android").setMessage("Один раз включи сервис ShiftFlow — изолированный стенд в специальных возможностях. Он только читает и открывает назначенную карточку. После включения вернись сюда и нажми поиск.").setPositiveButton("Открыть настройки",(d,i)->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))).setNegativeButton("Не сейчас",null).show();return;}
   if(TaskNavigator.current.busy()){note("Уже выполняется операция.");return;}
   TaskNavigator.current.begin(t);openTarget();
  });}
 }
}
