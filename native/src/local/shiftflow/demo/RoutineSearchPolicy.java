package local.shiftflow.demo;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Pure rules for the daily task search. Never substitutes another date or executor. */
final class RoutineSearchPolicy {
 private static final String TITLE="Рутина - Продукты (UTC+03 Europe/Moscow)";
 private static final Pattern DATE=Pattern.compile("^(\\d{2})\\.(\\d{2})\\.(\\d{4}|\\d{2}) (\\d{2}):(\\d{2})$");
 static String normalized(String v){return v==null?"":v.replace('\u00a0',' ').replace('\u202f',' ').trim().replaceAll("\\s+"," ");}
 static boolean sameTitle(String v){return TITLE.equals(normalized(v).replace('\u2013','-').replace('\u2014','-'));}
 static boolean matchesDateTime(String text,LocalDate expected,LocalTime time){
  try{
   Matcher m=DATE.matcher(normalized(text));if(!m.matches())return false;
   int year=Integer.parseInt(m.group(3));if(m.group(3).length()==2)year+=2000;
   LocalDate actual=LocalDate.of(year,Integer.parseInt(m.group(2)),Integer.parseInt(m.group(1)));
   LocalTime at=LocalTime.of(Integer.parseInt(m.group(4)),Integer.parseInt(m.group(5)));
   return expected.equals(actual)&&time.equals(at);
  }catch(RuntimeException ex){return false;}
 }
 static boolean matchesDeadline(String value,LocalDate day){return matchesDateTime(value,day,LocalTime.of(23,59));}
 static boolean matchesStart(String value,LocalDate day){return matchesDateTime(value,day,LocalTime.of(0,1));}
 static boolean sameExecutor(String shown,String expected){
  String a=normalized(shown).replaceFirst("^Исполнители?:\\s*","").trim(),b=normalized(expected);
  return !b.isEmpty()&&a.equals(b);
 }
 static boolean canRetry(int round){return round>=1&&round<3;}
}
