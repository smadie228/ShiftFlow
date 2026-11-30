package local.shiftflow.demo;
import java.time.*;
public final class CashReminderTest {
 static int n;
 static void check(boolean condition,String label){if(!condition)throw new AssertionError(label);n++;}
 public static void main(String[] a){
  ZoneId m=CashReminderPolicy.MSK;
  ZonedDateTime night=ZonedDateTime.of(2031,4,15,3,0,0,0,m);
  check(CashReminderPolicy.shiftDay(night).equals("2031-04-14"),"night shift");
  check(CashReminderPolicy.shiftDay(night.plusHours(3)).equals("2031-04-15"),"day shift");
  check(CashReminderPolicy.shiftDay(ZonedDateTime.of(2031,1,1,2,0,0,0,m)).equals("2030-12-31"),"year boundary");
  check(CashReminderPolicy.shiftDay(night.withZoneSameInstant(ZoneId.of("UTC"))).equals("2031-04-14"),"Moscow zone");
  check(CashReminderPolicy.next(night.minusMinutes(1),LocalTime.of(3,0)).equals(night),"upcoming");
  check(CashReminderPolicy.next(night,LocalTime.of(3,0)).equals(night.plusDays(1)),"tomorrow");
  check(CashReminderPolicy.next(night.withZoneSameInstant(ZoneId.of("Europe/Stockholm")),LocalTime.of(3,0)).equals(night.plusDays(1)),"independent zone");
  check(CashReminderPolicy.shouldNotify(true,true,false,"2031-04-15","2031-04-14"),"unresolved shift");
  check(!CashReminderPolicy.shouldNotify(false,true,false,"2031-04-15",""),"disabled");
  check(!CashReminderPolicy.shouldNotify(true,false,false,"2031-04-15",""),"permission");
  check(!CashReminderPolicy.shouldNotify(true,true,true,"2031-04-15",""),"closed or skipped");
  check(!CashReminderPolicy.shouldNotify(true,true,false,"2031-04-15","2031-04-15"),"no repeat");
  System.out.println("PASS "+n+"/"+n+" reminder policy checks");
 }
}
