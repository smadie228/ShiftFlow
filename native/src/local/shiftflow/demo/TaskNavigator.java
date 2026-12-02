package local.shiftflow.demo;
import android.accessibilityservice.*;
import android.view.accessibility.*;
import android.content.Intent;
import android.graphics.*;
import android.os.*;
import org.json.*;
import java.util.*;
import java.time.*;
import java.time.format.DateTimeFormatter;

public final class TaskNavigator extends AccessibilityService{
 static volatile TaskNavigator current;
 static volatile String result="{\"status\":\"idle\"}";
 private final Handler h=new Handler(Looper.getMainLooper());
 private static final String PKG=MainActivity.TARGET,TITLE="Рутина - Продукты (UTC+03 Europe/Moscow)";
 private JSONObject target;
 private LocalDate searchDate;
 private String day,executor,taskId="",responseId="",status="",expandedId="",product="";
 private int productCount=-1,productRequired=-1;
 private JSONArray liveFields=new JSONArray();
 private boolean readbackComplete=false;
 private boolean leaveOpen=false;
 private FixtureRunner fixtureRunner;
 private volatile BatchTransfer writer;
 private ActualFixtureRunner actualFixture;
 private boolean startingWork,readbackReopened;
 private int transientWindow;
 private long foreignSince96=-1,nextTick96=-1,eventFloor96;
 private boolean eventWake96;
 private final TransferTiming96.Wait screenWait96=new TransferTiming96.Wait();
 private String headerScroll96="";
 private final java.util.IdentityHashMap<AccessibilityNodeInfo,List<AccessibilityNodeInfo>> scanCache96=new java.util.IdentityHashMap<>();
 private boolean scanning96;
 private void schedule96(long delay,boolean wake){
  if(!running)return;
  h.removeCallbacks(tick);
  long now=SystemClock.uptimeMillis();
  nextTick96=now+delay;eventFloor96=now+Math.min(delay,TransferTiming96.OBSERVE_MIN_MS);eventWake96=wake;
  h.postAtTime(tick,nextTick96);
 }
 private void schedule96(long delay){schedule96(delay,false);}
 private void clearWait96(){screenWait96.reset();headerScroll96="";}
 private void continue96(){clearWait96();schedule96(120);}
 private void await96(String key,long limit,String reason){
  if(screenWait96.expired(key,SystemClock.elapsedRealtime(),limit)){finish(false,reason);return;}
  schedule96(650,true);
 }
 private boolean metadataComplete96(AccessibilityNodeInfo r){
  return !text(find(r,"detailTaskName")).trim().isEmpty()&&!text(find(r,"detailDateStart")).trim().isEmpty()&&!text(find(r,"detailDateDeadline")).trim().isEmpty();
 }
 private void awaitHeader96(AccessibilityNodeInfo r,String key,String reason){
  if(metadataComplete96(r)){finish(false,reason);return;}
  long now=SystemClock.elapsedRealtime();
  if(screenWait96.expired(key,now,TransferTiming96.OPEN_MS)){finish(false,reason);return;}
  String viewport=taskViewport(r)+productViewport95(r)+text(find(r,"detailDateStart"))+":"+text(find(r,"detailDateDeadline"));
  if(!viewport.equals(headerScroll96)&&scrolls<3){headerScroll96=viewport;scrolls++;swipe(r,false);schedule96(650);return;}
  schedule96(650,true);
 }
 private int stage,steps,backs,scrolls,loading,tabTries;
 private boolean refreshed,cleared,atTop;
 private volatile boolean running;
 private volatile String progress93="{\"status\":\"idle\"}";
 private int searchRound=1,stationary=0;
 private String lastViewport="";
 private long started,lockedSince;
 private VerifiedRoute95.Hint routeHint95,resumeRoute95;
 private String queueSession95="";
 private int queueIndex95=-1,routeWait95=0,routeScroll95=0;
 private long routeVerifiedAt95=-1;
 private boolean routeBack95=false;
 private final TransferPace.ControlGate openingGate951=new TransferPace.ControlGate();
 private boolean openOnce951(String key,String reason){return openingGate951.allow(key,SystemClock.elapsedRealtime(),reason);}
 private boolean tabSelected951(AccessibilityNodeInfo marker){
  if(marker==null||!marker.isVisibleToUser())return false;
  if(marker.isSelected()||marker.isChecked())return true;
  AccessibilityNodeInfo p=marker.getParent();if(p==null)return false;
  int tabs=0;for(AccessibilityNodeInfo n:all(p))if(desc(n).startsWith("tab"))tabs++;
  if(tabs!=1)return false;
  if(p.isSelected()||p.isChecked())return true;
  for(AccessibilityNodeInfo n:all(p))if(n.isVisibleToUser()&&"Все".equals(text(n).trim())&&(n.isSelected()||n.isChecked()))return true;
  return false;
 }
 private VerifiedRoute95.ProductScan productScan95=new VerifiedRoute95.ProductScan();
 static boolean screenReady(android.content.Context c){
  android.os.PowerManager pm=(android.os.PowerManager)c.getSystemService(android.content.Context.POWER_SERVICE);
  android.app.KeyguardManager km=(android.app.KeyguardManager)c.getSystemService(android.content.Context.KEYGUARD_SERVICE);
  return pm!=null&&km!=null&&pm.isInteractive()&&!km.isKeyguardLocked()&&!km.isDeviceLocked();
 }
 private final Set<String> visited=new HashSet<>();
 private final Runnable tick=()->step();
 @Override protected void onServiceConnected(){
  super.onServiceConnected();
  AccessibilityServiceInfo cfg=getServiceInfo();
  if(cfg!=null){
   cfg.flags|=AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS|AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS;
   setServiceInfo(cfg);
  }
  current=this;
 }
 @Override public void onAccessibilityEvent(AccessibilityEvent e){
  if(!running||!eventWake96||e==null||e.getPackageName()==null||!PKG.contentEquals(e.getPackageName()))return;
  int type=e.getEventType();
  if(type!=AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED&&type!=AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED&&type!=AccessibilityEvent.TYPE_VIEW_SCROLLED)return;
  long due=TransferTiming96.eventDue(SystemClock.uptimeMillis(),nextTick96,eventFloor96,true);
  if(due>=0&&due<nextTick96){h.removeCallbacks(tick);nextTick96=due;eventWake96=false;h.postAtTime(tick,due);}
 }
 @Override public void onInterrupt(){cancelActualFixture();cancelFixture();finish(false,"Поиск прерван");}
 boolean busy(){return running||fixtureRunner!=null&&fixtureRunner.isRunning()||actualFixture!=null&&actualFixture.running();}
 boolean beginActualFixture(String run){
  if(busy())return false;try{actualFixture=new ActualFixtureRunner(this,run);actualFixture.begin();return true;}catch(Exception e){return false;}
 }
 boolean isActualFixture(String run){return actualFixture!=null&&actualFixture.running(run);}
 void cancelActualFixture(){if(actualFixture!=null)actualFixture.cancel();}
 boolean actualBusy(){return running&&writer!=null;}
 String actualProgress93(){return actualBusy()?progress93:"{\"status\":\"idle\"}";}
 boolean abortLaunch93(BatchTransfer transfer,String reason){
  if(transfer==null||writer!=transfer||!running)return false;
  finish(false,reason);return true;
 }
 private void publishProgress93(){
  if(!actualBusy()){progress93="{\"status\":\"idle\"}";return;}
  try{JSONObject p=new JSONObject();p.put("status",lockedSince!=0?"paused":"running");p.put("stage",stage);p.put("message",stage==9?"Проверяю открытую карточку":stage<5?"Поиск и проверка задачи":stage==5?"Открываю: "+product:writer.phaseText);p.put("elapsedMs",Math.max(0,(lockedSince!=0?lockedSince:SystemClock.elapsedRealtime())-started));progress93=p.toString();}catch(Exception ignored){}
 }

