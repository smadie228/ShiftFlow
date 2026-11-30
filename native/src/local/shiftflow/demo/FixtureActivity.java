package local.shiftflow.demo;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.os.*;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import android.view.accessibility.AccessibilityNodeInfo;
import org.json.*;
import java.io.*;
import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;

/** Isolated native UI fixture. It never opens QVALON, reads the work journal, or writes production data. */
public final class FixtureActivity extends Activity {
 static final String PACKAGE="local.shiftflow.demo";
 static final String PREFS="native-fixture-v1";
 static WeakReference<FixtureActivity> active=new WeakReference<>(null);
 static volatile String lastReport="{\"status\":\"idle\"}";
 private String runId,key;
 private JSONArray forms,fields;
 private int index=0;
 private JSONObject records=new JSONObject();
 private LinearLayout page;
 private Button[] dates,times;
 private EditText[] inputs;
 private Dialog picker;
 private TextView notice,retryResult;
 private static final int BG=Color.rgb(12,25,34),FG=Color.rgb(223,239,239),MINT=Color.rgb(143,228,190);

 static JSONArray load(Context c)throws Exception{
  try(InputStream in=c.getAssets().open("native_fixture.json");ByteArrayOutputStream out=new ByteArrayOutputStream()){
   byte[] buf=new byte[4096];int n;
   while((n=in.read(buf))!=-1){if(out.size()+n>100000)throw new IOException("Fixture too large");out.write(buf,0,n);}
   JSONArray a=new JSONArray(out.toString("UTF-8"));
   if(a.length()!=22)throw new JSONException("Expected 22 test forms");
   for(int i=0;i<a.length();i++){
    JSONObject f=a.getJSONObject(i);
    if(!String.format(Locale.ROOT,"TEST/%02d",i+1).equals(f.getString("key")))throw new JSONException("Not a test form");
    JSONArray fs=f.getJSONArray("fields");
    if(fs.length()<1||fs.length()>8)throw new JSONException("Bad test schema");
    Set<String> labels=new HashSet<>();
    for(int k=0;k<fs.length();k++){
     JSONObject row=fs.getJSONObject(k);
     String label=row.getString("label"),type=row.getString("type"),value=row.getString("value");
     if(!labels.add(label)||!valid(type,value))throw new JSONException("Bad fixture field");
    }
   }
   return a;
  }
 }
 static boolean valid(String type,String v){
  try{
   if("date".equals(type)){LocalDate.parse(v);return true;}
   if("datetime-local".equals(type)){LocalDateTime.parse(v);return true;}
   if("number".equals(type))return !v.trim().isEmpty()&&Double.isFinite(Double.parseDouble(v))&&Double.parseDouble(v)>=0;
   return "text".equals(type)&&!v.trim().isEmpty()&&v.length()<=160;
  }catch(Exception e){return false;}
 }
 private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 @Override public void onCreate(Bundle b){
  super.onCreate(b);
  getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
  getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
  runId=getIntent().getStringExtra("fixtureRun");
  if(runId==null||!runId.matches("[0-9a-f-]{36}")||TaskNavigator.current==null||!TaskNavigator.current.isFixtureRun(runId)){finish();return;}
  active=new WeakReference<>(this);
  try{
   forms=load(this);records=new JSONObject();
   if(!getSharedPreferences(PREFS,MODE_PRIVATE).edit().putString("run",runId).putString("records","{}").remove("report").commit())throw new IOException("Test storage");
   renderStart();
  }catch(Exception e){showFailure("Не удалось открыть изолированный стенд");TaskNavigator.current.cancelFixture();}
 }
 private TextView text(String t,String id,int sp){
  TextView v=new TextView(this);v.setText(t);v.setTextColor(FG);v.setTextSize(sp);v.setPadding(0,dp(4),0,dp(4));
  if(id!=null){v.setContentDescription(id);v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);}
  return v;
 }
 private Button button(String t,String id){
  Button v=new Button(this);v.setText(t);v.setAllCaps(false);v.setTextSize(13);v.setMinHeight(dp(40));v.setMinimumHeight(dp(40));
  v.setContentDescription(id);v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);return v;
 }
 private EditText input(String id,boolean numeric,boolean integer){
  EditText e=new EditText(this);e.setSingleLine(true);e.setTextSize(16);e.setTextColor(FG);e.setHintTextColor(Color.GRAY);
  e.setInputType(numeric?(InputType.TYPE_CLASS_NUMBER|(integer?0:InputType.TYPE_NUMBER_FLAG_DECIMAL)):InputType.TYPE_CLASS_TEXT);
  e.setShowSoftInputOnFocus(false);e.setContentDescription(id);e.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
  e.setMinHeight(dp(37));e.setPadding(dp(8),dp(3),dp(8),dp(3));return e;
 }
 private void layout(String mode)throws JSONException{
  key=forms.getJSONObject(index).getString("key");
  fields=forms.getJSONObject(index).getJSONArray("fields");
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BG);
  page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);page.setPadding(dp(14),dp(10),dp(14),dp(10));
  page.setFocusableInTouchMode(true);scroll.addView(page,new ScrollView.LayoutParams(-1,-2));setContentView(scroll);
  page.addView(text("ИЗОЛИРОВАННЫЙ ТЕСТ · "+(index+1)+" / "+forms.length(),null,13));
  page.addView(text(forms.getJSONObject(index).getString("name"),null,18));
  page.addView(text(key,"fx-guard",12));
  page.addView(text(runId,"fx-run",10));
  page.addView(text(mode,"fx-mode",10));
  page.requestFocus();
 }
 private void renderStart()throws JSONException{
  layout("start");
  page.addView(text("Синтетические данные. Рабочий журнал QVALON не подключён.",null,13));
  Button b=button("Добавить тестовую партию","fx-open");b.setOnClickListener(v->{try{renderForm();}catch(Exception e){showFailure("Ошибка формы");}});page.addView(b);
 }
 private void renderForm()throws JSONException{
  layout("form");
  dates=new Button[fields.length()];times=new Button[fields.length()];inputs=new EditText[fields.length()];
  for(int i=0;i<fields.length();i++){
   JSONObject f=fields.getJSONObject(i);String type=f.getString("type");final int field=i;
   page.addView(text(f.getString("label"),null,13));
   if("date".equals(type)||"datetime-local".equals(type)){
    LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);
    dates[i]=button("Выбрать дату","fx-date-"+i);
    row.addView(dates[i],new LinearLayout.LayoutParams(0,dp(42),1));
    dates[i].setOnClickListener(v->openPicker(field,"date"));
    if("datetime-local".equals(type)){
     times[i]=button("Время","fx-time-"+i);row.addView(times[i],new LinearLayout.LayoutParams(0,dp(42),1));times[i].setOnClickListener(v->openPicker(field,"time"));
    }
    page.addView(row);
   }else{
    inputs[i]=input("fx-input-"+i,"number".equals(type),false);page.addView(inputs[i],new LinearLayout.LayoutParams(-1,dp(42)));
   }
  }
  notice=text("","fx-notice",12);page.addView(notice);
  Button save=button("Сохранить тестовую запись","fx-save");save.setOnClickListener(v->save());page.addView(save);
 }
 private void openPicker(int field,String part){
  if(picker!=null&&picker.isShowing())return;
  final boolean date="date".equals(part);picker=new Dialog(this);
  LinearLayout holder=new LinearLayout(this);holder.setOrientation(LinearLayout.VERTICAL);holder.setPadding(dp(18),dp(12),dp(18),dp(12));
  holder.setBackgroundColor(BG);holder.addView(text(date?"Тестовая дата":"Тестовое время",null,18));
  holder.addView(text(runId+"|"+key+"|"+field+"|"+part,"fx-dialog-guard",10));
  String[] labels=date?new String[]{"День","Месяц","Год"}:new String[]{"Часы","Минуты"};
  EditText[] parts=new EditText[labels.length];
  for(int i=0;i<labels.length;i++){
   holder.addView(text(labels[i],null,12));parts[i]=input("fx-part-"+i,true,true);holder.addView(parts[i],new LinearLayout.LayoutParams(-1,dp(42)));
  }
  TextView err=text("",null,12);holder.addView(err);
  Button apply=button("Выбрать","fx-apply");holder.addView(apply);
  apply.setOnClickListener(v->{
   try{
    if(date){
     int d=Integer.parseInt(parts[0].getText().toString()),m=Integer.parseInt(parts[1].getText().toString()),y=Integer.parseInt(parts[2].getText().toString());
     dates[field].setText(LocalDate.of(y,m,d).toString());
    }else{
     int h=Integer.parseInt(parts[0].getText().toString()),m=Integer.parseInt(parts[1].getText().toString());
     LocalTime t=LocalTime.of(h,m);times[field].setText(String.format(Locale.ROOT,"%02d:%02d",t.getHour(),t.getMinute()));
    }
    picker.dismiss();
   }catch(Exception ex){err.setText("Некорректная дата или время");}
  });
  picker.setContentView(holder);picker.setCancelable(false);picker.show();
  if(picker.getWindow()!=null){picker.getWindow().setLayout(-1,-2);picker.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);}
 }
 private JSONArray readForm()throws JSONException{
  JSONArray rows=new JSONArray();
  for(int i=0;i<fields.length();i++){
   JSONObject f=fields.getJSONObject(i);String type=f.getString("type"),v;
   if("date".equals(type)||"datetime-local".equals(type)){
    v=dates[i].getText().toString();if("datetime-local".equals(type))v+="T"+times[i].getText().toString();
   }else v=inputs[i].getText().toString();
   if(!valid(type,v))throw new JSONException("Поле не заполнено: "+f.getString("label"));
   JSONObject row=new JSONObject();row.put("label",f.getString("label"));row.put("type",type);row.put("value",v);rows.put(row);
  }
  return rows;
 }
 private boolean insertOnce(String k,JSONArray rows)throws Exception{
  if(!k.startsWith("TEST/")||!runId.equals(getSharedPreferences(PREFS,MODE_PRIVATE).getString("run","")))throw new SecurityException("Not isolated");
  JSONObject actual=new JSONObject(getSharedPreferences(PREFS,MODE_PRIVATE).getString("records","{}"));
  if(actual.has(k))return false;
  actual.put(k,rows);
  if(!getSharedPreferences(PREFS,MODE_PRIVATE).edit().putString("records",actual.toString()).commit())throw new IOException("Save failed");
  records=new JSONObject(getSharedPreferences(PREFS,MODE_PRIVATE).getString("records","{}"));return true;
 }
 private void save(){
  try{
   JSONArray actual=readForm();
   if(!insertOnce(key,actual)){notice.setText("Повтор отклонён");return;}
   renderReadback();
  }catch(Exception e){notice.setText("Тестовая запись не сохранена: "+e.getMessage());}
 }
 private void renderReadback()throws Exception{
  layout("result");records=new JSONObject(getSharedPreferences(PREFS,MODE_PRIVATE).getString("records","{}"));
  JSONArray saved=records.getJSONArray(key);
  page.addView(text("Считано после сохранения · "+records.length(),"fx-stored-label",14));
  page.addView(text(String.valueOf(records.length()),"fx-stored",12));
  for(int i=0;i<saved.length();i++){
   JSONObject f=saved.getJSONObject(i);page.addView(text(f.getString("label"),null,12));page.addView(text(f.getString("value"),"fx-result-"+i,15));
  }
  retryResult=text("","fx-retry-result",12);page.addView(retryResult);
  Button retry=button("Повторить тестовый запрос","fx-retry");retry.setOnClickListener(v->{
   try{boolean added=insertOnce(key,saved);retryResult.setText(added?"ОШИБКА":"Повтор отклонён");}
   catch(Exception e){retryResult.setText("ОШИБКА");}
  });page.addView(retry);
  Button next=button(index+1==forms.length()?"Завершить проверку":"Следующая тестовая форма","fx-next");
  next.setOnClickListener(v->{
   try{if(index+1<forms.length()){index++;renderStart();}else showReport(lastReport);}
   catch(Exception e){showFailure("Ошибка следующей формы");}
  });page.addView(next);
 }
 static void deliver(String run,String report){
  lastReport=report;FixtureActivity a=active.get();if(a!=null&&run.equals(a.runId))a.runOnUiThread(()->a.showReport(report));
 }
 private void showFailure(String reason){
  try{JSONObject j=new JSONObject();j.put("status","error");j.put("message",reason);j.put("verified",0);showReport(j.toString());}catch(Exception e){finish();}
 }
 private void showReport(String report){
  if(picker!=null&&picker.isShowing())picker.dismiss();
  try{
   JSONObject r=new JSONObject(report);
   records=new JSONObject(getSharedPreferences(PREFS,MODE_PRIVATE).getString("records","{}"));
   getSharedPreferences(PREFS,MODE_PRIVATE).edit().putString("report",report).commit();
   page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);page.setPadding(dp(20),dp(24),dp(20),dp(24));page.setBackgroundColor(BG);
   setContentView(page);
   boolean passed="passed".equals(r.optString("status"))&&records.length()==22&&r.optInt("verified")==22;
   page.addView(text("QVALON Auto · нативный стенд",null,15));
   TextView title=text(passed?"22 / 22":"Остановлено","fx-report",34);title.setTextColor(passed?MINT:FG);page.addView(title);
   page.addView(text(passed?"Автоматический UI-тест завершён":"Ошибка теста: "+r.optString("message"),null,18));
   page.addView(text("Проверено форм: "+r.optInt("verified")+"\nСохранено тестовых записей: "+records.length()+"\nСверено полей: "+r.optInt("fields")+"\nДаты: "+r.optInt("dates")+" · Время: "+r.optInt("times")+"\nЧисла: "+r.optInt("numbers")+" · Текст: "+r.optInt("texts")+"\nОтклонено повторов: "+r.optInt("duplicates"),"fx-report-metrics",15));
   page.addView(text("Это изолированные формы самого QVALON Auto. Ни одна запись рабочего QVALON не создана и не изменена.",null,13));
   Button back=button("Вернуться в QVALON Auto","fx-back");back.setOnClickListener(v->finish());page.addView(back);
  }catch(Exception e){finish();}
 }
 @Override public void onBackPressed(){if(TaskNavigator.current!=null)TaskNavigator.current.cancelFixture();finish();}
 @Override protected void onDestroy(){if(active.get()==this)active.clear();if(picker!=null&&picker.isShowing())picker.dismiss();super.onDestroy();}
}

