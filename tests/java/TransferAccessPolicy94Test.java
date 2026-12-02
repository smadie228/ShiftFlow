package local.shiftflow.demo;
public final class TransferAccessPolicy94Test {
 static int n;
 static void expect(String raw,String reason){if(!reason.equals(TransferAccessPolicy94.classify(raw)))throw new AssertionError(raw);n++;}
 public static void main(String[] args){
  expect("Слишком много запросов","rate");expect("Превышен лимит запросов","rate");expect("HTTP 429: Too Many Requests","rate");
  expect("Подтвердите, что вы не робот","challenge");expect("Verify you are human","challenge");expect("CAPTCHA","challenge");
  expect("Учётная запись заблокирована","access");expect("Доступ запрещён","access");expect("403 Forbidden","access");
  expect("Сеанс истёк","auth");expect("Session expired","auth");expect("Войдите в аккаунт","auth");expect("HTTP 401","auth");
  expect("В работе","");expect("Синхронизация…","");expect("Количество пакетов","");expect("Дата изготовления","");expect("Ошибка сети","");expect("403 пакета","");expect("429","");expect("","");expect(null,"");
  if(!TransferAccessPolicy94.known("storage")||TransferAccessPolicy94.known("")||TransferAccessPolicy94.known("other"))throw new AssertionError("reason");n++;
  if(!TransferAccessPolicy94.message("challenge").contains("Автоматического повтора не будет."))throw new AssertionError("message");n++;
  System.out.println("PASS "+n+"/"+n+" explicit access restrictions and non-matches");
 }
}
