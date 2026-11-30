package local.shiftflow.demo;
import java.time.*;
final class CashReminderPolicy {
 static final ZoneId MSK=ZoneId.of("Europe/Moscow");
 static String shiftDay(ZonedDateTime time){
  ZonedDateTime now=time.withZoneSameInstant(MSK);
  return (now.toLocalTime().isBefore(LocalTime.of(6,0))?now.toLocalDate().minusDays(1):now.toLocalDate()).toString();
 }
 static ZonedDateTime next(ZonedDateTime time,LocalTime reminder){
  ZonedDateTime now=time.withZoneSameInstant(MSK),at=now.toLocalDate().atTime(reminder).atZone(MSK);
  return at.isAfter(now)?at:at.plusDays(1);
 }
 static boolean shouldNotify(boolean enabled,boolean permitted,boolean resolved,String day,String last){
  return enabled&&permitted&&!resolved&&!day.equals(last);
 }
}
