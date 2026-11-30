package local.shiftflow.demo;
import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.Color;
import android.text.InputType;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.*;
import org.json.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.lang.ref.WeakReference;

/** Private local replica for the same BatchTransfer state machine. No original QVALON access. */
public final class TransferFixtureActivity extends Activity {
 static WeakReference<TransferFixtureActivity> active=new WeakReference<>(null);
 static volatile String report="{\"status\":\"idle\"}";
 private static final int BG=Color.rgb(12,25,34),FG=Color.rgb(225,240,239);
 private String run;
 private JSONArray forms,fields,records;
 private int index=0,filled=0,total=0;
 private LinearLayout page;
 private Button[] date,time;
 private EditText[] input;
 private TextView[] makerValue;
 private void showMakerPicker(int k,String wanted){
  Dialog d=new Dialog(this);picker=d;
  LinearLayout body=col(null);body.setPadding(dp(12),dp(12),dp(12),dp(12));body.setBackgroundColor(BG);
  body.addView(txt("Изготовитель","tvQuestion",16));
  body.addView(txt("Ответ не выбран","tvAnswer",13));
  EditText search=new EditText(this);search.setId(rid("etSearch"));search.setHint("Поиск по названию");search.setTextColor(FG);search.setSingleLine(true);search.setShowSoftInputOnFocus(false);body.addView(search);
  LinearLayout options=col("recyclerView");body.addView(options);
  String[] choices={"TEST-ONLY OTHER",wanted,"OTHER TEST SUPPLIER"};
  Runnable update=()->{
   options.removeAllViews();
   String q=search.getText().toString();
   for(String choice:choices)if(choice.toLowerCase(Locale.ROOT).contains(q.toLowerCase(Locale.ROOT))){
    // The similar candidate deliberately disappears only after exact-match filtering.
    if(q.equals(wanted)&&!choice.equals(wanted))continue;
    RadioButton rb=new RadioButton(this);rb.setId(rid("rb"));rb.setText(choice);rb.setTextColor(FG);rb.setOnClickListener(v->{makerValue[k].setText(choice);d.dismiss();});options.addView(rb);
   }
  };
  search.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int count,int after){}public void onTextChanged(CharSequence s,int st,int before,int count){update.run();}public void afterTextChanged(android.text.Editable e){}});
  update.run();d.setContentView(body);d.show();if(d.getWindow()!=null)d.getWindow().setLayout(-1,-2);
 }
 private Dialog picker;
 private TextView status;
 private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 private int rid(String n){int id=getResources().getIdentifier(n,"id",getPackageName());if(id==0)throw new IllegalStateException("Missing "+n);return id;}
 @Override public void onCreate(Bundle b){
  super.onCreate(b);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
  getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
  run=getIntent().getStringExtra("run");
  if(run==null||TaskNavigator.current==null||!TaskNavigator.current.isActualFixture(run)){finish();return;}
  active=new WeakReference<>(this);
  try{forms=FixtureActivity.load(this);setup(0);}catch(Exception e){showReport(false,"Старт стенда: "+e.getMessage(),0,0,0);}
 }
 private TextView txt(String s,String id,int sp){
  TextView v=new TextView(this);v.setText(s);v.setTextSize(sp);v.setTextColor(FG);if(id!=null){v.setId(rid(id));v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);}
  v.setPadding(dp(4),dp(3),dp(4),dp(3));return v;
 }
 private LinearLayout col(String id){
  LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.VERTICAL);
  if(id!=null){v.setId(rid(id));v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);}return v;
 }
 private Button btn(String s,String id){Button b=new Button(this);b.setAllCaps(false);b.setText(s);b.setTextSize(13);b.setMinimumHeight(dp(40));b.setMinHeight(dp(40));if(id!=null)b.setId(rid(id));return b;}
 private void base()throws Exception{
  page=col(null);page.setPadding(dp(12),dp(8),dp(12),dp(8));page.setBackgroundColor(BG);page.setFocusableInTouchMode(true);
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BG);scroll.addView(page);setContentView(scroll);
  page.addView(txt("ИЗОЛИРОВАННЫЙ СТЕНД · "+(index+1)+" / 22",null,12));
  TextView guard=txt(run+"|"+forms.getJSONObject(index).getString("key"),null,10);guard.setContentDescription("actual-fx-guard");page.addView(guard);
  LinearLayout bar=col("toolbar");bar.addView(txt(forms.getJSONObject(index).getString("name"),null,16));page.addView(bar);
  page.requestFocus();
 }
 private JSONArray copy(JSONArray a)throws Exception{return new JSONArray(a.toString());}
 private void setup(int i)throws Exception{
  index=i;fields=forms.getJSONObject(i).getJSONArray("fields");
  records=new JSONArray();filled=i%2;
  if(filled==1){
   JSONArray old=copy(fields);
   // For several cases the distinct existing batch deliberately has equal values.
   if(i%4==1)for(int k=0;k<old.length();k++)if(old.getJSONObject(k).getString("type").equals("number")&&old.getJSONObject(k).getString("label").startsWith("Количество"))old.getJSONObject(k).put("value","9");
   records.put(old);
  }
  total=1;showViewer();
 }
 private String display(JSONObject f)throws Exception{
  String type=f.getString("type"),v=f.getString("value");
  if("date".equals(type))return LocalDate.parse(v).format(BatchTransfer.DATE);
  if("datetime-local".equals(type))return LocalDateTime.parse(v).format(BatchTransfer.DT);
  if("number".equals(type))return new java.math.BigDecimal(v).setScale(1).toPlainString();
  return v;
 }
 private void showViewer()throws Exception{
  base();page.addView(txt(filled+" / "+total,"progressFill",14));
  LinearLayout list=col("rvApplications");page.addView(list);
  for(int i=0;i<filled;i++){
   LinearLayout card=col("applicationCard");card.setClickable(true);card.setPadding(dp(2),dp(3),dp(2),dp(3));card.setBackgroundColor(Color.rgb(26,45,53));
   JSONArray saved=records.getJSONArray(i);
   for(int k=0;k<saved.length();k++){
    JSONObject f=saved.getJSONObject(k);LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);row.setId(rid("llRow1"));row.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
    TextView l=txt(f.getString("label"),"tvRow1Key",11),v=txt(display(f),"tvRow1Value",12);
    row.addView(l,new LinearLayout.LayoutParams(0,dp(39),1));row.addView(v,new LinearLayout.LayoutParams(0,dp(39),1));card.addView(row);
   }
   list.addView(card);View space=new View(this);list.addView(space,new LinearLayout.LayoutParams(-1,dp(5)));
  }
  if(filled<total){LinearLayout empty=col("applicationCard");empty.setClickable(true);empty.addView(txt("Не заполнено","tvIsDraft",14));empty.setOnClickListener(v->{try{showEditor();}catch(Exception e){throw new IllegalStateException(e);}});list.addView(empty);}
  Button add=btn("ДОБАВИТЬ","btnAdd");add.setOnClickListener(v->{try{total++;showEditor();}catch(Exception e){throw new IllegalStateException(e);}});page.addView(add);
 }
 private boolean hasField(String label)throws Exception{
  for(int i=0;i<fields.length();i++)if(BatchTransfer.cleanLabel(fields.getJSONObject(i).getString("label")).equals(label))return true;
  return false;
 }
 // Simulate optional questions that the saved-record viewer omits for every product.
 private void addOptionalFields(LinearLayout list)throws Exception{
  if(!hasField("Срок годности по этикетке ресторана")){
   LinearLayout optional=col(null);optional.addView(txt("Срок годности по этикетке","tvTitle",12));LinearLayout c=col("container");
   c.addView(btn("Не выбрано",null));c.addView(btn("Не выбрано",null));optional.addView(c);list.addView(optional);
  }
  if(!hasField("Списано (если всё продано, внеси 0)")){
   LinearLayout optional=col(null);optional.addView(txt("Списано (если всё продано, внеси 0)","tvTitle",12));LinearLayout c=col("container");
   EditText e=new EditText(this);e.setId(rid("etSurveyInput"));e.setShowSoftInputOnFocus(false);c.addView(e);optional.addView(c);list.addView(optional);
  }
 }
 private void showEditor()throws Exception{
  base();LinearLayout list=col("rvQuickSurveyQuestions");page.addView(list);date=new Button[fields.length()];time=new Button[fields.length()];input=new EditText[fields.length()];makerValue=new TextView[fields.length()];
  for(int i=0;i<fields.length();i++){
   JSONObject f=fields.getJSONObject(i);String type=f.getString("type");final int k=i;
   LinearLayout row=col(null);row.addView(txt(f.getString("label")+" *","tvTitle",12));
   LinearLayout control=new LinearLayout(this);control.setOrientation(LinearLayout.HORIZONTAL);control.setId(rid("container"));control.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);row.addView(control);
   if(BatchTransfer.isMaker(f.getString("label"))){
    makerValue[i]=txt("Ответ не выбран","tvAnswer",13);
    Button choose=btn("ВЫБРАТЬ","btnSetAnswer");
    choose.setOnClickListener(v->{try{showMakerPicker(k,fields.getJSONObject(k).getString("value"));}catch(Exception e){throw new IllegalStateException(e);}});
    control.addView(makerValue[i],new LinearLayout.LayoutParams(0,dp(42),1));control.addView(choose);
   }else if(type.equals("date")||type.equals("datetime-local")){
    date[i]=btn("Не выбрано",null);control.addView(date[i],new LinearLayout.LayoutParams(0,dp(42),1));
    date[i].setOnClickListener(v->{
     LocalDate initial=LocalDate.of(2031,4,15);
     // Cross-month navigation is exercised by the actual date picker.
     DatePickerDialog p=new DatePickerDialog(this,(view,y,m,d)->date[k].setText(LocalDate.of(y,m+1,d).format(BatchTransfer.DATE)),initial.getYear(),initial.getMonthValue()-1,initial.getDayOfMonth());
     picker=p;p.show();
    });
    if(type.equals("datetime-local")){
     time[i]=btn("Не выбрано",null);control.addView(time[i],new LinearLayout.LayoutParams(0,dp(42),1));
     time[i].setOnClickListener(v->{TimePickerDialog p=new TimePickerDialog(this,(view,h,m)->time[k].setText(String.format(Locale.ROOT,"%02d:%02d",h,m)),16,1,true);picker=p;p.show();});
    }
   }else{
    EditText e=new EditText(this);e.setId(rid("etSurveyInput"));e.setTextColor(FG);e.setTextSize(14);e.setSingleLine(true);e.setShowSoftInputOnFocus(false);
    e.setInputType(type.equals("number")?InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL:InputType.TYPE_CLASS_TEXT);
    control.addView(e,new LinearLayout.LayoutParams(-1,dp(42)));input[i]=e;
   }
   list.addView(row);
  }
  addOptionalFields(list);
  status=txt("",null,11);page.addView(status);
  Button save=btn("СОХРАНИТЬ","btnSave");save.setOnClickListener(v->{try{
   JSONArray a=new JSONArray();for(int i=0;i<fields.length();i++){
    JSONObject f=fields.getJSONObject(i);String type=f.getString("type"),v1;
    if(BatchTransfer.isMaker(f.getString("label")))v1=makerValue[i].getText().toString();
    else if(type.equals("date"))v1=date[i].getText().toString();
    else if(type.equals("datetime-local"))v1=date[i].getText()+" "+time[i].getText();
    else v1=input[i].getText().toString();
    JSONObject out=new JSONObject();out.put("label",f.getString("label"));out.put("type",type);out.put("value",BatchTransfer.canon(type,v1));a.put(out);
   }
   if(filled>=total)throw new IllegalStateException("Повтор сохранения");
   records.put(a);filled++;
   // Persist in the fixture's own store, not the work journal.
   String key=run+"/"+forms.getJSONObject(index).getString("key");
   if(!getSharedPreferences("isolated-actual-fixture-records",MODE_PRIVATE).edit().putString(key,records.toString()).commit())throw new IllegalStateException("Storage");
   records=new JSONArray(getSharedPreferences("isolated-actual-fixture-records",MODE_PRIVATE).getString(key,"[]"));
   showViewer();
  }catch(Exception e){status.setText("Ошибка тестового сохранения: "+e.getMessage());}});page.addView(save);
 }
 static void advance(String id,int i)throws Exception{TransferFixtureActivity a=active.get();if(a==null||!id.equals(a.run))throw new IllegalStateException("Стенд закрыт");a.setup(i);}
 static void finishRun(String id,boolean ok,String message,int verified,int fields,int duplicates){
  TransferFixtureActivity a=active.get();if(a!=null&&id.equals(a.run))a.showReport(ok,message,verified,fields,duplicates);
  try{JSONObject r=new JSONObject();r.put("status",ok?"passed":"error");r.put("message",message);r.put("verified",verified);r.put("fields",fields);r.put("duplicates",duplicates);report=r.toString();}catch(Exception ignored){}
 }
 private void showReport(boolean ok,String message,int verified,int nfields,int duplicates){
  if(picker!=null&&picker.isShowing())picker.dismiss();
  page=col(null);page.setBackgroundColor(BG);page.setPadding(dp(20),dp(24),dp(20),dp(24));setContentView(page);
  page.addView(txt("QVALON Auto · проверка модуля переноса",null,16));
  page.addView(txt(verified+" / 22",null,35));page.addView(txt(ok?"Перенос на стенде пройден":"Стенд остановлен",null,20));
  page.addView(txt("Формы: "+verified+"\nСверено полей: "+nfields+"\nБлокировано повторов: "+duplicates+"\n"+message,null,15));
  page.addView(txt("Использован тот же код заполнения и сохранения и системные календари Android. Все данные тестовые, оригинальный QVALON не изменялся.",null,13));
  Button back=btn("Вернуться",null);back.setOnClickListener(v->finish());page.addView(back);
 }
 @Override public void onBackPressed(){if(TaskNavigator.current!=null)TaskNavigator.current.cancelActualFixture();finish();}
 @Override protected void onDestroy(){if(active.get()==this)active.clear();if(picker!=null&&picker.isShowing())picker.dismiss();super.onDestroy();}
}