 boolean beginActual(BatchTransfer transfer)throws Exception{return beginActual(transfer,"",-1);}
 boolean beginActual(BatchTransfer transfer,String session,int index)throws Exception{
  if(!Deployment.LIVE_ENABLED)throw new IllegalStateException("Демонстрационный режим");
  if(busy())return false;
  String hold=accessHold94(this);if(!hold.isEmpty())throw new IllegalStateException(TransferAccessPolicy94.message(hold));
  VerifiedRoute95.Hint previous=routeHint95;
  transfer.preflight();begin(transfer.target());writer=transfer;
  if(VerifiedRoute95.validSession(session)&&index>=0&&index<660&&!transfer.recovery()){
   queueSession95=session;queueIndex95=index;
   if(previous!=null&&previous.eligible(session,index,transfer.day,transfer.restaurant,transfer.executor,SystemClock.elapsedRealtime())&&transfer.routeReuseAllowed95(previous.task,previous.response)){
    resumeRoute95=previous;stage=9;routeVerifiedAt95=previous.verifiedAt;
   }
  }
  publishProgress93();return true;
 }
 boolean beginFixture(String run){
  if(busy())return false;
  try{fixtureRunner=new FixtureRunner(this,run);fixtureRunner.begin();return true;}catch(Exception e){return false;}
 }
 boolean isFixtureRun(String run){return fixtureRunner!=null&&fixtureRunner.isRunning(run);}
 void cancelFixture(){if(fixtureRunner!=null)fixtureRunner.cancel();}
 @Override public void onDestroy(){cancelActualFixture();cancelFixture();if(writer!=null)writer.fail("Служба остановлена");running=false;h.removeCallbacks(tick);if(current==this)current=null;super.onDestroy();}
 static String accessHold94(android.content.Context c){
  try{if(!emergencyHold94.isEmpty())return emergencyHold94;String v=c.getSharedPreferences("transfer-access-hold-v1",android.content.Context.MODE_PRIVATE).getString("reason","");return v.isEmpty()||TransferAccessPolicy94.known(v)?v:"storage";}catch(Exception e){return "storage";}
 }
 static boolean releaseAccessHold94(android.content.Context c){
  try{boolean ok=c.getSharedPreferences("transfer-access-hold-v1",android.content.Context.MODE_PRIVATE).edit().remove("reason").remove("at").commit();if(ok)emergencyHold94="";return ok;}catch(Exception e){return false;}
 }
 private static volatile String emergencyHold94="";
 private String detectAccessHold94(AccessibilityNodeInfo root){
  for(AccessibilityNodeInfo node:all(root)){
   if(!node.isVisibleToUser()||node.isEditable()||node.getPackageName()==null||!PKG.contentEquals(node.getPackageName()))continue;
   String kind=TransferAccessPolicy94.classify(text(node));if(!kind.isEmpty())return kind;
  }
  return "";
 }
 private void stopForAccess94(String kind){
  emergencyHold94=kind;
  try{if(getSharedPreferences("transfer-access-hold-v1",MODE_PRIVATE).edit().putString("reason",kind).putLong("at",System.currentTimeMillis()).commit())emergencyHold94="";}catch(Exception ignored){}
  finish(false,TransferAccessPolicy94.message(kind));
 }
 void begin(JSONObject t){
  String hold=accessHold94(this);if(!hold.isEmpty()||!emergencyHold94.isEmpty())throw new IllegalStateException(TransferAccessPolicy94.message(hold.isEmpty()?emergencyHold94:hold));
  if(!Deployment.LIVE_ENABLED)throw new IllegalStateException("Демонстрационный режим");
  clearWait96();foreignSince96=-1;nextTick96=-1;eventWake96=false;openingGate951.reset();routeHint95=null;resumeRoute95=null;queueSession95="";queueIndex95=-1;routeVerifiedAt95=-1;routeBack95=false;routeWait95=routeScroll95=0;productScan95=new VerifiedRoute95.ProductScan();
  cancelFixture();h.removeCallbacks(tick);writer=null;startingWork=false;readbackReopened=false;transientWindow=0;target=t;searchDate=LocalDate.now(ZoneId.of("Europe/Moscow"));day=searchDate.format(DateTimeFormatter.ofPattern("dd.MM.yy",Locale.ROOT));searchRound=1;stationary=0;lastViewport="";executor=t.optString("executor").trim();product=t.optString("product","").trim();productCount=productRequired=-1;liveFields=new JSONArray();readbackComplete=false;leaveOpen=t.optBoolean("leaveOpen",false);taskId="";responseId="";status="";expandedId="";stage=steps=backs=scrolls=loading=tabTries=0;refreshed=cleared=atTop=false;visited.clear();started=SystemClock.elapsedRealtime();lockedSince=0;running=true;result="{\"status\":\"running\"}";schedule96(1200,true);
 }
 private void finish(boolean ok,String msg){
  if(!running)return;running=false;eventWake96=false;nextTick96=-1;h.removeCallbacks(tick);if(writer!=null&&!writer.saved){writer.fail(msg);if(writer.started)msg="Результат переноса не подтверждён. При повторном нажатии будет выполнена сверка. "+msg;}try{
   JSONObject r=new JSONObject();r.put("status",ok?"verified":"error");r.put("message",msg);r.put("target",target);r.put("taskId",taskId);r.put("responseId",responseId);r.put("responseStatus",status);r.put("verifiedAt",System.currentTimeMillis());r.put("productName",product);r.put("productCount",productCount);r.put("productRequired",productRequired);r.put("liveFields",liveFields);r.put("readbackComplete",readbackComplete);r.put("searchRound",searchRound);r.put("stage",stage);result=r.toString();
  }catch(Exception e){result="{\"status\":\"error\"}";}
  routeHint95=null;
  if(ok&&writer!=null&&writer.saved&&VerifiedRoute95.validSession(queueSession95)&&queueIndex95>=0&&routeVerifiedAt95>=0&&VerifiedRoute95.distinctIds(taskId,responseId)){
   routeHint95=new VerifiedRoute95.Hint(queueSession95,queueIndex95,writer.day,writer.restaurant,writer.executor,taskId,responseId,product,routeVerifiedAt95);
  }
  resumeRoute95=null;writer=null;
  progress93="{\"status\":\"idle\"}";
  if((!ok||!leaveOpen)&&screenReady(this))try{startActivity(new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP|Intent.FLAG_ACTIVITY_CLEAR_TOP));}catch(Exception e){}
 }
 private static String text(AccessibilityNodeInfo n){return n==null||n.getText()==null?"":n.getText().toString();}
 private static String number(String v){return v==null?"":v.replaceAll("[^0-9]","");}
 private static String desc(AccessibilityNodeInfo n){return n==null||n.getContentDescription()==null?"":n.getContentDescription().toString();}
 private static void walk(AccessibilityNodeInfo n,List<AccessibilityNodeInfo> a){if(n==null)return;a.add(n);for(int i=0;i<n.getChildCount()&&a.size()<1800;i++)walk(n.getChild(i),a);}
 private List<AccessibilityNodeInfo> all(AccessibilityNodeInfo n){
  if(scanning96&&n!=null){List<AccessibilityNodeInfo> found=scanCache96.get(n);if(found!=null)return found;}
  List<AccessibilityNodeInfo>a=new ArrayList<>();walk(n,a);
  if(scanning96&&n!=null&&scanCache96.size()<128)scanCache96.put(n,a);
  return a;
 }
 private AccessibilityNodeInfo find(AccessibilityNodeInfo root,String d){for(AccessibilityNodeInfo n:all(root))if(d.equals(desc(n)))return n;return null;}
 private static boolean hasId(AccessibilityNodeInfo n,String id){
  if(n==null||n.getPackageName()==null||!PKG.contentEquals(n.getPackageName()))return false;
  String r=n.getViewIdResourceName();return (PKG+":id/"+id).equals(r)||id.equals(r);
 }
 private AccessibilityNodeInfo findId(AccessibilityNodeInfo root,String id){for(AccessibilityNodeInfo n:all(root))if(hasId(n,id))return n;return null;}
 private boolean hasExact(AccessibilityNodeInfo root,String value){for(AccessibilityNodeInfo n:all(root))if(n.isVisibleToUser()&&value.equals(text(n).trim()))return true;return false;}
 private static boolean validValue(String value,String type){
  try{
   if("number".equals(type))return !value.trim().isEmpty()&&Double.isFinite(Double.parseDouble(value.replace(',','.')))&&Double.parseDouble(value.replace(',','.'))>=0;
   DateTimeFormatter date=DateTimeFormatter.ofPattern("dd.MM.uuuu").withResolverStyle(java.time.format.ResolverStyle.STRICT);
   if("date".equals(type)){LocalDate.parse(value,date);return true;}
   if("datetime-local".equals(type)){LocalDateTime.parse(value,DateTimeFormatter.ofPattern("dd.MM.uuuu HH:mm").withResolverStyle(java.time.format.ResolverStyle.STRICT));return true;}
   return "text".equals(type)&&!value.trim().isEmpty()&&value.length()<161;
  }catch(Exception e){return false;}
 }
 private AccessibilityNodeInfo ancestor(AccessibilityNodeInfo n,String d){for(int i=0;n!=null&&i<5;i++,n=n.getParent())if(find(n,d)!=null)return n;return null;}
 private AccessibilityNodeInfo singleScope(AccessibilityNodeInfo n,String key,String required){
  for(int i=0;n!=null&&i<7;i++,n=n.getParent()){
   int keys=0,requirements=0;
   for(AccessibilityNodeInfo a:all(n)){if(key.equals(desc(a)))keys++;if(required.equals(desc(a)))requirements++;}
   if(keys>1||requirements>1)return null;
   if(keys==1&&requirements==1)return n;
  }
  return null;
 }
 private AccessibilityNodeInfo cardScope(AccessibilityNodeInfo n){
  AccessibilityNodeInfo card=singleScope(n,"taskTitle","taskNumber");
  return card!=null&&find(card,"taskCard")!=null&&find(card,"taskDeadline")!=null?card:null;
 }
 private static Rect box(AccessibilityNodeInfo n){Rect r=new Rect();n.getBoundsInScreen(r);return r;}

 // QVALON exposes a semantic marker and a nonclickable label as siblings.
 // Only the uniquely scoped, enabled and visible action container may be used.
 private static boolean liveTarget(AccessibilityNodeInfo n){
  return n!=null&&n.isEnabled()&&n.isVisibleToUser()&&n.getPackageName()!=null&&PKG.contentEquals(n.getPackageName());
 }
 private static int[] bounds(AccessibilityNodeInfo n){Rect b=box(n);return new int[]{b.left,b.top,b.right,b.bottom};}
 private AccessibilityNodeInfo workAction(AccessibilityNodeInfo root,String currentStatus){
  List<AccessibilityNodeInfo> markers=new ArrayList<>(),labels=new ArrayList<>();
  for(AccessibilityNodeInfo n:all(root)){
   if(!n.isVisibleToUser())continue;
   if("detailButtonAction".equals(desc(n)))markers.add(n);
   if(WorkActionPolicy.label(text(n)))labels.add(n);
  }
  if(markers.size()!=1||labels.size()!=1)return null;
  AccessibilityNodeInfo marker=markers.get(0),label=labels.get(0),parent=marker.getParent();
  if(parent==null)return null;
  int scoped=0;for(AccessibilityNodeInfo n:all(parent))if(n.isVisibleToUser()&&WorkActionPolicy.label(text(n)))scoped++;
  if(!WorkActionPolicy.eligible(currentStatus,markers.size(),labels.size(),scoped,liveTarget(root)&&liveTarget(marker)&&liveTarget(parent)&&liveTarget(label),parent.isClickable(),bounds(root),bounds(marker),bounds(parent),bounds(label)))return null;
  return parent;
 }

 private boolean click(AccessibilityNodeInfo n){for(int i=0;n!=null&&i<4;i++,n=n.getParent())if(n.isClickable()&&n.isEnabled()&&n.isVisibleToUser())return n.performAction(AccessibilityNodeInfo.ACTION_CLICK);return false;}
 private boolean tapKnown(AccessibilityNodeInfo n){if(n==null||!n.isVisibleToUser()||!n.isEnabled())return false;if(click(n))return true;Rect q=box(n);if(q.width()<10||q.height()<10)return false;return gesture(q.centerX(),q.centerY(),q.centerX(),q.centerY(),60);}
 private boolean gesture(float x,float y,float x2,float y2,long ms){Path p=new Path();p.moveTo(x,y);p.lineTo(x2,y2);return dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(p,0,ms)).build(),null,null);}
 private boolean swipe(AccessibilityNodeInfo root,boolean down){Rect r=box(root);if(r.width()<100||r.height()<300)return false;float x=r.centerX(),a=r.top+r.height()*.80f,b=r.top+r.height()*.38f;return down?gesture(x,a,x,b,400):gesture(x,b,x,a,400);}
 private List<AccessibilityNodeInfo> todayMatches(AccessibilityNodeInfo r){
  List<AccessibilityNodeInfo> matches=new ArrayList<>();
  for(AccessibilityNodeInfo n:all(r)){
   if(!"taskTitle".equals(desc(n))||!RoutineSearchPolicy.sameTitle(text(n))||!n.isVisibleToUser())continue;
   AccessibilityNodeInfo c=cardScope(n);
   if(c!=null&&RoutineSearchPolicy.matchesDeadline(text(find(c,"taskDeadline")),searchDate)&&!number(text(find(c,"taskNumber"))).isEmpty())matches.add(n);
  }
  return matches;
 }
 private boolean selectAll(AccessibilityNodeInfo r,boolean semantic){
  AccessibilityNodeInfo marker=find(r,"tabAll");
  if(marker==null||!marker.isVisibleToUser())return false;
  AccessibilityNodeInfo parent=marker.getParent();
  if(parent==null||!parent.isVisibleToUser()||!parent.isEnabled())return false;
  AccessibilityNodeInfo label=null;int tabs=0;
  for(AccessibilityNodeInfo n:all(parent)){
   if(desc(n).startsWith("tab"))tabs++;
   if("Все".equals(text(n).trim())&&n.isVisibleToUser())label=n;
  }
  if(tabs!=1||label==null){
   Rect mb=box(marker);label=null;int count=0;
   for(AccessibilityNodeInfo node:all(r)){
    if(!node.isVisibleToUser()||!"Все".equals(text(node).trim()))continue;
    Rect b=box(node);
    if(mb.contains(b)&&b.width()>30&&b.height()>20){label=node;count++;}
   }
   if(count!=1)return false;
   semantic=false;
  }
  Rect q=box(label),rbox=box(r);
  if(q.width()<30||q.height()<20||q.left<rbox.left||q.right>rbox.right)return false;
  if(semantic&&parent.isClickable()&&parent.performAction(AccessibilityNodeInfo.ACTION_CLICK))return true;
  return gesture(q.centerX(),q.centerY(),q.centerX(),q.centerY(),80);
 }
 private boolean loadingList(AccessibilityNodeInfo r){
  if(find(r,"buttonSync")==null)return true;
  for(AccessibilityNodeInfo n:all(r))if(n.isVisibleToUser()&&("android.widget.ProgressBar".contentEquals(n.getClassName())||text(n).startsWith("Синхронизация...")||text(n).startsWith("Синхронизация…")))return true;
  return false;
 }
 private boolean scrollableList(AccessibilityNodeInfo root,boolean forward){
  AccessibilityNodeInfo card=find(root,"taskCard");if(card==null)card=find(root,"responseCard");
  for(AccessibilityNodeInfo n=card;n!=null;n=n.getParent())if(n.isScrollable()&&n.isVisibleToUser()&&n.performAction(forward?AccessibilityNodeInfo.ACTION_SCROLL_FORWARD:AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD))return true;
  return swipe(root,forward);
 }
 private boolean exact(AccessibilityNodeInfo r){return RoutineSearchPolicy.sameTitle(text(find(r,"detailTaskName")))&&RoutineSearchPolicy.matchesStart(text(find(r,"detailDateStart")),searchDate)&&RoutineSearchPolicy.matchesDeadline(text(find(r,"detailDateDeadline")),searchDate);}
 private String taskViewport(AccessibilityNodeInfo root){
  StringBuilder b=new StringBuilder();
  for(AccessibilityNodeInfo node:all(root))if(node.isVisibleToUser()&&Arrays.asList("taskTitle","taskNumber","taskDeadline").contains(desc(node)))b.append(desc(node)).append(':').append(text(node)).append('@').append(box(node).top).append(';');
  return b.toString();
 }
 private void retryTaskSearch(String reason){
  if(writer!=null){finish(false,"Поиск не подтверждён. "+reason+" Проверь связь и задачу вручную. Автоматический повтор синхронизации отменён.");return;}
  if(!RoutineSearchPolicy.canRetry(searchRound)){
   finish(false,"Не найдена рутина за "+day+" (МСК) после "+searchRound+" циклов поиска. "+reason+" Проверь наличие сегодняшней задачи в QVALON.");return;
  }
  searchRound++;stage=0;openingGate951.reset();loading=scrolls=tabTries=stationary=0;lastViewport="";refreshed=cleared=atTop=false;
  schedule96(2500);
 }
 private AccessibilityNodeInfo shop(AccessibilityNodeInfo r){for(AccessibilityNodeInfo n:all(r))if(text(n).contains(Deployment.RESTAURANT_LABEL))return n;return null;}
 private void later(){if(running)schedule96(650);}
 private boolean choose(AccessibilityNodeInfo card,String id){
  String e=text(find(card,"responseExecutorName")).replaceFirst("^Исполнители:\\s*","").trim();visited.add(id);
  if(!RoutineSearchPolicy.sameExecutor(e,executor))return false;
  responseId=id;status=text(find(card,"responseStatus"));AccessibilityNodeInfo sh=shop(card);
  if(sh==null||!("Новая".equals(status)||"В работе".equals(status))||!tapKnown(sh)){finish(false,"Карточка не подходит или недоступна");return true;}
  stage=4;scrolls=0;loading=0;clearWait96();schedule96(1100,true);return true;
 }
 private void step(){
  nextTick96=-1;eventWake96=false;scanCache96.clear();scanning96=true;
  try{stepInner93();}catch(Exception e){String m=e.getMessage();finish(false,m==null||m.isEmpty()?"Не удалось прочитать состояние QVALON. Повтори после сверки.":m);}
  finally{scanning96=false;scanCache96.clear();publishProgress93();}
 }
 private void fallbackRoute95(){
  openingGate951.reset();resumeRoute95=null;routeVerifiedAt95=-1;routeWait95=routeScroll95=0;stage=0;loading=scrolls=backs=tabTries=stationary=0;refreshed=cleared=atTop=false;lastViewport="";taskId=responseId=status=expandedId="";visited.clear();
  productScan95=new VerifiedRoute95.ProductScan();
 }
 private boolean conflictingExecutor95(AccessibilityNodeInfo root){
  for(AccessibilityNodeInfo n:all(root)){
   String marker=desc(n);
   if(!n.isVisibleToUser()||!("detailExecutorName".equals(marker)||"responseExecutorName".equals(marker)))continue;
   String e=text(n).replaceFirst("^Исполнители:\\s*","").trim();
   if(!e.isEmpty()&&!RoutineSearchPolicy.sameExecutor(e,executor))return true;
  }
  return false;
 }
 private boolean previousViewer95(AccessibilityNodeInfo root,String previous){
  AccessibilityNodeInfo bar=findId(root,"toolbar");
  return findId(root,"rvQuickSurveyQuestions")==null&&bar!=null&&hasExact(bar,previous)&&findId(root,"progressFill")!=null&&findId(root,"rvApplications")!=null;
 }
 private boolean resumeStep95(AccessibilityNodeInfo root){
  VerifiedRoute95.Hint hint=resumeRoute95;
  if(hint==null||SystemClock.elapsedRealtime()-hint.verifiedAt>VerifiedRoute95.MAX_AGE_MS){
   if(routeBack95){finish(false,"Проверка маршрута истекла после возврата. Нужна новая сверка.");return true;}
   fallbackRoute95();later();return true;
  }
  if(findId(root,"rvQuickSurveyQuestions")!=null){finish(false,"В QVALON открыт редактор. Сначала заверши его вручную.");return true;}
  String current=VerifiedRoute95.id(text(find(root,"detailTaskNumber")));
  boolean dates=exact(root),restaurant=shop(root)!=null,inWork="В работе".equals(RoutineSearchPolicy.normalized(text(find(root,"detailTaskStatus"))));
  if(VerifiedRoute95.responseMatches(hint,current,dates,restaurant,inWork,conflictingExecutor95(root))){
   taskId=hint.task;responseId=hint.response;status="В работе";resumeRoute95=null;stage=5;scrolls=loading=0;productScan95=new VerifiedRoute95.ProductScan();continue96();return true;
  }
  if(!current.isEmpty()&&current.equals(VerifiedRoute95.id(hint.response))){
   if(metadataComplete96(root)&&(!dates||conflictingExecutor95(root))){fallbackRoute95();later();return true;}
   if(metadataComplete96(root)){await96("warm-response",TransferTiming96.OPEN_MS,"Не подтверждены реквизиты ранее открытой карточки");return true;}
   awaitHeader96(root,"warm-response","Не подтверждены реквизиты ранее открытой карточки");
   return true;
  }
  if(!current.isEmpty()&&current.equals(VerifiedRoute95.id(hint.task))&&dates){
   taskId=hint.task;resumeRoute95=null;stage=3;scrolls=loading=0;visited.clear();continue96();return true;
  }
  if(previousViewer95(root,hint.product)){
   if(!routeBack95){routeBack95=true;if(!performGlobalAction(GLOBAL_ACTION_BACK)){finish(false,"Не удалось вернуться к проверенной карточке");return true;}clearWait96();schedule96(1000,true);return true;}
   await96("warm-back",TransferTiming96.OPEN_MS,"Не подтверждён выход из предыдущей позиции. Нужна ручная сверка.");return true;
  }
  if(routeBack95){await96("warm-back",TransferTiming96.OPEN_MS,"Карточка после возврата не подтверждена. Нужна ручная сверка.");return true;}
  if(++routeWait95<=3){later();return true;}
  fallbackRoute95();later();return true;
 }
 private String productViewport95(AccessibilityNodeInfo root){
  StringBuilder b=new StringBuilder();for(AccessibilityNodeInfo n:all(root))if(n.isVisibleToUser()&&"detailSurveyName".equals(desc(n)))b.append(text(n)).append('@').append(box(n).top).append(';');
  return b.toString();
 }
 private void stepInner93(){
  if(!running)return;
  if(!searchDate.equals(LocalDate.now(ZoneId.of("Europe/Moscow")))){finish(false,"Дата задачи изменилась");return;}
  if(writer!=null&&!screenReady(this)){
   if(lockedSince==0)lockedSince=SystemClock.elapsedRealtime();
   if(TransferPace.lockTimedOut(lockedSince,SystemClock.elapsedRealtime())){finish(false,"Пауза блокировки превысила 10 минут. Разблокируй и продолжи после сверки.");return;}
   schedule96(1000);return;
  }
  if(lockedSince!=0){long paused=Math.max(0,SystemClock.elapsedRealtime()-lockedSince);started+=paused;screenWait96.pause(paused);openingGate951.pause(paused);if(foreignSince96>=0)foreignSince96+=paused;if(writer!=null)writer.pauseWait96(paused);lockedSince=0;}
  if(++steps>(writer==null?500:1600)||SystemClock.elapsedRealtime()-started>(writer==null?120000:420000)){finish(false,"Время поиска/переноса за "+day+" (МСК) истекло. Этап "+stage+". Повтори после проверки связи.");return;}
  AccessibilityNodeInfo r=getRootInActiveWindow();
  if(r==null||r.getPackageName()==null||!PKG.contentEquals(r.getPackageName())){
   long now=SystemClock.elapsedRealtime();if(foreignSince96<0)foreignSince96=now;
   if(now-foreignSince96>=TransferTiming96.OPEN_MS){finish(false,"QVALON не вернулся на экран. Проверь приложение и продолжи после сверки.");return;}
   schedule96(650,true);return;
  }transientWindow=0;foreignSince96=-1;
  String restricted=detectAccessHold94(r);if(!restricted.isEmpty()){stopForAccess94(restricted);return;}
  try{
   if(stage==9){resumeStep95(r);return;}
   if(stage==0){
    if(findId(r,"rvQuickSurveyQuestions")!=null){finish(false,"В QVALON открыта форма редактирования. Заверши её вручную, затем повтори поиск.");return;}
    // A verified read-only product viewer may remain open from the previous lookup.
    if(findId(r,"progressFill")!=null&&findId(r,"rvApplications")!=null&&findId(r,"btnAdd")!=null&&backs<5){
     if(!openOnce951("viewer-back","Не подтверждён выход из просмотра партии")){later();return;}
     backs++;if(!performGlobalAction(GLOBAL_ACTION_BACK)){finish(false,"Не удалось выйти из просмотра партии");return;}schedule96(1000);return;
    }
    AccessibilityNodeInfo tab=find(r,"tabAll");
    if(tab!=null){
     if(!VerifiedRoute95.shouldOpenAll(tabSelected951(tab),!todayMatches(r).isEmpty(),tabTries>0)){stage=1;loading=0;later();return;}
     if(selectAll(r,true)){stage=1;loading=0;tabTries=1;schedule96(2200);return;}
     AccessibilityNodeInfo p=tab.getParent();if(p!=null&&p.getParent()!=null&&p.getParent().isScrollable()){
      if(!openOnce951("reveal-all","Вкладка «Все» не стала доступной")){later();return;}
      p.getParent().performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD);schedule96(1000);return;
     }
     if(++loading<=8){later();return;}
     finish(false,"Вкладка «Все» видна не полностью");return;
    }
    AccessibilityNodeInfo nav=findId(r,"navTasks");
    AccessibilityNodeInfo back=find(r,"detailButtonBack");
    if(back!=null&&backs<5){
     String id=number(text(find(r,"detailTaskNumber")));
     if(id.isEmpty()){if(++loading>12){finish(false,"Номер открытой карточки не подтверждён");return;}later();return;}
     if(!openOnce951("detail-back:"+id,"Возврат к списку не подтверждён")){later();return;}
     backs++;if(!tapKnown(back)){finish(false,"Не удалось вернуться к списку задач");return;}loading=0;later();return;
    }
    if(nav!=null&&nav.isClickable()&&nav.isVisibleToUser()){
     if(!openOnce951("nav-tasks","Раздел «Задачи» не открылся")){later();return;}
     if(!tapKnown(nav)){finish(false,"Не удалось открыть «Задачи»");return;}loading=0;later();return;
    }
    for(AccessibilityNodeInfo n:all(r))if(desc(n).startsWith("Задачи")&&n.isClickable()&&n.isVisibleToUser()){
     if(!openOnce951("nav-tasks","Раздел «Задачи» не открылся")){later();return;}
     if(!tapKnown(n)){finish(false,"Не удалось открыть «Задачи»");return;}loading=0;later();return;
    }
    for(AccessibilityNodeInfo n:all(r))if("android.widget.HorizontalScrollView".contentEquals(n.getClassName())&&n.isScrollable()){
     if(!openOnce951("horizontal-tabs","Вкладки не открылись")){later();return;}
     Rect q=box(n);gesture(q.right-35,q.centerY(),q.left+35,q.centerY(),400);schedule96(1000);return;
    }
    if(++loading<=16){later();return;}
    finish(false,"Не удалось определить экран QVALON. Открой главный экран и повтори поиск.");return;
   }
   if(stage==1){
    if(loadingList(r)){if(screenWait96.expired("sync",SystemClock.elapsedRealtime(),TransferTiming96.SYNC_MS)){retryTaskSearch("Синхронизация не завершилась.");return;}schedule96(650,true);return;}
    AccessibilityNodeInfo filter=find(r,"buttonClearFilters");
    if(filter!=null){
     if(cleared){if(++loading>12){finish(false,"Не удалось снять фильтр списка задач");return;}later();return;}
     if(!click(filter)){finish(false,"Не удалось снять фильтр списка задач");return;}
     cleared=true;loading=0;schedule96(1300);return;
    }
    if(!refreshed&&(writer==null||writer.requiresFreshSync()||searchRound>1)){
     AccessibilityNodeInfo sync=find(r,"buttonSync");
     if(sync==null||!tapKnown(sync)){retryTaskSearch("Не удалось запустить синхронизацию.");return;}
     refreshed=true;loading=0;clearWait96();schedule96(3000);return;
    }
    List<AccessibilityNodeInfo> m=todayMatches(r);
    if(m.isEmpty()){
     // Loading or an empty result never triggers another tab click or a navigation restart.
     if(find(r,"tabAll")==null){await96("list-return",TransferTiming96.OPEN_MS,"Список задач не вернулся после открытия. Новых действий не выполнялось.");return;}
     if(!refreshed){
      AccessibilityNodeInfo sync=find(r,"buttonSync");
      if(sync==null||!click(sync)){finish(false,"Не удалось синхронизировать задачи");return;}
      refreshed=true;loading=0;clearWait96();schedule96(3000);return;
     }
     if(find(r,"taskCard")==null){await96("empty-list",TransferTiming96.OPEN_MS,"Список задач пуст или не загрузился. Повтори после проверки связи.");return;}
    }
    loading=0;
    if(m.size()>1){finish(false,"Несколько одинаковых задач");return;}
    if(m.size()==1){AccessibilityNodeInfo c=cardScope(m.get(0));taskId=text(find(c,"taskNumber"));if(taskId.isEmpty()||!tapKnown(m.get(0))){finish(false,"Номер основной задачи не проверен");return;}stage=2;scrolls=0;clearWait96();schedule96(1000,true);return;}
    String viewport=taskViewport(r);
    if(!viewport.isEmpty()&&viewport.equals(lastViewport))stationary++;else stationary=0;
    lastViewport=viewport;
    if(!atTop){
     if(stationary<2&&scrolls++<16){scrollableList(r,false);later();return;}
     atTop=true;scrolls=stationary=0;lastViewport="";later();return;
    }
    if(stationary>=2||++scrolls>40){retryTaskSearch("Просмотрен список задач.");return;}
    scrollableList(r,true);later();return;
   }
   if(stage==2){
    String actual=number(text(find(r,"detailTaskNumber")));
    if(actual.isEmpty()||!number(taskId).equals(actual)){await96("main-task",TransferTiming96.OPEN_MS,"Не подтверждён номер открытой задачи");return;}
    if(!exact(r)){awaitHeader96(r,"main-header","Не совпадают название, дата начала или срок задачи");return;}
    stage=3;scrolls=0;loading=0;continue96();return;
   }
   if(stage==3){
    if(!expandedId.isEmpty()){
     boolean found=false;for(AccessibilityNodeInfo n:all(r))if("responseNumber".equals(desc(n))&&expandedId.equals(text(n))){
      found=true;AccessibilityNodeInfo c=singleScope(n,"responseNumber","responseStatus");if(find(c,"responseExecutorName")==null){await96("executor-expand",TransferTiming96.OPEN_MS,"Исполнитель не прочитан");return;}loading=0;String id=expandedId;expandedId="";if(choose(c,id))return;break;
     }if(!found){await96("executor-expand",TransferTiming96.OPEN_MS,"Карточка не вернулась после раскрытия исполнителя");return;}
    }
    for(AccessibilityNodeInfo n:all(r))if("responseNumber".equals(desc(n))&&!visited.contains(text(n))){
     AccessibilityNodeInfo c=singleScope(n,"responseNumber","responseStatus"),sh=shop(c);
     if(sh==null){visited.add(text(n));continue;}
     if(find(c,"responseExecutorName")!=null){if(choose(c,text(n)))return;continue;}
     Rect sb=box(sh);List<AccessibilityNodeInfo> arrows=new ArrayList<>();
     for(AccessibilityNodeInfo a:all(c)){
      if(!a.isClickable()||!a.isEnabled()||!a.isVisibleToUser()||!desc(a).isEmpty()||!text(a).isEmpty())continue;
      Rect ab=box(a);
      if(ab.left>=sb.right-3&&ab.top<=sb.centerY()&&ab.bottom>=sb.centerY()&&ab.width()>30&&ab.width()<sb.width()/2)arrows.add(a);
     }
     if(arrows.size()!=1){finish(false,"Стрелка исполнителя не определена однозначно");return;}
     expandedId=text(n);if(!tapKnown(arrows.get(0))){finish(false,"Не удалось раскрыть исполнителя");return;}clearWait96();schedule96(1100,true);return;
    }
    if(++scrolls>18){finish(false,"Рутина за "+day+" найдена, но исполнитель «"+executor+"» не найден для ресторана. Проверь исполнителя в настройках.");return;}scrollableList(r,true);later();return;
   }
   if(stage==4){
    String responseNow96=number(text(find(r,"detailTaskNumber")));
    if(responseNow96.isEmpty()||!responseNow96.equals(number(responseId))){await96("response-open",TransferTiming96.OPEN_MS,"Не подтверждена открытая карточка исполнителя");return;}
    if(!exact(r)){awaitHeader96(r,"response-header","Не совпадают название или даты карточки");return;}
    if(shop(r)==null){await96("response-shop",TransferTiming96.OPEN_MS,"Ресторан в открытой карточке не подтверждён");return;}
    if(!number(responseId).isEmpty()&&number(responseId).equals(number(text(find(r,"detailTaskNumber"))))&&exact(r)&&shop(r)!=null){
     if(writer!=null&&writer.recovery()&&(!"В работе".equals(status)||!writer.recoveryTask.equals(number(taskId))||!writer.recoveryResponse.equals(number(responseId)))){finish(false,"Исходная карточка не подтверждена");return;}
     if(writer!=null){
      String currentStatus=RoutineSearchPolicy.normalized(text(find(r,"detailTaskStatus")));
      if("В работе".equals(currentStatus)){
       status="В работе";loading=0;
      }else if(startingWork){
       await96("work-status",TransferTiming96.WORK_MS,"Не подтверждено взятие задачи в работу");return;
      }else if("Новая".equals(status)&&"Новая".equals(currentStatus)){
       AccessibilityNodeInfo action=workAction(r,currentStatus);
       if(action==null){await96("work-action",TransferTiming96.OPEN_MS,"Не удалось однозначно определить контейнер «В работу»");return;}
       // Set the once-only flag before dispatch: never repeat an uncertain activation.
       startingWork=true;loading=0;
       boolean clicked=action.performAction(AccessibilityNodeInfo.ACTION_CLICK);
       if(!clicked){
        Rect q=box(action);
        if(!gesture(q.centerX(),q.centerY(),q.centerX(),q.centerY(),80)){finish(false,"Не удалось активировать проверенное действие «В работу»");return;}
       }
       clearWait96();schedule96(1300,true);return;
      }else{
       if(currentStatus.isEmpty()){await96("response-status",TransferTiming96.OPEN_MS,"Статус карточки не подтверждён");return;}
       finish(false,"Статус карточки не подтверждён: "+currentStatus);return;
      }
     }
     if(product.isEmpty()){finish(true,"Найдена и проверена карточка. Записи не изменены.");return;}
     if(routeVerifiedAt95<0)routeVerifiedAt95=SystemClock.elapsedRealtime();productScan95=new VerifiedRoute95.ProductScan();stage=5;scrolls=0;loading=0;continue96();return;
    }
    await96("response-check",TransferTiming96.OPEN_MS,"Открытая карточка не подтверждена");return;
   }
   if(stage==5){
    String currentNumber=number(text(find(r,"detailTaskNumber")));
    if(currentNumber.isEmpty()){await96("product-response",TransferTiming96.OPEN_MS,"Номер карточки позиции не читается");return;}
    if(!currentNumber.equals(number(responseId))){finish(false,"Карточка изменилась во время поиска позиции");return;}
    List<AccessibilityNodeInfo> matches=new ArrayList<>();
    for(AccessibilityNodeInfo a:all(r))if("detailSurveyName".equals(desc(a))&&product.equals(text(a).trim())&&a.isVisibleToUser())matches.add(a);
    if(matches.size()>1){finish(false,"Несколько одинаковых позиций");return;}
    if(matches.size()==1){
     AccessibilityNodeInfo a=matches.get(0);
     for(int i=0;a!=null&&i<4;i++,a=a.getParent()){
      int names=0;Set<String> counts=new HashSet<>();
      for(AccessibilityNodeInfo b:all(a)){
       if("detailSurveyName".equals(desc(b)))names++;
       String val=text(b).trim();
       if(val.matches("\\d+\\s*/\\s*\\d+"))counts.add(val);
      }
      if(names>1)break;
      if(names==1&&counts.size()==1){
       String[] parts=counts.iterator().next().split("/");
       productCount=Integer.parseInt(parts[0].trim());productRequired=Integer.parseInt(parts[1].trim());
       if(productCount<0||productRequired<0||productCount>productRequired){finish(false,"Некорректный счётчик позиции");return;}
       if(writer!=null){
        writer.guardRecovery(taskId,responseId,productCount,productRequired,status);
        if(!"В работе".equals(status)){finish(false,"Карточка не в работе");return;}
        writer.beforeOpening(taskId,responseId,productCount,productRequired,status);
        if(!tapKnown(matches.get(0))){finish(false,"Не удалось открыть выбранный продукт");return;}
        stage=8;loading=0;clearWait96();schedule96(1000,true);return;
       }
       if(productCount==0){
        readbackComplete=true;
        if(leaveOpen){if(!tapKnown(matches.get(0))){finish(false,"Не удалось открыть позицию");return;}stage=7;loading=0;schedule96(1100);return;}
        finish(true,"Позиция найдена и пуста. Проверка без записи.");return;
       }
       if(productCount!=1){finish(true,"Несколько партий. Требуется ручная сверка всех записей.");return;}
       if(!tapKnown(matches.get(0))){finish(false,"Не удалось открыть сохранённую запись");return;}
       stage=6;loading=0;schedule96(1100);return;
      }
     }
     await96("product-counter",TransferTiming96.OPEN_MS,"Не удалось прочитать счётчик выбранной позиции");return;
    }
    String viewport95=productViewport95(r);
    if(viewport95.isEmpty()){await96("products-list",TransferTiming96.OPEN_MS,"Список продуктов не загрузился");return;}
    loading=0;int direction95=productScan95.next(viewport95);
    if(direction95==0){finish(false,"Выбранный продукт не найден после ограниченной проверки списка в обе стороны");return;}
    if(direction95==VerifiedRoute95.ProductScan.WAIT){later();return;}
    swipe(r,direction95>0);later();return;
   }
   if(stage==8){
    if(writer==null){finish(false,"Запрос переноса отсутствует");return;}
    if(writer.awaitingReadback()&&!readbackReopened&&number(responseId).equals(number(text(find(r,"detailTaskNumber"))))&&findId(r,"rvQuickSurveyQuestions")==null){
     List<AccessibilityNodeInfo> matches=new ArrayList<>();
     for(AccessibilityNodeInfo n:all(r))if("detailSurveyName".equals(desc(n))&&product.equals(text(n).trim())&&n.isVisibleToUser())matches.add(n);
     if(matches.size()==1){
      AccessibilityNodeInfo p=matches.get(0);
      for(int depth=0;p!=null&&depth<4;depth++,p=p.getParent()){
       int names=0;Set<String> counters=new HashSet<>();
       for(AccessibilityNodeInfo n:all(p)){if("detailSurveyName".equals(desc(n)))names++;String v=text(n).trim();if(v.matches("\\d+\\s*/\\s*\\d+"))counters.add(v);}
       if(names>1)break;
       if(names==1&&counters.size()==1){
        String[] v=counters.iterator().next().split("/");
        if(writer.expectedSavedCount(Integer.parseInt(v[0].trim()),Integer.parseInt(v[1].trim()))){
         readbackReopened=true;
         if(!tapKnown(matches.get(0))){finish(false,"Не удалось открыть сохранённую позицию для сверки. Повторного сохранения не было.");return;}
         schedule96(1100,true);return;
        }
        break;
       }
      }
     }
    }
    try{if(writer.step(r,productCount,productRequired,taskId,responseId,status)){finish(true,writer.recovery()?"Исходная запись восстановлена, поля прочитаны.":"Запись сверена в QVALON, значения подтверждены.");return;}}
    catch(Exception e){finish(false,e.getMessage()==null?"Этап переноса не подтверждён":e.getMessage());return;}
    schedule96(writer.nextDelay96());return;
   }
   if(stage==6||stage==7){
    AccessibilityNodeInfo toolbar=findId(r,"toolbar"),list=findId(r,"rvApplications"),progress=findId(r,"progressFill");
    // Some versions omit non-focusable layout nodes from the accessibility tree.
    // Validate the exact product header and counter even if those wrappers are absent.
    boolean titleOk=toolbar!=null?hasExact(toolbar,product):hasExact(r,product);
    String expected=productCount+"/"+productRequired;
    int matchingCounters=0;for(AccessibilityNodeInfo n:all(r))if(n.isVisibleToUser()&&expected.equals(text(n).replaceAll("\\s+","")))matchingCounters++;
    boolean countOk=progress!=null?expected.equals(text(progress).replaceAll("\\s+","")):matchingCounters==1&&hasExact(r,"Заполнено:");
    if(!titleOk||!countOk||findId(r,"rvQuickSurveyQuestions")!=null){
     if(++loading<26){schedule96(800);return;}
     finish(false,"Не подтверждены заголовок или счётчик позиции. Ничего не записано.");return;
    }
    if(stage==7){finish(true,"Пустая позиция открыта. Новая партия не создана.");return;}
    if(productCount!=1||productRequired!=1){finish(true,"Есть неполные или несколько партий. Требуется ручная сверка.");return;}
    JSONArray schema=target.optJSONArray("readSchema");
    if(schema==null||schema.length()==0||schema.length()>20){finish(true,"Не указана точная схема полей.");return;}
    if(findId(r,"tvIsDraft")!=null){finish(true,"Обнаружена незаполненная партия. Повторный ввод заблокирован.");return;}
    AccessibilityNodeInfo scope=list==null?r:list;
    if(list==null){finish(true,"Список сохранённых партий не найден.");return;}
    List<AccessibilityNodeInfo> outer=BatchTransfer.outerCards(list,PKG);
    if(outer.size()!=productRequired){finish(true,"Внешние карточки: "+outer.size()+" из "+productRequired+".");return;}
    scope=outer.get(0);
    JSONArray rows=new JSONArray();Set<String> labels=new HashSet<>();
    for(int i=0;i<schema.length();i++){
     JSONObject f=schema.getJSONObject(i);
     String name=f.getString("label"),type=f.getString("type");
     if(!labels.add(name)){finish(true,"Схема содержит повтор поля.");return;}
     List<AccessibilityNodeInfo> keys=new ArrayList<>();
     for(AccessibilityNodeInfo node:all(scope))if(node.isVisibleToUser()&&name.equals(text(node).trim()))keys.add(node);
     if(keys.size()!=1){finish(true,"Не удалось однозначно прочитать поле: "+name);return;}
     AccessibilityNodeInfo key=keys.get(0),value=null;
     // Prefer the documented native row structure.
     for(AccessibilityNodeInfo p=key;p!=null;p=p.getParent()){
      if(hasId(p,"llRow1")){value=findId(p,"tvRow1Value");break;}
      if(p==scope||hasId(p,"llApplication"))break;
     }
     // Strict fallback: a unique visible value to the right of the exact label,
     // aligned to the same row and valid for the expected data type.
     if(value==null){
      Rect kb=box(key);List<AccessibilityNodeInfo> candidates=new ArrayList<>();
      for(AccessibilityNodeInfo node:all(scope)){
       String v=text(node).trim();if(node==key||!node.isVisibleToUser()||!validValue(v,type))continue;
       Rect vb=box(node);
       if(vb.left>=kb.right&&Math.abs(vb.top-kb.top)<=Math.max(12,kb.height()/6)&&vb.width()>8)candidates.add(node);
      }
      if(candidates.size()==1)value=candidates.get(0);
     }
     String v=text(value).trim();
     if(value==null||!value.isVisibleToUser()||!validValue(v,type)){finish(true,"Значение поля не прочитано: "+name);return;}
     JSONObject row=new JSONObject();row.put("label",name);row.put("value",v);rows.put(row);
    }
    liveFields=rows;readbackComplete=true;
    finish(true,"Подтверждена 1 внешняя карточка; считаны "+rows.length()+" поля. Повторный ввод не выполнялся.");return;
   }
  }catch(Exception e){finish(false,"Не удалось безопасно проверить интерфейс QVALON");}
 }
}
