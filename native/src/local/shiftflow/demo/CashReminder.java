package local.shiftflow.demo;
import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.Build;
import java.time.*;
import org.json.*;

/** Private local daily notification. Contains no amounts or cash details. */
public final class CashReminder extends BroadcastReceiver{
 static final ZoneId MSK=CashReminderPolicy.MSK;
 static final String ACTION="local.shiftflow.demo.CASH_REMINDER",CHANNEL="cash-close-v1";
 static final int ID=8701;
 private static JSONObject readBook(Context c)throws Exception{
  String raw=CashStore.read(c);
  if("!error".equals(raw))throw new IllegalStateException();
  return raw.isEmpty()?new JSONObject():new JSONObject(raw);
 }
 private static PendingIntent alarm(Context c){return PendingIntent.getBroadcast(c,ID,new Intent(c,CashReminder.class).setAction(ACTION),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
 static boolean notifications(Context c){
  NotificationManager nm=c.getSystemService(NotificationManager.class);
  if(nm==null||!nm.areNotificationsEnabled())return false;
  if(Build.VERSION.SDK_INT>=33&&c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return false;
  NotificationChannel ch=nm.getNotificationChannel(CHANNEL);return ch==null||ch.getImportance()!=NotificationManager.IMPORTANCE_NONE;
 }
 static boolean exact(Context c){
  AlarmManager am=c.getSystemService(AlarmManager.class);
  return am!=null&&(Build.VERSION.SDK_INT<31||am.canScheduleExactAlarms());
 }
 static void channel(Context c){
  NotificationManager nm=c.getSystemService(NotificationManager.class);
  if(nm!=null){NotificationChannel ch=new NotificationChannel(CHANNEL,"Закрытие смены",NotificationManager.IMPORTANCE_DEFAULT);ch.setDescription("Ежедневное напоминание о завершении кассы");ch.setLockscreenVisibility(Notification.VISIBILITY_PRIVATE);nm.createNotificationChannel(ch);}
 }
 static void schedule(Context c){
  try{
   AlarmManager am=c.getSystemService(AlarmManager.class);if(am==null)return;
   JSONObject s=readBook(c).optJSONObject("settings");PendingIntent pi=alarm(c);
   if(s!=null&&!s.optBoolean("reminder",true)){am.cancel(pi);cancelNotification(c);return;}
   LocalTime time=LocalTime.parse(s==null?"03:00":s.optString("reminderTime","03:00"));
   ZonedDateTime next=CashReminderPolicy.next(ZonedDateTime.now(MSK),time);
   long when=next.toInstant().toEpochMilli();
   try{if(exact(c))am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,pi);else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,pi);}
   catch(SecurityException e){am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,pi);}
  }catch(Exception ignored){}
 }
 static void cancelNotification(Context c){NotificationManager nm=c.getSystemService(NotificationManager.class);if(nm!=null)nm.cancel(ID);}
 static void afterSave(Context c,String raw){
  try{
   JSONObject b=new JSONObject(raw);JSONObject s=b.getJSONObject("settings"),active=b.optJSONObject("active"),marks=b.optJSONObject("markers");
   ZonedDateTime now=ZonedDateTime.now(MSK);String date=shiftDay(now);
   String shown=c.getSharedPreferences("cash-reminder-state",Context.MODE_PRIVATE).getString("shownShift","");
   if(!s.optBoolean("reminder",true)||(marks!=null&&((active==null&&marks.has(date))||(!shown.isEmpty()&&marks.has(shown)))))cancelNotification(c);
  }catch(Exception ignored){}
 }
 static String shiftDay(ZonedDateTime now){return CashReminderPolicy.shiftDay(now);}
 @Override public void onReceive(Context c,Intent i){
  if(!ACTION.equals(i.getAction())){schedule(c);return;}
  try{
   JSONObject book=readBook(c),s=book.optJSONObject("settings"),marks=book.optJSONObject("markers");
   if(s!=null&&!s.optBoolean("reminder",true))return;
   if(!notifications(c))return;
   ZonedDateTime now=ZonedDateTime.now(MSK);
   // Use the nominal scheduled local time to assign the shift even if Android delays delivery.
   LocalTime time=LocalTime.parse(s==null?"03:00":s.optString("reminderTime","03:00"));
   ZonedDateTime intended=now.toLocalDate().atTime(time).atZone(MSK);
   if(intended.isAfter(now))intended=intended.minusDays(1);
   // A delayed alarm from a prior day should not generate an extra reminder.
   if(!intended.toLocalDate().equals(now.toLocalDate()))return;
   JSONObject active=book.optJSONObject("active");
   String date=active==null?shiftDay(intended):active.optString("day",shiftDay(intended));
   if(marks!=null&&marks.has(date))return;
   SharedPreferences state=c.getSharedPreferences("cash-reminder-state",Context.MODE_PRIVATE);
   String today=now.toLocalDate().toString();
   if(!CashReminderPolicy.shouldNotify(s==null||s.optBoolean("reminder",true),notifications(c),marks!=null&&marks.has(date),today,state.getString("last","")))return;
   channel(c);
   Intent open=new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra("cashOpen",true);
   PendingIntent tap=PendingIntent.getActivity(c,ID,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
   Notification note=new Notification.Builder(c,CHANNEL).setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("Закрытие смены").setContentText("Открой текущий этап закрытия кассы в ShiftFlow.").setContentIntent(tap).setAutoCancel(true).setVisibility(Notification.VISIBILITY_PRIVATE).build();
   NotificationManager nm=c.getSystemService(NotificationManager.class);
   if(nm!=null){nm.notify(ID,note);state.edit().putString("last",today).putString("shownShift",date).apply();}
  }catch(Exception ignored){}finally{schedule(c);}
 }
}
