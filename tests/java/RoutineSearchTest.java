package local.shiftflow.demo;
import java.time.*;
public class RoutineSearchTest {
 static int n=0;
 static void check(boolean v,String s){if(!v)throw new AssertionError(s);n++;System.out.println("PASS "+s);}
 public static void main(String[] args){
  LocalDate today=LocalDate.of(2026,11,30);
  check(RoutineSearchPolicy.matchesDeadline("30.11.26 23:59",today),"current date");
  check(RoutineSearchPolicy.matchesDeadline("30.11.2026  23:59",today),"four digit year");
  check(RoutineSearchPolicy.matchesDeadline("30.11.26\u00a023:59",today),"nonbreaking space");
  check(!RoutineSearchPolicy.matchesDeadline("29.11.26 23:59",today),"yesterday rejected");
  check(!RoutineSearchPolicy.matchesDeadline("01.12.26 23:59",today),"tomorrow rejected");
  check(!RoutineSearchPolicy.matchesDeadline("30.11.26 23:58",today),"wrong time rejected");
  check(!RoutineSearchPolicy.matchesDeadline("31.11.26 23:59",today),"invalid calendar date rejected");
  check(RoutineSearchPolicy.matchesStart("30.11.2026 00:01",today),"start date and time");
  check(!RoutineSearchPolicy.matchesStart("29.11.26 00:01",today),"old task start rejected");
  check(RoutineSearchPolicy.sameTitle("Рутина – Продукты (UTC+03 Europe/Moscow)"),"dash variant");
  check(!RoutineSearchPolicy.sameTitle("Рутина - Продукты (UTC+04 Europe/Moscow)"),"other time zone rejected");
  check(!RoutineSearchPolicy.sameTitle("Рутина - Продукты - тест (UTC+03 Europe/Moscow)"),"different title rejected");
  check(RoutineSearchPolicy.sameExecutor("Исполнители:  NAME  Surname","NAME Surname"),"executor whitespace");
  check(!RoutineSearchPolicy.sameExecutor("NAME Other","NAME Surname"),"different executor rejected");
  check(RoutineSearchPolicy.canRetry(1)&&RoutineSearchPolicy.canRetry(2)&&!RoutineSearchPolicy.canRetry(3),"bounded sync retries");
  System.out.println("TOTAL "+n+"/"+n+" current routine checks");
 }
}