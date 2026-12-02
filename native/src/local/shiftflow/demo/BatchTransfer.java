package local.shiftflow.demo;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.accessibility.AccessibilityNodeInfo;
import org.json.*;
import java.time.*;
import java.time.format.*;
import java.util.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** User-initiated, one genuine new batch at a time. No generated inventory or date values. */
final class BatchTransfer {
 static final String PKG=MainActivity.TARGET, STORE="actual-transfer-ledger-v1";
 static final ZoneId MSK=ZoneId.of("Europe/Moscow");
 static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("dd.MM.uuuu",Locale.ROOT).withResolverStyle(ResolverStyle.STRICT);
 static final DateTimeFormatter DT=DateTimeFormatter.ofPattern("dd.MM.uuuu HH:mm",Locale.ROOT).withResolverStyle(ResolverStyle.STRICT);
 static final Locale RU=new Locale("ru","RU");
 static final DateTimeFormatter CAL=DateTimeFormatter.ofPattern("d MMMM uuuu",RU).withResolverStyle(ResolverStyle.STRICT);
 final Context context;
 final String day,restaurant,executor,product,recordId,key;
 final JSONArray fields;
 final boolean fixture;
 String recoveryTask="",recoveryResponse="";
 boolean recovery(){return !recoveryResponse.isEmpty();}
 private boolean priorUnknown=false,openedFromZero=false,retry=false,updating=false,resumePreflight=false,singleLocal=false;
 private JSONObject priorLedger=new JSONObject();
 private JSONArray editOriginal;
 private final List<String> morningIdentities=new ArrayList<>();
 private String identityOf(String signature)throws Exception{
  JSONArray a=new JSONArray(signature),key=new JSONArray();
  require(a.length()==fields.length(),"Схема идентификатора партии изменилась");
  for(int i=0;i<fields.length();i++)if(!"number".equals(fields.getJSONObject(i).getString("type")))key.put(a.getString(i));
  return key.toString();
 }
 private List<String> identities(List<String> signatures)throws Exception{
  List<String> out=new ArrayList<>();
  for(String x:signatures)out.add(identityOf(x));
  return out;
 }
 private boolean morningTransfer(){return !morningIdentities.isEmpty();}

 boolean requiresFreshSync(){return !fixture;}
 boolean routeReuseAllowed95(String taskId,String responseId){
  if(fixture||recovery()||priorUnknown)return false;
  if(!retry)return true;
  return "saved".equals(priorLedger.optString("status"))&&VerifiedRoute95.id(taskId).equals(VerifiedRoute95.id(priorLedger.optString("taskId")))&&VerifiedRoute95.id(responseId).equals(VerifiedRoute95.id(priorLedger.optString("responseId")));
 }
 boolean readOnlyPastArugula95()throws Exception{
  boolean zero=false;int quantities=0,expiries=0;String expiry="";
  for(int i=0;i<fields.length();i++){
   JSONObject f=fields.getJSONObject(i);String label=cleanLabel(f.getString("label")),type=f.getString("type"),value=f.getString("value");
   if("Количество пакетов".equals(label)&&"number".equals(type)){quantities++;zero=zeroArugulaStock(product,label,type,value);}
   if(label.toLowerCase(RU).contains("срок годности производителя")&&"datetime-local".equals(type)){expiries++;expiry=canon(type,value).substring(0,10);}
  }
  return !fixture&&!recovery()&&quantities==1&&expiries==1&&VerifiedRoute95.pastZero(product,zero,expiry,day);
 }
 private boolean sameTarget(){return !task.isEmpty()&&!response.isEmpty()&&task.replaceAll("[^0-9]","").equals(priorLedger.optString("taskId").replaceAll("[^0-9]",""))&&response.replaceAll("[^0-9]","").equals(priorLedger.optString("responseId").replaceAll("[^0-9]",""));}
 private boolean sameIdentity(String actual,String wanted)throws Exception{
  JSONArray a=new JSONArray(actual),b=new JSONArray(wanted);int dates=0;
  for(int i=0;i<fields.length();i++){
   String type=fields.getJSONObject(i).getString("type");
   if("number".equals(type))continue;
   if(!a.getString(i).equals(b.getString(i)))return false;
   if("date".equals(type)||"datetime-local".equals(type))dates++;
  }
  return dates>=2;
 }
 private boolean blankValue(String v){return FormFieldPolicy.blank(v);}
 static boolean isMaker(String label){return "Изготовитель".equals(cleanLabel(label));}
 static boolean isChilled(String product){return Arrays.asList("Крылья острые","Байтсы ETC","Стрипсы HS","Стрипсы OR","Филе HS","Филе OR","Голень OR").contains(product);}
 static void validateChilledExpiry(String product,JSONArray fs)throws Exception{
  if(!isChilled(product))return;
  LocalDate made=null,end=null;
  for(int i=0;i<fs.length();i++){JSONObject f=fs.getJSONObject(i);String label=f.getString("label"),v=f.getString("value"),type=f.getString("type");
   if("Дата изготовления".equals(label))made=LocalDate.parse(canon(type,v).substring(0,10));
   if("Срок годности производителя".equals(label))end=LocalDate.parse(canon(type,v).substring(0,10));}
  if(made==null||end==null||end.isAfter(made.plusDays(5)))throw new IllegalArgumentException("Для охлаждённой курицы сверить срок по фактической этикетке (до 120 часов).");
 }
 private boolean compatibleDraft(AccessibilityNodeInfo card)throws Exception{
  Set<String> seen=new HashSet<>();
  for(AccessibilityNodeInfo row:ids(card,"llRow1")){
   AccessibilityNodeInfo k=one(row,"tvRow1Key"),v=one(row,"tvRow1Value");
   if(k==null||v==null)return false;
   String raw=tx(k),label=cleanLabel(raw);
   int i=fieldIndex(label);if(!seen.add(label))return false;
   String value=tx(v).trim();
   if(i<0){if(FormFieldPolicy.canSkipSaved(raw,value))continue;return false;}
   if(blankValue(value))continue;
   JSONObject f=fields.getJSONObject(i);if(!equal(f.getString("type"),value,f.getString("value")))return false;
  }return true;
 }
 private boolean makerSelected=false,makerBack=false;
 private int makerSearchWait=0;
 private final TransferPace.ControlGate pickerGate=new TransferPace.ControlGate();
 private boolean recoveryResume=false;
 private boolean dailyCarry=false;
 private boolean blankPreflight=false;
 private int scanIndex=0;
 boolean awaitingReadback(){return phase==4;}
 boolean expectedSavedCount(int count,int total){return phase==4&&count==baselineCount+(updating?0:1)&&total==expectedTotal;}
 private final String uiPackage;
 private static final ZonedDateTime FIXTURE_NOW=ZonedDateTime.of(2031,4,15,0,1,0,0,MSK);
 String task="",response="",phaseText="Ищу актуальную карточку";
 boolean started=false,saved=false;
 private int phase=0,field=0,waits=0,baselineCount,baselineTotal,expectedTotal;
 private final TransferTiming96.Wait fieldWait96=new TransferTiming96.Wait();
 private boolean readOnlyProgress96;
 private final EditorScroll97 editorScroll97=new EditorScroll97();
 private final IdentityHashMap<AccessibilityNodeInfo,List<AccessibilityNodeInfo>> treeCache97=new IdentityHashMap<>();
 private boolean observing97;
 long nextDelay96(){return readOnlyProgress96?120L:450L;}
 void pauseWait96(long duration){fieldWait96.pause(duration);editorScroll97.pause(duration);pickerGate.pause(duration);}
 private boolean dateChosen=false;
 private String pickerPart="";
 private List<String> baseline=new ArrayList<>();
 private final List<AccessibilityNodeInfo> nodes=new ArrayList<>();

