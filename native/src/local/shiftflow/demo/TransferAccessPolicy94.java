package local.shiftflow.demo;
import java.text.Normalizer;
import java.util.Locale;
/** Respect explicit restrictions and authentication challenges; never dismiss or solve them. */
final class TransferAccessPolicy94 {
 private TransferAccessPolicy94(){}
 static String normalized(String text){
  return Normalizer.normalize(text==null?"":text,Normalizer.Form.NFKC).toLowerCase(Locale.ROOT).replace('ё','е').replaceAll("\\s+"," ").trim();
 }
 static String classify(String raw){
  String t=normalized(raw);
  if(t.isEmpty()||t.length()>800)return "";
  if(t.contains("слишком много запросов")||t.contains("превышен лимит запросов")||t.contains("too many requests")||t.startsWith("http 429"))return "rate";
  if(t.contains("подтвердите, что вы не робот")||t.contains("подтвердите что вы не робот")||t.contains("verify you are human")||t.contains("verify that you are human")||t.equals("captcha")||t.contains("проверка безопасности: captcha"))return "challenge";
  if(t.contains("учетная запись заблокирована")||t.contains("аккаунт заблокирован")||t.contains("доступ заблокирован")||t.contains("доступ запрещен")||t.contains("account suspended")||t.contains("account blocked")||t.equals("access denied")||t.equals("403 forbidden")||t.startsWith("http 403"))return "access";
  if(t.contains("сеанс истек")||t.contains("сессия истекла")||t.contains("session expired")||t.equals("требуется повторный вход")||t.equals("войдите в аккаунт")||t.equals("sign in to continue")||t.equals("401 unauthorized")||t.startsWith("http 401"))return "auth";
  return "";
 }
 static boolean known(String s){return "rate".equals(s)||"challenge".equals(s)||"access".equals(s)||"auth".equals(s)||"storage".equals(s);}
 static String message(String s){
  String why="rate".equals(s)?"Сервис ограничил частоту запросов.":"challenge".equals(s)?"Сервис запросил проверку безопасности.":"access".equals(s)?"Сервис ограничил доступ.":"auth".equals(s)?"Сервис требует повторной авторизации.":"Не удалось надёжно прочитать состояние защиты.";
  return "Автоматический перенос остановлен. "+why+" Проверь QVALON вручную и уточни разрешение у администратора. Автоматического повтора не будет.";
 }
}