final class ActualFixtureRunner {
 final TaskNavigator service; final String run; private final Handler h=new Handler(Looper.getMainLooper());
 private JSONArray forms; private BatchTransfer writer; private int index,verified,nfields,duplicates; private long started; private boolean running;
 private final Runnable tick=this::step;
 ActualFixtureRunner(TaskNavigator s,String id){service=s;run=id;}
 boolean running(){return running;}
 boolean running(String id){return running&&run.equals(id);}
 void begin()throws Exception{forms=FixtureActivity.load(service);running=true;started=SystemClock.elapsedRealtime();TransferFixtureActivity.report="{\"status\":\"running\"}";h.postDelayed(tick,700);}
 void cancel(){if(running)finish(false,"Тест остановлен");}
 private void finish(boolean ok,String why){if(!running)return;running=false;h.removeCallbacks(tick);if(writer!=null&&!writer.saved)writer.fail(why);TransferFixtureActivity.finishRun(run,ok,why,verified,nfields,duplicates);}
 private void walk(AccessibilityNodeInfo n,List<AccessibilityNodeInfo> a){if(n==null||a.size()>1200)return;a.add(n);for(int i=0;i<n.getChildCount();i++)walk(n.getChild(i),a);}
 private boolean hasGuard(AccessibilityNodeInfo r,String wanted){
  List<AccessibilityNodeInfo> a=new ArrayList<>();walk(r,a);
  for(AccessibilityNodeInfo n:a)if(n.isVisibleToUser()&&"actual-fx-guard".contentEquals(n.getContentDescription()==null?"":n.getContentDescription())&&wanted.contentEquals(n.getText()==null?"":n.getText()))return true;
  return false;
 }
 private void step(){
  if(!running)return;
  if(SystemClock.elapsedRealtime()-started>280000){finish(false,"Истекло время теста");return;}
  AccessibilityNodeInfo r=service.getRootInActiveWindow();
  if(r==null||r.getPackageName()==null||!"local.shiftflow.demo".contentEquals(r.getPackageName())){finish(false,"Тестовое приложение не активно");return;}
  try{
   JSONObject form=forms.getJSONObject(index);
   if(writer==null){
    if(!hasGuard(r,run+"|"+form.getString("key"))){h.postDelayed(tick,250);return;}
    writer=BatchTransfer.fixture(service,form,run);writer.preflight();
   }
   if(writer.step(r,index%2,1,"TEST/TASK/"+run,"TEST/RESPONSE/"+run,"В работе")){
    verified++;nfields+=form.getJSONArray("fields").length();
    boolean blocked=false;try{BatchTransfer.fixture(service,form,run);}catch(IllegalStateException e){blocked=true;}
    if(!blocked){finish(false,"Повтор запроса не заблокирован");return;}duplicates++;
    writer=null;index++;
    if(index==forms.length()){finish(true,"22 новые тестовые записи сохранены, исходные тестовые партии не изменены.");return;}
    TransferFixtureActivity.advance(run,index);
   }
   h.postDelayed(tick,180);
  }catch(Exception e){finish(false,"Форма "+(index+1)+": "+(e.getMessage()==null?e.getClass().getSimpleName():e.getMessage()));}
 }
}