 static String key(String day,String restaurant,String executor,String product,String id)throws Exception{
  JSONArray a=new JSONArray();a.put(day);a.put(restaurant);a.put(executor);a.put(product);a.put(id);
  byte[] b=MessageDigest.getInstance("SHA-256").digest(a.toString().getBytes(StandardCharsets.UTF_8));
  StringBuilder s=new StringBuilder();for(byte x:b)s.append(String.format(Locale.ROOT,"%02x",x&255));return s.toString();
 }
 static SharedPreferences prefs(Context c){return c.getSharedPreferences(STORE,Context.MODE_PRIVATE);}
 static String status(Context c,String day,String restaurant,String executor,String product,String id){
  try{return prefs(c).getString(key(day,restaurant,executor,product,id),"{}");}catch(Exception e){return "{}";}
 }
 static String cleanLabel(String s){return FormFieldPolicy.label(s);}
 static String canon(String type,String value)throws Exception{
  String v=value.trim();
  if("date".equals(type)){try{return LocalDate.parse(v).toString();}catch(Exception e){return LocalDate.parse(v,DATE).toString();}}
  if("datetime-local".equals(type)){try{return LocalDateTime.parse(v).format(DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm",Locale.ROOT));}catch(Exception e){return LocalDateTime.parse(v,DT).format(DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm",Locale.ROOT));}}
  if("number".equals(type)){
   if(!v.matches("[0-9]{1,9}([.,][0-9]{1,6})?"))throw new IllegalArgumentException("Число не распознано");
   BigDecimal n=new BigDecimal(v.replace(',','.'));return n.stripTrailingZeros().toPlainString();
  }
  if("text".equals(type)&&!v.isEmpty()&&v.length()<=160)return v;
  throw new IllegalArgumentException("Поле не распознано");
 }
 static boolean zeroArugulaStock(String product,String label,String type,String value){
  if(!"Руккола".equals(product)||!"Количество пакетов".equals(label)||!"number".equals(type)||value==null||!value.matches("[0-9]{1,9}([.,][0-9]{1,6})?"))return false;
  return new BigDecimal(value.replace(',','.')).signum()==0;
 }
 static void validateFields(JSONArray fields,ZonedDateTime now)throws Exception{validateFields(fields,now,"");}
 static void validateFields(JSONArray fields,ZonedDateTime now,String product)throws Exception{
  boolean zeroStock=false;int quantities=0;
  for(int i=0;i<fields.length();i++){
   JSONObject f=fields.getJSONObject(i);
   if("Количество пакетов".equals(cleanLabel(f.getString("label")))&&"number".equals(f.getString("type"))){
    quantities++;zeroStock=zeroArugulaStock(product,cleanLabel(f.getString("label")),f.getString("type"),f.getString("value"));
   }
  }
  zeroStock=zeroStock&&quantities==1;
  if(fields.length()<1||fields.length()>8)throw new IllegalArgumentException("Схема не поддерживается");
  Set<String> names=new HashSet<>();LocalDateTime made=null,expiry=null,labelExpiry=null;
  for(int i=0;i<fields.length();i++){
   JSONObject f=fields.getJSONObject(i);String label=cleanLabel(f.getString("label")),type=f.getString("type"),v=f.getString("value");
   if(label.isEmpty()||!names.add(label)||v.length()>160||!v.equals(v.trim()))throw new IllegalArgumentException("Некорректное поле");
   String cv=canon(type,v);
   if("date".equals(type)||"datetime-local".equals(type)){
    LocalDateTime dt="date".equals(type)?LocalDate.parse(cv).atStartOfDay():LocalDateTime.parse(cv);
    String lower=label.toLowerCase(RU);
    if(lower.contains("изготовлен")&&lower.contains("дат")){
     made=dt;if(dt.isAfter(now.toLocalDateTime()))throw new IllegalArgumentException("Дата изготовления в будущем");
    }
    if(lower.contains("срок")){
     if(!zeroStock&&!dt.isAfter(now.toLocalDateTime()))throw new IllegalArgumentException("Срок истёк или требует уточнения");
     if(lower.contains("производител"))expiry=dt;
     if(lower.contains("этикетк"))labelExpiry=dt;
    }
   }
   if("number".equals(type)&&label.toLowerCase(RU).contains("количество")&&new BigDecimal(cv).signum()<=0&&!(zeroStock&&zeroArugulaStock(product,label,type,v)))throw new IllegalArgumentException("Количество новой партии должно быть положительным");
  }
  if(made!=null&&expiry!=null&&!expiry.isAfter(made))throw new IllegalArgumentException("Срок производителя до изготовления");
  if(made!=null&&labelExpiry!=null&&!labelExpiry.isAfter(made))throw new IllegalArgumentException("Срок этикетки до изготовления");
  if(expiry!=null&&labelExpiry!=null&&labelExpiry.isAfter(expiry))throw new IllegalArgumentException("Срок этикетки позже срока производителя");
 }
 static boolean validRecordId(String id){
  return id!=null&&id.length()>0&&id.length()<=1024&&id.matches("(?:local/[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}|(?:source|legacy-new)/[A-Za-z0-9%_.!~*'()/-]+)");
 }
 static boolean dailyEligible(JSONObject b,String today,boolean confirmed){
  return b!=null&&confirmed&&today.equals(b.optString("checked"))&&today.equals(b.optString("updated"));
 }
 static BatchTransfer fromSaved(Context c,String payload,String journal)throws Exception{
  JSONObject req=new JSONObject(payload),j=new JSONObject(journal);
  ZonedDateTime now=ZonedDateTime.now(MSK);String today=now.toLocalDate().toString();
  if(!req.optBoolean("actualConfirmed",false)||!today.equals(req.getString("day"))||!today.equals(j.getString("activeDay"))||now.toLocalTime().isBefore(LocalTime.of(0,1)))throw new IllegalArgumentException("Нужна подтверждённая фактическая партия текущего дня");
  JSONObject draft=j.getJSONObject("days").getJSONObject(today).getJSONObject("draft");
  String restaurant=req.getString("restaurant"),executor=req.getString("executor"),product=req.getString("product"),id=req.getString("recordId");
  if(!Deployment.RESTAURANT_ID.equals(restaurant)||!restaurant.equals(draft.getString("restaurant"))||executor.trim().isEmpty()||!executor.equals(draft.getString("executor"))||!validRecordId(id))throw new IllegalArgumentException("Запись не соответствует локальной новой партии");
  JSONObject p=draft.getJSONObject("products").getJSONObject(product);
  if(today.equals(p.optString("absent")))throw new IllegalArgumentException("Отмечено отсутствие продукта");
  JSONArray batches=p.getJSONArray("batches"),schema=p.getJSONArray("schema");JSONObject b=null;
  for(int i=0;i<batches.length();i++){JSONObject q=batches.getJSONObject(i);if(id.equals(q.optString("recordId"))){if(b!=null)throw new IllegalArgumentException("Повтор ID");b=q;}}
  if(!dailyEligible(b,today,req.optBoolean("dailyConfirmed",false)))throw new IllegalArgumentException("Подтверди фактические поля партии для текущего дня");
  JSONArray fs=b.getJSONArray("fields"),claimed=req.getJSONArray("fields");
  if(fs.length()!=schema.length()||fs.length()!=claimed.length())throw new IllegalArgumentException("Схема изменилась");
  for(int i=0;i<fs.length();i++){
   JSONObject f=fs.getJSONObject(i),s=schema.getJSONObject(i),r=claimed.getJSONObject(i);
   for(String k:new String[]{"label","type"})if(!f.getString(k).equals(s.getString(k))||!f.getString(k).equals(r.getString(k)))throw new IllegalArgumentException("Схема не совпала");
   if(!f.getString("value").equals(r.getString("value")))throw new IllegalArgumentException("Данные изменились");
  }
  validateFields(fs,now,product);
  JSONObject mt=b.optJSONObject("manufactureTime");
  if(mt!=null){
   LocalDateTime actualMade=LocalDateTime.parse(mt.getString("day")+"T"+mt.getString("time"));
   for(int i=0;i<fs.length();i++){JSONObject field=fs.getJSONObject(i);if("Дата изготовления".equals(field.getString("label"))){
    if(!actualMade.toLocalDate().toString().equals(canon(field.getString("type"),field.getString("value")).substring(0,10)))throw new IllegalArgumentException("Дата изготовления не совпала со временем");
   }}
   if(actualMade.isAfter(now.toLocalDateTime()))throw new IllegalArgumentException("Время изготовления в будущем. Сверь этикетку.");
  }
  validateChilledExpiry(product,fs);
  BatchTransfer writer=new BatchTransfer(c,today,restaurant,executor,product,id,new JSONArray(fs.toString()),false);
  writer.dailyCarry=!b.optBoolean("newBatch")||!today.equals(b.optString("createdDay"));
  writer.singleLocal=batches.length()==1;
  JSONObject morning=b.optJSONObject("morningCount");
  if(morning!=null&&isChilled(product)&&today.equals(morning.optString("targetDay"))){
   JSONObject plans=j.optJSONObject("morningPlans"),plan=plans==null?null:plans.optJSONObject(today);
   String counted=morning.optString("countedAt"),reviewed=morning.optString("reviewedAt");
   require(plan!=null&&counted.equals(plan.optString("countedAt"))&&reviewed.equals(plan.optString("appliedAt"))&&LocalDateTime.parse(reviewed).toLocalDate().toString().equals(today),"Утренний учёт не подтверждён");
   for(int i=0;i<batches.length();i++){
    JSONObject q=batches.getJSONObject(i),mc=q.optJSONObject("morningCount");
    require(mc!=null&&today.equals(mc.optString("targetDay"))&&counted.equals(mc.optString("countedAt"))&&reviewed.equals(mc.optString("reviewedAt")),"Смешаны партии из разных сверок");
    JSONArray values=q.getJSONArray("fields");
    validateFields(values,now);validateChilledExpiry(product,values);
    writer.morningIdentities.add(writer.identityOf(writer.signature(values)));
   }
   require(new HashSet<>(writer.morningIdentities).size()==writer.morningIdentities.size(),"Одинаковые партии неразличимы. Сверь количество.");
  }
  if(req.optBoolean("bulkConfirmed",false)&&writer.morningIdentities.isEmpty()&&batches.length()>1){
   require(batches.length()<=30,"Слишком много партий");
   for(int k=0;k<batches.length();k++){
    JSONObject q=batches.getJSONObject(k);
    require(dailyEligible(q,today,true)&&validRecordId(q.optString("recordId")),"Нужна сверка каждой партии");
    JSONArray values=q.getJSONArray("fields");
    require(values.length()==schema.length(),"Схема партии изменилась");
    for(int i=0;i<values.length();i++){
     JSONObject val=values.getJSONObject(i),col=schema.getJSONObject(i);
     require(col.getString("label").equals(val.getString("label"))&&col.getString("type").equals(val.getString("type")),"Схема партии изменилась");
    }
    validateFields(values,now,product);validateChilledExpiry(product,values);
    writer.morningIdentities.add(writer.identityOf(writer.signature(values)));
   }
   require(new HashSet<>(writer.morningIdentities).size()==writer.morningIdentities.size(),"Одинаковые партии неразличимы");
  }
  return writer;
 }
 static JSONObject sourceRecoveryRecord(Context c)throws Exception{
  try(java.io.InputStream in=c.getAssets().open("source_recovery.json");java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream()){
   byte[] buf=new byte[1024];int n;while((n=in.read(buf))!=-1){if(out.size()+n>16000)throw new java.io.IOException("Recovery asset too large");out.write(buf,0,n);}
   return new JSONObject(out.toString("UTF-8"));
  }
 }
 static String recoveryStatus(Context c){
  try{JSONObject a=sourceRecoveryRecord(c);return status(c,a.getString("day"),a.getString("restaurant"),a.getString("executor"),a.getString("product"),a.getString("recordId"));}catch(Exception e){return "{}";}
 }
 static BatchTransfer restoreSource(Context c)throws Exception{
  JSONObject a=sourceRecoveryRecord(c);
  ZonedDateTime now=ZonedDateTime.now(MSK);String day=a.getString("day");
  if(!day.equals(now.toLocalDate().toString())||now.toLocalTime().isBefore(LocalTime.of(0,1)))throw new IllegalArgumentException("Восстановление доступно только в исходной рутине за её дату");
  JSONArray fs=a.getJSONArray("fields");validateFields(fs,now);
  BatchTransfer b=new BatchTransfer(c,day,a.getString("restaurant"),a.getString("executor"),a.getString("product"),a.getString("recordId"),new JSONArray(fs.toString()),false);
  b.recoveryTask=a.getString("task");b.recoveryResponse=a.getString("response");
  return b;
 }
 void guardRecovery(String taskId,String responseId,int count,int total,String status)throws Exception{
  if(!recovery())return;
  require(!fixture&&"В работе".equals(status)&&recoveryTask.equals(taskId.replaceAll("[^0-9]",""))&&recoveryResponse.equals(responseId.replaceAll("[^0-9]",""))&&count==0&&(total==0||total==1),"Восстановление остановлено: нужна исходная карточка без заполненной записи");
 }
 static BatchTransfer fixture(Context c,JSONObject form,String run)throws Exception{
  if(!run.matches("[0-9a-f-]{36}")||!form.getString("key").matches("TEST/[0-9]{2}"))throw new IllegalArgumentException("Invalid fixture identity");
  JSONArray fs=new JSONArray(form.getJSONArray("fields").toString());validateFields(fs,FIXTURE_NOW,form.getString("name"));
  return new BatchTransfer(c,FIXTURE_NOW.toLocalDate().toString(),"TEST","TEST",form.getString("name"),"TEST/"+run+"/"+form.getString("key"),fs,true);
 }
 private SharedPreferences ledger(){return fixture?context.getSharedPreferences("isolated-actual-writer-v1",Context.MODE_PRIVATE):prefs(context);}
 private BatchTransfer(Context c,String d,String r,String e,String p,String id,JSONArray fs,boolean test)throws Exception{
  context=c.getApplicationContext();day=d;restaurant=r;executor=e;product=p;recordId=id;fields=fs;key=key(d,r,e,p,id);
  fixture=test;uiPackage=test?"local.shiftflow.demo":PKG;
  if(test&&(!"TEST".equals(r)||!id.startsWith("TEST/")))throw new SecurityException("Fixture guard");
  priorLedger=new JSONObject(ledger().getString(key,"{}"));
  String s=priorLedger.optString("status");
  retry=!fixture&&Arrays.asList("inflight","unknown","saved").contains(s);
  priorUnknown=retry&&!"saved".equals(s);
  if(fixture&&Arrays.asList("inflight","unknown","saved").contains(s))throw new IllegalStateException("Повтор тестовой записи запрещён");
 }
 JSONObject target()throws Exception{
  JSONObject t=new JSONObject();t.put("title","Рутина - Продукты (UTC+03 Europe/Moscow)");t.put("restaurant",restaurant);t.put("executor",executor);t.put("start",day+"T00:01");t.put("deadline",day+"T23:59");t.put("timezone","Europe/Moscow");t.put("product",product);
  JSONArray schema=new JSONArray();for(int i=0;i<fields.length();i++){JSONObject f=fields.getJSONObject(i),s=new JSONObject();s.put("label",f.getString("label"));s.put("type",f.getString("type"));schema.put(s);}t.put("readSchema",schema);return t;
 }
 private void store(String state,String msg)throws Exception{
  JSONObject r=new JSONObject();r.put("status",state);r.put("message",msg);r.put("day",day);r.put("product",product);r.put("recordId",recordId);r.put("taskId",task);r.put("responseId",response);r.put("updatedAt",System.currentTimeMillis());r.put("mode",recovery()?"source-recovery":fixture?"fixture":dailyCarry?"daily-carry":"actual-new");if(recovery())r.put("restoredFields",fields);
  if("unknown".equals(state)&&retry&&!started){r=new JSONObject(priorLedger.toString());r.put("status","unknown");r.put("message",msg);r.put("updatedAt",System.currentTimeMillis());}
  else{r.put("attemptSignature",signature(fields));r.put("baselineCount",baselineCount);r.put("baselineTotal",baselineTotal);r.put("expectedTotal",expectedTotal);r.put("baseline",new JSONArray(baseline));}
  if(!ledger().edit().putString(key,r.toString()).commit())throw new IllegalStateException("Не удалось сохранить состояние переноса");
 }
 void preflight()throws Exception{
  if(!retry)store("searching","Ищу актуальную задачу");
 }
 void beforeOpening(String taskId,String responseId,int count,int total,String state)throws Exception{
  guardRecovery(taskId,responseId,count,total,state);
  require("В работе".equals(state)&&!taskId.isEmpty()&&!responseId.isEmpty(),"Карточка не подтверждена");
  require(count>=0&&total>=0&&count<=total&&total<=30,"Счётчик партий не подтверждён");
  task=taskId;response=responseId;
  if(retry&&!priorLedger.optString("responseId").isEmpty())require(sameTarget(),"Изменилась карточка предыдущей попытки. Нужна сверка назначения.");
  if(readOnlyPastArugula95())require(VerifiedRoute95.verifyOnlyCount(count,total,singleLocal),"Руккола: 0 пакетов, прошедший фактический срок. Нет одной однозначно сохранённой записи для сверки. Новая партия не открывалась.");
  if(count==0&&total==0){
   baselineCount=0;baselineTotal=0;expectedTotal=1;
   store("inflight","Пустая исходная позиция 0/0 подтверждена. Открываю редактор.");started=true;openedFromZero=true;
  }
 }
 void fail(String why){
  if(saved)return;
  try{String detail=phaseText+": "+why;store(started||retry?"unknown":"error",started||retry?"Результат не подтверждён. Повторное нажатие запустит новую сверку. "+detail:detail);}catch(Exception e){}
 }
 private static String tx(AccessibilityNodeInfo n){return n==null||n.getText()==null?"":n.getText().toString();}
 private static String desc(AccessibilityNodeInfo n){return n==null||n.getContentDescription()==null?"":n.getContentDescription().toString();}
 private boolean own(AccessibilityNodeInfo n){return n!=null&&n.getPackageName()!=null&&uiPackage.contentEquals(n.getPackageName());}
 private boolean id(AccessibilityNodeInfo n,String rid){return own(n)&&(rid.startsWith("android:")?rid:uiPackage+":id/"+rid).equals(n.getViewIdResourceName());}
 private void walk(AccessibilityNodeInfo n,List<AccessibilityNodeInfo> out,int depth){if(n==null||depth>55||out.size()>1600)return;if(own(n))out.add(n);for(int i=0;i<n.getChildCount();i++)walk(n.getChild(i),out,depth+1);}
 private List<AccessibilityNodeInfo> all(AccessibilityNodeInfo n){
  if(observing97&&n!=null){List<AccessibilityNodeInfo> cached=treeCache97.get(n);if(cached!=null)return cached;}
  List<AccessibilityNodeInfo> a=new ArrayList<>();walk(n,a,0);
  if(observing97&&n!=null&&treeCache97.size()<128)treeCache97.put(n,a);
  return a;
 }
 private List<AccessibilityNodeInfo> ids(AccessibilityNodeInfo r,String rid){List<AccessibilityNodeInfo> a=new ArrayList<>();for(AccessibilityNodeInfo n:all(r))if(id(n,rid)&&n.isVisibleToUser())a.add(n);return a;}
 private AccessibilityNodeInfo one(AccessibilityNodeInfo r,String rid){List<AccessibilityNodeInfo>a=ids(r,rid);return a.size()==1?a.get(0):null;}
 private boolean exactTitle(AccessibilityNodeInfo r,String title){AccessibilityNodeInfo bar=one(r,"toolbar");if(bar==null)return false;int c=0;for(AccessibilityNodeInfo n:all(bar))if(n.isVisibleToUser()&&title.equals(tx(n).trim()))c++;return c==1;}
 private boolean click(AccessibilityNodeInfo n){return own(n)&&n.isVisibleToUser()&&n.isEnabled()&&n.isClickable()&&n.performAction(AccessibilityNodeInfo.ACTION_CLICK);}
 private boolean pressSave(AccessibilityNodeInfo n){
  if(fixture)return click(n);
  if(!own(n)||!n.isVisibleToUser()||!n.isEnabled()||!n.isClickable()||TaskNavigator.current==null)return false;
  android.graphics.Rect b=new android.graphics.Rect();n.getBoundsInScreen(b);
  if(b.width()<30||b.height()<30)return false;
  android.graphics.Path p=new android.graphics.Path();p.moveTo(b.centerX(),b.centerY());
  return TaskNavigator.current.dispatchGesture(new android.accessibilityservice.GestureDescription.Builder().addStroke(new android.accessibilityservice.GestureDescription.StrokeDescription(p,0,90)).build(),null,null);
 }
 private boolean set(AccessibilityNodeInfo n,String value){
  if(!own(n)||!n.isEnabled()||!n.isEditable()||!n.isVisibleToUser())return false;
  Bundle b=new Bundle();b.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,value);return n.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,b);
 }
 private static void require(boolean ok,String reason)throws Exception{if(!ok)throw new IllegalStateException(reason);}
 private void waitFor(String reason)throws Exception{
  if(waits==0)fieldWait96.reset();waits++;
  long limit=phase==4&&!fixture?TransferTiming96.READBACK_MS:phase==0?TransferTiming96.OPEN_MS:TransferTiming96.FIELD_MS;
  if(fieldWait96.expired(phase+":"+field+":"+scanIndex,android.os.SystemClock.elapsedRealtime(),limit))throw new IllegalStateException(reason);
 }
 private void next(int n){phase=n;waits=0;fieldWait96.reset();editorScroll97.reset();if(n==2||n==12)pickerGate.reset();}
 private boolean oncePicker(String key,String reason){return pickerGate.allow(key,android.os.SystemClock.elapsedRealtime(),reason);}
 private String signature(JSONArray a)throws Exception{
  JSONArray seq=new JSONArray();for(int i=0;i<fields.length();i++){
   JSONObject expected=fields.getJSONObject(i),actual=a.getJSONObject(i);
   require(cleanLabel(expected.getString("label")).equals(cleanLabel(actual.getString("label"))),"Название поля изменилось");
   seq.put(canon(expected.getString("type"),actual.getString("value")));
  }return seq.toString();
 }
 private JSONArray readCard(AccessibilityNodeInfo card)throws Exception{
  JSONArray out=new JSONArray();Map<String,String> map=new HashMap<>();Set<String> seen=new HashSet<>();
  for(AccessibilityNodeInfo row:ids(card,"llRow1")){
   AccessibilityNodeInfo k=one(row,"tvRow1Key"),v=one(row,"tvRow1Value");
   require(k!=null&&v!=null,"Партия видна не полностью");
   String raw=tx(k),label=cleanLabel(raw);
   require(seen.add(label),"Повтор поля сохранённой партии: "+label);
   if(fieldIndex(label)<0){
    require(FormFieldPolicy.canSkipSaved(raw,tx(v)),"Дополнительное заполненное или неизвестное поле партии: "+label);
    continue;
   }
   require(!tx(v).isEmpty(),"Партия видна не полностью: "+label);map.put(label,tx(v));
  }
  require(map.size()==fields.length(),"Не все поля партии видны");
  for(int i=0;i<fields.length();i++){String name=fields.getJSONObject(i).getString("label");require(map.containsKey(name),"Не совпала схема сохранённой партии");JSONObject x=new JSONObject();x.put("label",name);x.put("value",map.get(name));out.put(x);}
  return out;
 }
 private int[] count(AccessibilityNodeInfo root)throws Exception{
  String s=tx(one(root,"progressFill")).replaceAll("\\s+","");
  if(!s.matches("\\d+/\\d+"))return null;
  String[] a=s.split("/");return new int[]{Integer.parseInt(a[0]),Integer.parseInt(a[1])};
 }
 // QVALON uses applicationCard both for the batch and for nested field cards.
 // Only the visible, clickable outer card is a record; do not descend into it.
 static boolean outerBatchCandidate(boolean isCard,boolean clickable,boolean visible,boolean nested){
  return isCard&&clickable&&visible&&!nested;
 }
 private static void collectOuterCards(AccessibilityNodeInfo n,String pkg,List<AccessibilityNodeInfo> out,int depth){
  if(n==null||depth>55||out.size()>30)return;
  if(n.getPackageName()==null||!pkg.contentEquals(n.getPackageName()))return;
  boolean card=(pkg+":id/applicationCard").equals(n.getViewIdResourceName());
  if(card){
   if(outerBatchCandidate(true,n.isClickable(),n.isVisibleToUser(),false))out.add(n);
   return;
  }
  for(int i=0;i<n.getChildCount();i++)collectOuterCards(n.getChild(i),pkg,out,depth+1);
 }
 static List<AccessibilityNodeInfo> outerCards(AccessibilityNodeInfo scope,String pkg){
  List<AccessibilityNodeInfo> result=new ArrayList<>();collectOuterCards(scope,pkg,result,0);return result;
 }
 private List<AccessibilityNodeInfo> recordCards(AccessibilityNodeInfo root)throws Exception{
  AccessibilityNodeInfo scope=one(root,"rvApplications");
  require(scope!=null,"Список партий не виден");
  return outerCards(scope,uiPackage);
 }
 private List<String> snapshot(AccessibilityNodeInfo root,int total)throws Exception{
  List<AccessibilityNodeInfo> cards=recordCards(root);require(cards.size()==total,"Число внешних карточек ("+cards.size()+") не совпадает со счётчиком ("+total+"). Запись не подтверждена.");
  List<String> out=new ArrayList<>();
  for(AccessibilityNodeInfo c:cards){require(ids(c,"tvIsDraft").isEmpty(),"Есть незавершённая партия");out.add(signature(readCard(c)));}return out;
 }
 private AccessibilityNodeInfo question(AccessibilityNodeInfo list,String name)throws Exception{
  List<AccessibilityNodeInfo> matches=new ArrayList<>();
  for(AccessibilityNodeInfo title:ids(list,"tvTitle"))if(name.equals(cleanLabel(tx(title))))matches.add(title);
  require(matches.size()<=1,"Поле неоднозначно: "+name);
  if(matches.isEmpty())return null;
  for(AccessibilityNodeInfo n=matches.get(0);n!=null;n=n.getParent()){
   if(ids(n,"tvTitle").size()>1)break;
   if(one(n,"container")!=null||(isMaker(name)&&id(n,"rootContainer")&&n.isClickable()))return n;
  }
  return null;
 }
 static int scrollDirection(int desired,int first,int last,int retries){
  if(first<0||last<first)return retries%2==0?1:-1;
  if(desired<first)return -1;
  if(desired>last)return 1;
  return desired==first&&first<last?-1:1;
 }
 private boolean scrollEditor(AccessibilityNodeInfo list,int direction){
  int action=direction>0?AccessibilityNodeInfo.ACTION_SCROLL_FORWARD:AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD;
  for(AccessibilityNodeInfo n=list,i=null;n!=null&&own(n);n=n.getParent()){
   if(n.isVisibleToUser()&&n.isScrollable()&&n.performAction(action))return true;
   if(id(n,"toolbar"))break;
  }
  return false;
 }
 private int fieldIndex(String name)throws Exception{
  for(int i=0;i<fields.length();i++)if(cleanLabel(fields.getJSONObject(i).getString("label")).equals(cleanLabel(name)))return i;
  return -1;
 }
 private void validateVisible(AccessibilityNodeInfo root,AccessibilityNodeInfo list)throws Exception{
  require(exactTitle(root,product),"Открыта другая позиция");
  Set<String> seen=new HashSet<>();
  for(AccessibilityNodeInfo n:ids(list,"tvTitle")){
   String label=cleanLabel(tx(n));
   require(!label.isEmpty()&&seen.add(label),"Неизвестное или повторное поле: "+label);
   if(fieldIndex(label)<0){
    require(FormFieldPolicy.canSkipEditor(tx(n)),"Неизвестное обязательное поле оригинального редактора: "+label);
    AccessibilityNodeInfo opt=question(list,label);
    if(opt!=null){
     AccessibilityNodeInfo input=one(opt,"etSurveyInput");
     if(input!=null)require(blankValue(tx(input).trim()),"Необязательное поле уже заполнено: "+label);
     for(AccessibilityNodeInfo b:buttons(opt))require(blankValue(tx(b).trim()),"Необязательное поле уже заполнено: "+label);
    }
   }
  }
 }
 private AccessibilityNodeInfo visibleQuestion(AccessibilityNodeInfo list,int index)throws Exception{
  JSONObject f=fields.getJSONObject(index);String name=f.getString("label"),type=f.getString("type");
  AccessibilityNodeInfo q=question(list,name);
  boolean ready=q!=null&&(isMaker(name)?makerControl(q)!=null||one(q,"tvAnswer")!=null:("date".equals(type)||"datetime-local".equals(type))?buttons(q).size()==("date".equals(type)?1:2):one(q,"etSurveyInput")!=null);
  if(ready){editorScroll97.reset();return q;}
  int first=-1,last=-1;StringBuilder viewport97=new StringBuilder();
  for(AccessibilityNodeInfo n:ids(list,"tvTitle")){
   int i=fieldIndex(cleanLabel(tx(n)));if(i<0)continue;
   android.graphics.Rect bounds97=new android.graphics.Rect();n.getBoundsInScreen(bounds97);
   viewport97.append(i).append('@').append(bounds97.top).append(':').append(bounds97.bottom).append(';');
   if(first<0||i<first)first=i;if(last<0||i>last)last=i;
  }
  int preferred=scrollDirection(index,first,last,waits);
  int direction=editorScroll97.next(phase+":"+index,viewport97.toString(),preferred,android.os.SystemClock.elapsedRealtime(),true);
  if(direction!=0)scrollEditor(list,direction);
  waitFor("Не удалось открыть поле «"+name+"». Проверь форму и расположение полей.");
  return null;
 }
 private List<AccessibilityNodeInfo> buttons(AccessibilityNodeInfo q){
  List<AccessibilityNodeInfo>a=new ArrayList<>();
  for(AccessibilityNodeInfo n:all(q))if(n.isVisibleToUser()&&n.isEnabled()&&n.isClickable()&&"android.widget.Button".contentEquals(n.getClassName()))a.add(n);
  a.sort(Comparator.comparingInt(n->{android.graphics.Rect b=new android.graphics.Rect();n.getBoundsInScreen(b);return b.left;}));return a;
 }
 private boolean equal(String type,String actual,String expected){try{return canon(type,actual).equals(canon(type,expected));}catch(Exception e){return false;}}
 private String actual(AccessibilityNodeInfo q,String type)throws Exception{
  if(one(q,"tvTitle")!=null&&isMaker(tx(one(q,"tvTitle"))))return makerAnswer(q);
  if("date".equals(type))return tx(buttons(q).get(0));
  if("datetime-local".equals(type))return tx(buttons(q).get(0))+" "+tx(buttons(q).get(1));
  return tx(one(q,"etSurveyInput"));
 }
 private AccessibilityNodeInfo makerControl(AccessibilityNodeInfo q){
  AccessibilityNodeInfo title=one(q,"tvTitle");
  if(title==null||!isMaker(tx(title)))return null;
  // A new unanswered question has a dedicated button, not an edit-answer button.
  List<AccessibilityNodeInfo> fresh=ids(q,"btnSetAnswer");
  if(!fresh.isEmpty()){
   if(fresh.size()!=1)return null;
   AccessibilityNodeInfo choose=fresh.get(0);
   return choose.isClickable()&&choose.isEnabled()&&"android.widget.Button".contentEquals(choose.getClassName())&&"ВЫБРАТЬ".equals(tx(choose).trim().toUpperCase(RU))?choose:null;
  }
  AccessibilityNodeInfo edit=one(q,"btnEditAnswer");
  if(edit!=null&&edit.isClickable()&&edit.isEnabled())return edit;
  AccessibilityNodeInfo answer=one(q,"tvAnswer");
  if(answer!=null&&answer.isClickable()&&answer.isEnabled())return answer;
  if(id(q,"rootContainer")&&q.isClickable()&&q.isEnabled()&&one(q,"tvTitle")!=null&&isMaker(tx(one(q,"tvTitle"))))return q;
  return null;
 }
 private String makerAnswer(AccessibilityNodeInfo q)throws Exception{
  List<AccessibilityNodeInfo> answers=ids(q,"tvAnswer");
  require(answers.size()<=1,"Ответ изготовителя неоднозначен");
  if(answers.size()==1)return tx(answers.get(0)).trim();
  require(makerControl(q)!=null,"Поле изготовителя не распознано");
  return "";
 }
 private void makerStep(AccessibilityNodeInfo r,String wanted)throws Exception{
  phaseText="Выбор изготовителя";
  AccessibilityNodeInfo editor=one(r,"rvQuickSurveyQuestions");
  if(editor!=null&&exactTitle(r,product)){
   if(makerSelected){next(3);return;}
   waitFor("Список изготовителей не открылся");return;
  }
  AccessibilityNodeInfo title=one(r,"tvQuestion"),list=one(r,"recyclerView"),search=one(r,"etSearch");
  if(title==null||!isMaker(tx(title))||list==null||search==null){waitFor("Экран выбора изготовителя не подтверждён");return;}
  if(makerSelected){
   AccessibilityNodeInfo answer=one(r,"tvAnswer");
   if(!makerBack&&answer!=null&&wanted.equals(tx(answer).trim())&&TaskNavigator.current!=null){
    makerBack=true;require(TaskNavigator.current.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK),"Не удалось вернуться к форме");return;
   }
   waitFor("Выбранный изготовитель не вернулся в форму");return;
  }
  if(!wanted.equals(tx(search).trim())){
   if(!oncePicker("maker-search","Поиск изготовителя не принял введённый текст"))return;
   require(set(search,wanted),"Не удалось найти изготовителя");makerSearchWait=0;waits=0;return;
  }
  if(makerSearchWait++<2)return;
  List<AccessibilityNodeInfo> rows=ids(list,"rb"),matches=new ArrayList<>();
  for(AccessibilityNodeInfo row:rows)if(wanted.equals(tx(row).trim())&&row.isEnabled()&&row.isClickable()&&"android.widget.RadioButton".contentEquals(row.getClassName()))matches.add(row);
  require(matches.size()<=1,"Изготовитель неоднозначен");
  if(matches.size()!=1||rows.size()!=1||list.isScrollable()){waitFor("Не найден единственный точный изготовитель в списке");return;}
  require(click(matches.get(0)),"Не удалось выбрать изготовителя");makerSelected=true;waits=0;
 }
 private static LocalDate parseCal(String s){
  try{return LocalDate.parse(s,CAL);}catch(Exception e){return null;}
 }
 private static String norm(String s){return s.toLowerCase(RU).replace("ё","е").replaceAll("[.,\\s]+"," ").trim();}
 private boolean dateHeaderMatches(AccessibilityNodeInfo r,LocalDate wanted){
  String y=tx(one(r,"android:id/date_picker_header_year")),d=norm(tx(one(r,"android:id/date_picker_header_date")));
  if(!y.equals(String.valueOf(wanted.getYear())))return false;
  String fmt=norm(wanted.format(DateTimeFormatter.ofPattern("EEE, d MMM",RU)));
  return d.equals(fmt);
 }
 private void dateStep(AccessibilityNodeInfo r,LocalDate wanted)throws Exception{
  AccessibilityNodeInfo picker=one(r,"android:id/datePicker");
  if(picker==null){waitFor("Календарь не открылся");return;}
  AccessibilityNodeInfo selected=null;LocalDate visible=null;
  for(AccessibilityNodeInfo n:all(picker)){
   if(!n.isVisibleToUser())continue;LocalDate date=parseCal(desc(n));
   if(date!=null){if(visible==null)visible=date;if(date.equals(wanted)){require(selected==null,"Дата неоднозначна");selected=n;}}
  }
  if(selected!=null){
   if(dateHeaderMatches(r,wanted)||selected.isSelected()||selected.isChecked()){
    require(click(one(r,"android:id/button1")),"Подтверждение даты недоступно");dateChosen=false;next(3);return;
   }
   if(dateChosen){waitFor("Выбранная дата не подтверждена");return;}
   require(selected.isEnabled()&&click(selected),"Фактическая дата "+wanted+" недоступна в календаре QVALON. Дата не изменена.");dateChosen=true;waits=0;return;
  }
  require(!dateChosen&&visible!=null,"Месяц календаря не распознан");
  long diff=java.time.temporal.ChronoUnit.MONTHS.between(YearMonth.from(visible),YearMonth.from(wanted));
  require(diff!=0&&Math.abs(diff)<=48,"Дата вне поддерживаемого диапазона");
  if(!oncePicker("month:"+YearMonth.from(visible),"Календарь не подтвердил переход на другой месяц"))return;
  require(click(one(r,diff>0?"android:id/next":"android:id/prev")),"Месяц "+YearMonth.from(wanted)+" недоступен в календаре QVALON. Фактический срок не изменён.");waits=0;
 }
 private void timeStep(AccessibilityNodeInfo r,LocalTime wanted)throws Exception{
  AccessibilityNodeInfo picker=one(r,"android:id/timePicker");
  if(picker==null){waitFor("Часы не открылись");return;}
  AccessibilityNodeInfo hour=one(r,"android:id/input_hour"),minute=one(r,"android:id/input_minute");
  if(hour==null||minute==null){AccessibilityNodeInfo toggle=one(r,"android:id/toggle_mode");if(toggle==null||!toggle.isEnabled()){waitFor("Ввод времени недоступен");return;}if(!oncePicker("time-toggle","Часы не подтвердили переключение на ввод"))return;require(click(toggle),"Ввод времени недоступен");waits=0;return;}
  if(!sameInt(tx(hour),wanted.getHour())){if(!oncePicker("time-hour","Часы не приняли значение"))return;require(set(hour,String.format(Locale.ROOT,"%02d",wanted.getHour())),"Не удалось ввести часы");return;}
  if(!sameInt(tx(minute),wanted.getMinute())){if(!oncePicker("time-minute","Минуты не приняли значение"))return;require(set(minute,String.format(Locale.ROOT,"%02d",wanted.getMinute())),"Не удалось ввести минуты");return;}
  require(click(one(r,"android:id/button1")),"Подтверждение времени недоступно");next(3);
 }
 private static boolean sameInt(String s,int v){try{return Integer.parseInt(s.trim())==v;}catch(Exception e){return false;}}
 /** True only after one new saved record, exact fields, and unchanged baseline are re-read. */
 boolean step(AccessibilityNodeInfo r,int count,int total,String taskId,String responseId,String responseStatus)throws Exception{
  observing97=true;treeCache97.clear();
  try{return stepInner97(r,count,total,taskId,responseId,responseStatus);}
  finally{observing97=false;treeCache97.clear();}
 }
 private boolean stepInner97(AccessibilityNodeInfo r,int count,int total,String taskId,String responseId,String responseStatus)throws Exception{
  readOnlyProgress96=false;
  require(own(r)&&(fixture||day.equals(LocalDate.now(MSK).toString())),"Дата или приложение изменились");
  if(fixture)require(taskId.startsWith("TEST/")&&responseId.startsWith("TEST/"),"Тест вне стенда");
  else require(taskId.matches("№?\\s*\\d+")&&responseId.matches("№?\\s*\\d+")&&!taskId.equals(responseId),"Номера задачи не подтверждены");
  validateFields(fields,fixture?FIXTURE_NOW:ZonedDateTime.now(MSK),product);
  if(phase==0){
   guardRecovery(taskId,responseId,count,total,responseStatus);
   require("В работе".equals(responseStatus)&&!taskId.isEmpty()&&!responseId.isEmpty(),"Карточка не в работе");
   task=taskId;response=responseId;
   int[] c=count(r);
   AccessibilityNodeInfo editor=one(r,"rvQuickSurveyQuestions");
   if(openedFromZero&&count==0&&total==0&&editor!=null&&exactTitle(r,product)){
    baselineCount=0;baselineTotal=0;expectedTotal=1;field=0;scanIndex=0;blankPreflight=true;next(9);return false;
   }
   if(!exactTitle(r,product)||c==null||one(r,"rvApplications")==null){waitFor("Не открылась исходная позиция");return false;}
   require(c[0]==count&&(c[1]==total||openedFromZero&&count==0&&total==0&&c[1]==1),"Счётчик изменился до переноса");
   total=c[1];
   require(count<=total&&total<=30,"Счётчик партий не подтверждён");
   baselineCount=count;baselineTotal=total;AccessibilityNodeInfo action;
   if(readOnlyPastArugula95()){
    require(VerifiedRoute95.verifyOnlyCount(count,total,singleLocal),"Руккола: нужна одна однозначно сохранённая запись, редактор не открывался");
    List<String> existing;
    try{existing=snapshot(r,total);}catch(IllegalStateException e){if(TransferPace.partialReadback(e.getMessage())){waitFor("Ожидаю полностью видимую сохранённую рукколу");return false;}throw e;}
    require(existing.size()==1&&existing.get(0).equals(signature(fields)),"Руккола: сохранённая запись отличается от фактических полей. Прошедший срок не подменён; редактор не открывался.");
    store("saved","Сохранённая руккола сверена без редактирования. Все поля и нулевой остаток совпадают.");saved=true;return true;
   }
   if(morningTransfer()&&count>0&&total==count+1&&retry&&sameTarget()){
    List<AccessibilityNodeInfo> cards=recordCards(r);
    require(cards.size()==total,"Не все партии видны для восстановления");
    List<AccessibilityNodeInfo> drafts=new ArrayList<>();baseline=new ArrayList<>();
    for(AccessibilityNodeInfo card:cards){
     if(!ids(card,"tvIsDraft").isEmpty())drafts.add(card);
     else baseline.add(signature(readCard(card)));
    }
    require(drafts.size()==1&&baseline.size()==count&&"CREATE".equals(MorningTransferPolicy.decide(identities(baseline),morningIdentities,identityOf(signature(fields)),0)),"Незавершённая партия не определена однозначно");
    action=drafts.get(0);
    boolean hasValues=!ids(action,"tvRow1Value").isEmpty();
    require(!hasValues||compatibleDraft(action),"Незавершённая партия содержит другие данные");
    resumePreflight=hasValues;blankPreflight=!hasValues;expectedTotal=total;
   }else if(count==0&&total==1){
    List<AccessibilityNodeInfo> cards=recordCards(r);require(cards.size()==1,"Пустая партия не определена");
    AccessibilityNodeInfo empty=cards.get(0);require(ids(empty,"tvIsDraft").size()==1,"Не подтверждён незавершённый черновик");
    boolean hasValues=!ids(empty,"tvRow1Value").isEmpty();
    boolean resumable=!hasValues||((retry&&sameTarget()||recovery())&&compatibleDraft(empty));
    require("RESUME".equals(TransferRetry.decide(retry,dailyCarry,false,count,total,0,false,resumable)),"Незавершённая партия содержит отличающиеся или неопределённые данные. Сверь фактическую партию.");
    resumePreflight=hasValues;blankPreflight=!hasValues;
    action=empty;expectedTotal=1;
   }else{
    require(count==total,"Есть незавершённые записи");
    try{baseline=snapshot(r,total);}catch(IllegalStateException e){
     if(e.getMessage()!=null&&(e.getMessage().startsWith("Число внешних карточек")||e.getMessage().startsWith("Партия видна не полностью")||e.getMessage().startsWith("Не все поля партии видны"))){
      waitFor("Сверка исходной партии: "+e.getMessage());return false;
     }
     throw e;
    }
    String wanted=signature(fields);int matches=Collections.frequency(baseline,wanted);
    boolean knownNew=false;
    if(priorUnknown&&!dailyCarry&&sameTarget()&&wanted.equals(priorLedger.optString("attemptSignature"))&&priorLedger.optInt("expectedTotal",-1)==total){
     JSONArray old=priorLedger.optJSONArray("baseline");if(old!=null){
      List<String> remaining=new ArrayList<>(baseline);boolean intact=true;
      for(int i=0;i<old.length();i++)if(!remaining.remove(old.getString(i)))intact=false;
      knownNew=intact&&remaining.size()==1&&wanted.equals(remaining.get(0));
     }
    }
    boolean uncertainNew=priorUnknown&&!dailyCarry&&!knownNew;
    boolean linkedSaved=retry&&sameTarget()&&count==1&&singleLocal&&"saved".equals(priorLedger.optString("status"))&&baseline.get(0).equals(priorLedger.optString("attemptSignature"));
    boolean identity=count==1&&singleLocal&&((dailyCarry&&sameIdentity(baseline.get(0),wanted))||linkedSaved);
    String decision=morningTransfer()?MorningTransferPolicy.decide(identities(baseline),morningIdentities,identityOf(wanted),matches):TransferRetry.decide(retry,dailyCarry,uncertainNew,count,total,matches,identity,false);
    if("MATCH".equals(decision)){
     store("saved","Запись уже существует в QVALON. Все значения совпадают.");saved=true;return true;
    }
    if("UPDATE".equals(decision)){
     List<AccessibilityNodeInfo> cards=recordCards(r);int chosen=0;
     if(morningTransfer()){
      String id=identityOf(wanted);chosen=-1;
      for(int i=0;i<baseline.size();i++)if(identityOf(baseline.get(i)).equals(id)){require(chosen==-1,"Несколько одинаковых партий");chosen=i;}
      require(chosen>=0&&cards.size()==baseline.size(),"Запись для корректировки не определена");
     }else require(cards.size()==1,"Запись для корректировки не определена");
     action=cards.get(chosen);editOriginal=new JSONArray(baseline.remove(chosen));updating=true;expectedTotal=total;
    }else{
     require("CREATE".equals(decision),"Запись отличается или есть несколько возможных партий. Нужна сверка фактической партии; ничего не изменено.");
     action=one(r,"btnAdd");require("ДОБАВИТЬ".equals(tx(action).trim().toUpperCase(RU)),"Кнопка добавления не подтверждена");expectedTotal=total+1;blankPreflight=true;
    }
   }
   require(action!=null&&action.isClickable()&&action.isEnabled(),"Создание партии недоступно");
   store("inflight",updating?"Открываю однозначно определённую партию для корректировки":"Открываю одну фактическую партию");started=true;
   require(click(action),"Не удалось открыть запись");field=0;scanIndex=0;next(9);return false;
  }
  if(phase==12){makerStep(r,canon("text",fields.getJSONObject(field).getString("value")));return false;}
  if(phase==2){
   phaseText="Календарь/время: "+fields.getJSONObject(field).getString("label");
   JSONObject f=fields.getJSONObject(field);String v=canon(f.getString("type"),f.getString("value"));
   if("date".equals(pickerPart))dateStep(r,LocalDate.parse(v.substring(0,10)));
   else timeStep(r,LocalTime.parse(v.substring(11)));
   return false;
  }
  if(phase==9||phase==10||phase==11){
   if(phase==9)phaseText="Проверка формы: "+product;
   if(phase==10)phaseText="Сверка формы перед сохранением: "+product;
   if(phase==11)phaseText="Сохранение: "+product;
   AccessibilityNodeInfo list=one(r,"rvQuickSurveyQuestions");
   if(list==null||!exactTitle(r,product)){waitFor("Редактор партии не открыт");return false;}
   validateVisible(r,list);
   if(phase==11){
    phaseText="Сохранение";
    AccessibilityNodeInfo save=one(r,"btnSave");
    if(save==null){
     StringBuilder viewport97=new StringBuilder();
     for(AccessibilityNodeInfo n:ids(list,"tvTitle")){android.graphics.Rect b=new android.graphics.Rect();n.getBoundsInScreen(b);viewport97.append(cleanLabel(tx(n))).append('@').append(b.top).append(':').append(b.bottom).append(';');}
     if(editorScroll97.next("save",viewport97.toString(),1,android.os.SystemClock.elapsedRealtime(),false)!=0)scrollEditor(list,1);
     waitFor("Кнопка сохранения не видна");return false;
    }
    require("СОХРАНИТЬ".equals(tx(save).trim().toUpperCase(RU)),"Кнопка сохранения не подтверждена");
    store("inflight","Все поля совпали. Сохраняю запись");require(pressSave(save),"Не удалось сохранить");next(4);return false;
   }
   for(int reads=0;reads<TransferPace.READ_SCAN_LIMIT&&scanIndex<fields.length();reads++){
   JSONObject f=fields.getJSONObject(scanIndex);String name=f.getString("label"),type=f.getString("type");
   phaseText=(phase==9?"Проверка формы: ":"Сверка перед сохранением: ")+name;
   AccessibilityNodeInfo q=visibleQuestion(list,scanIndex);if(q==null)return false;
   String v=actual(q,type).trim();
   if(phase==9&&blankPreflight)require(blankValue(v),"Открылся редактор с чужими значениями");
   if(phase==9&&resumePreflight)require(blankValue(v)||equal(type,v,f.getString("value")),"Незавершённая запись содержит другие значения");
   if(phase==9&&updating)require(equal(type,v,editOriginal.getString(scanIndex)),"Открытая запись изменилась до корректировки");
   if(phase==10)require(equal(type,v,f.getString("value")),"Не совпали значения перед сохранением");
    scanIndex++;waits=0;
   }
   if(scanIndex==fields.length()){
    if(phase==9){field=0;next(1);}else next(11);readOnlyProgress96=true;
   }
   return false;
  }
  if(phase==1||phase==3){
   AccessibilityNodeInfo list=one(r,"rvQuickSurveyQuestions");
   if(list==null||!exactTitle(r,product)){waitFor("Редактор новой партии не открыт");return false;}
   validateVisible(r,list);
   if(phase==3){JSONObject f=fields.getJSONObject(field);String type=f.getString("type"),v=canon(type,f.getString("value"));AccessibilityNodeInfo q=visibleQuestion(list,field);if(q==null)return false;boolean ok;
    if("date".equals(pickerPart))ok=equal("date",tx(buttons(q).get(0)),v.substring(0,10));
    else if("time".equals(pickerPart))ok=tx(buttons(q).get(1)).trim().equals(v.substring(11));
    else ok=equal(type,actual(q,type),v);
    if(!ok){waitFor("Поле не приняло точное значение");return false;}next(1);readOnlyProgress96=true;return false;
   }
   for(int reads=0;reads<TransferPace.READ_SCAN_LIMIT&&field<fields.length();reads++){
   JSONObject f=fields.getJSONObject(field);String type=f.getString("type"),v=canon(type,f.getString("value"));
   phaseText="Заполнение: "+f.getString("label");
   AccessibilityNodeInfo q=visibleQuestion(list,field);if(q==null)return false;
   if(isMaker(f.getString("label"))){
    if(!equal("text",makerAnswer(q),v)){
     AccessibilityNodeInfo control=makerControl(q);require(control!=null,"Кнопка выбора изготовителя не найдена");
     pickerPart="maker";makerSelected=false;makerBack=false;makerSearchWait=0;
     require(click(control),"Список изготовителей недоступен");next(12);return false;
    }
   }else if("date".equals(type)||"datetime-local".equals(type)){
    List<AccessibilityNodeInfo> b=buttons(q);
    if(!equal("date",tx(b.get(0)),v.substring(0,10))){pickerPart="date";dateChosen=false;require(click(b.get(0)),"Календарь недоступен");next(2);return false;}
    if("datetime-local".equals(type)&&!tx(b.get(1)).trim().equals(v.substring(11))){pickerPart="time";require(click(b.get(1)),"Выбор времени недоступен");next(2);return false;}
   }else if(!equal(type,actual(q,type),v)){
    pickerPart="input";require(set(one(q,"etSurveyInput"),v),"Не удалось ввести поле");next(3);return false;
   }
    field++;waits=0;
   }
   if(field==fields.length()){scanIndex=0;next(10);readOnlyProgress96=true;}
   return false;
  }
  if(phase==4){
   phaseText="Проверка сохранённой записи";
   int[] c=count(r);
   if(!exactTitle(r,product)||one(r,"rvApplications")==null||c==null||c[0]!=baselineCount+(updating?0:1)||c[1]!=expectedTotal){waitFor("Сохранение не подтверждено счётчиком");return false;}
   List<String> after;
   try{after=snapshot(r,expectedTotal);}catch(IllegalStateException e){if(TransferPace.partialReadback(e.getMessage())){waitFor("Ожидаю полные поля сохранённой партии");return false;}throw e;}
   for(String v:baseline)require(after.remove(v),"Существующая партия изменилась");
   if(after.size()!=1||!after.get(0).equals(signature(fields))){waitFor("Сохранённая запись пока не совпадает со значениями");return false;}
   store("saved",recovery()?"Исходная запись восстановлена в QVALON. Все четыре значения подтверждены обратным чтением.":"Сохранено в QVALON. Поля и количество записей подтверждены чтением.");saved=true;return true;
  }
  throw new IllegalStateException("Неизвестный этап");
 }
}