/** Accessibility runner with a hard package and session guard. Only synthetic forms in this APK are writable. */
final class FixtureRunner {
 private final TaskNavigator service;
 private final Handler handler=new Handler(Looper.getMainLooper());
 private final String runId;
 private JSONArray forms;
 private int index,field,phase,stalls,verified,fieldCount,dateCount,timeCount,numberCount,textCount,duplicates;
 private String part;
 private String[] components;
 private long started;
 private boolean running;
 private final Runnable tick=this::step;
 FixtureRunner(TaskNavigator service,String runId){this.service=service;this.runId=runId;}
 boolean isRunning(String id){return running&&runId.equals(id);}
 boolean isRunning(){return running;}
 void begin()throws Exception{
  forms=FixtureActivity.load(service);running=true;started=SystemClock.elapsedRealtime();FixtureActivity.lastReport="{\"status\":\"running\"}";later(600);
 }
 void cancel(){if(running)finish(false,"Тест остановлен");}
 private void later(long delay){if(running)handler.postDelayed(tick,delay);}
 private void waitUi(String reason){if(++stalls>50){finish(false,reason);return;}later(160);}
 private void progress(int next){phase=next;stalls=0;later(140);}
 private void finish(boolean ok,String message){
  if(!running)return;running=false;handler.removeCallbacks(tick);
  try{
   JSONObject report=new JSONObject();report.put("status",ok?"passed":"error");report.put("message",message);report.put("verified",verified);report.put("fields",fieldCount);report.put("dates",dateCount);report.put("times",timeCount);report.put("numbers",numberCount);report.put("texts",textCount);report.put("duplicates",duplicates);report.put("elapsedMs",SystemClock.elapsedRealtime()-started);
   FixtureActivity.deliver(runId,report.toString());
  }catch(Exception e){FixtureActivity.deliver(runId,"{\"status\":\"error\",\"message\":\"Report error\"}");}
 }
 private String tx(AccessibilityNodeInfo n){return n==null||n.getText()==null?"":n.getText().toString();}
 private boolean own(AccessibilityNodeInfo n){return n!=null&&n.getPackageName()!=null&&FixtureActivity.PACKAGE.contentEquals(n.getPackageName());}
 private void walk(AccessibilityNodeInfo n,String desc,List<AccessibilityNodeInfo> out,int depth){
  if(n==null||depth>50||out.size()>1)return;
  if(own(n)&&n.isVisibleToUser()&&n.getContentDescription()!=null&&desc.contentEquals(n.getContentDescription()))out.add(n);
  for(int i=0;i<n.getChildCount();i++)walk(n.getChild(i),desc,out,depth+1);
 }
 private AccessibilityNodeInfo find(AccessibilityNodeInfo r,String d){List<AccessibilityNodeInfo> a=new ArrayList<>();walk(r,d,a,0);return a.size()==1?a.get(0):null;}
 private boolean click(AccessibilityNodeInfo n){return own(n)&&n.isEnabled()&&n.isClickable()&&n.isVisibleToUser()&&n.performAction(AccessibilityNodeInfo.ACTION_CLICK);}
 private boolean set(AccessibilityNodeInfo n,String value){
  if(!own(n)||!n.isEnabled()||!n.isEditable()||!n.isVisibleToUser())return false;
  Bundle b=new Bundle();b.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,value);return n.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,b);
 }
 private boolean guard(AccessibilityNodeInfo r,String key,String mode){return runId.equals(tx(find(r,"fx-run")))&&key.equals(tx(find(r,"fx-guard")))&&mode.equals(tx(find(r,"fx-mode")));}
 private void step(){
  if(!running)return;
  if(SystemClock.elapsedRealtime()-started>180000){finish(false,"Превышено время изолированного теста");return;}
  AccessibilityNodeInfo r=service.getRootInActiveWindow();
  if(!own(r)){waitUi("Тестовое приложение не на экране");return;}
  try{
   JSONObject form=forms.getJSONObject(index);String key=form.getString("key");JSONArray fs=form.getJSONArray("fields");
   if(!key.startsWith("TEST/")){finish(false,"Запрещена запись вне стенда");return;}
   if(phase==0){
    if(!guard(r,key,"start")){waitUi("Не открылась тестовая форма "+key);return;}
    if(!click(find(r,"fx-open"))){waitUi("Кнопка добавления недоступна");return;}
    field=0;progress(1);return;
   }
   if(phase==1){
    if(!guard(r,key,"form")){waitUi("Не подтверждена форма "+key);return;}
    if(field>=fs.length()){
     // Verify every actual UI value immediately before saving.
     for(int i=0;i<fs.length();i++){
      JSONObject f=fs.getJSONObject(i);String type=f.getString("type"),v=f.getString("value"),actual;
      if("date".equals(type)||"datetime-local".equals(type)){actual=tx(find(r,"fx-date-"+i));if("datetime-local".equals(type))actual+="T"+tx(find(r,"fx-time-"+i));}
      else actual=tx(find(r,"fx-input-"+i));
      if(!v.equals(actual)){finish(false,"Предварительное чтение не совпало: "+key+" / "+i);return;}
     }
     if(!click(find(r,"fx-save"))){waitUi("Кнопка сохранения недоступна");return;}
     progress(5);return;
    }
    JSONObject f=fs.getJSONObject(field);String type=f.getString("type"),v=f.getString("value");
    if("date".equals(type)||"datetime-local".equals(type)){
     String wanted=v.substring(0,10);AccessibilityNodeInfo date=find(r,"fx-date-"+field);
     if(!wanted.equals(tx(date))){
      LocalDate d=LocalDate.parse(wanted);part="date";
      components=new String[]{String.format(Locale.ROOT,"%02d",d.getDayOfMonth()),String.format(Locale.ROOT,"%02d",d.getMonthValue()),String.valueOf(d.getYear())};
      if(!click(date)){waitUi("Не открылась дата");return;}progress(2);return;
     }
     if("datetime-local".equals(type)){
      String time=v.substring(11);AccessibilityNodeInfo node=find(r,"fx-time-"+field);
      if(!time.equals(tx(node))){part="time";components=time.split(":");if(!click(node)){waitUi("Не открылось время");return;}progress(2);return;}
     }
    }else{
     AccessibilityNodeInfo node=find(r,"fx-input-"+field);
     if(!v.equals(tx(node))){if(!set(node,v)){waitUi("Поле ввода недоступно");return;}progress(4);return;}
    }
    field++;stalls=0;later(25);return;
   }
   if(phase==2||phase==3){
    String expected=runId+"|"+key+"|"+field+"|"+part;
    if(!expected.equals(tx(find(r,"fx-dialog-guard")))){waitUi("Не подтверждён тестовый диалог "+part);return;}
    for(int i=0;i<components.length;i++){
     AccessibilityNodeInfo node=find(r,"fx-part-"+i);
     if(node==null){waitUi("Не найден компонент даты/времени");return;}
     if(!components[i].equals(tx(node))){
      if(phase==3){waitUi("Компонент даты/времени не принят");return;}
      if(!set(node,components[i])){waitUi("Не удалось ввести компонент");return;}
     }
    }
    if(phase==2){progress(3);return;}
    if(!click(find(r,"fx-apply"))){waitUi("Не удалось подтвердить дату/время");return;}progress(4);return;
   }
   if(phase==4){
    if(!guard(r,key,"form")){waitUi("Форма не вернулась после ввода");return;}
    JSONObject f=fs.getJSONObject(field);String type=f.getString("type"),v=f.getString("value");
    if("date".equals(type)||"datetime-local".equals(type)){
     if("date".equals(part)){
      if(!v.substring(0,10).equals(tx(find(r,"fx-date-"+field)))){waitUi("Дата не сохранена в форме");return;}
     }else if(!v.substring(11).equals(tx(find(r,"fx-time-"+field)))){waitUi("Время не сохранено в форме");return;}
    }else if(!v.equals(tx(find(r,"fx-input-"+field)))){waitUi("Поле не сохранило значение");return;}
    progress(1);return;
   }
   if(phase==5){
    if(!guard(r,key,"result")){waitUi("Не получен экран сохранённой записи "+key);return;}
    if(!String.valueOf(index+1).equals(tx(find(r,"fx-stored")))){finish(false,"Неверное число тестовых записей");return;}
    for(int i=0;i<fs.length();i++)if(!fs.getJSONObject(i).getString("value").equals(tx(find(r,"fx-result-"+i)))){finish(false,"Обратное чтение не совпало: "+key+" / "+i);return;}
    if(!click(find(r,"fx-retry"))){waitUi("Недоступен тест повторного запроса");return;}progress(6);return;
   }
   if(phase==6){
    if(!guard(r,key,"result")||!"Повтор отклонён".equals(tx(find(r,"fx-retry-result")))){waitUi("Повторный запрос не подтверждён как отклонённый");return;}
    if(!String.valueOf(index+1).equals(tx(find(r,"fx-stored")))){finish(false,"Повтор изменил число записей");return;}
    verified++;duplicates++;fieldCount+=fs.length();
    for(int i=0;i<fs.length();i++){String type=fs.getJSONObject(i).getString("type");switch(type){case "date":dateCount++;break;case "datetime-local":dateCount++;timeCount++;break;case "number":numberCount++;break;case "text":textCount++;break;}}
    if(index+1==forms.length()){finish(true,"Все тестовые формы сохранены и прочитаны");return;}
    if(!click(find(r,"fx-next"))){finish(false,"Не удалось перейти к следующей форме");return;}
    index++;field=0;progress(0);return;
   }
  }catch(Exception e){finish(false,"Ошибка изолированного теста: "+e.getClass().getSimpleName());}
 }
}
