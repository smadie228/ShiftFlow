package local.shiftflow.demo;
public final class FormFieldPolicyTest {
 static int n;
 static void yes(boolean v,String msg){if(!v)throw new AssertionError(msg);n++;System.out.println("PASS "+msg);}
 public static void main(String[] args){
  String label="Срок годности по этикетке ресторана",alias="Срок годности по этикетке",waste="Списано (если всё продано, внеси 0)";
  yes(FormFieldPolicy.label(alias).equals(label),"same restaurant label in viewer and editor");
  yes(FormFieldPolicy.label("  "+label+" * ").equals(label),"required marker stripped for label matching");
  yes(FormFieldPolicy.label("Количество\u00a0пакетов").equals("Количество пакетов"),"nonbreaking space");
  yes(FormFieldPolicy.canSkipEditor(label),"optional restaurant expiry in any product");
  yes(FormFieldPolicy.canSkipEditor(alias),"optional restaurant expiry alias");
  yes(FormFieldPolicy.canSkipEditor(waste),"optional write-off in any product");
  yes(!FormFieldPolicy.canSkipEditor(label+" *"),"required expiry cannot be skipped");
  yes(!FormFieldPolicy.canSkipEditor(waste+" *"),"required write-off cannot be skipped");
  yes(!FormFieldPolicy.canSkipEditor("Новое поле"),"unknown field cannot be skipped");
  yes(!FormFieldPolicy.canSkipEditor("Количество пакетов"),"required quantity cannot be skipped");
  yes(FormFieldPolicy.canSkipSaved(label,"Не выбрано Не выбрано"),"blank date pair");
  yes(FormFieldPolicy.canSkipSaved(waste,""),"blank optional number");
  yes(!FormFieldPolicy.canSkipSaved(waste,"0"),"actual zero is not blank");
  yes(!FormFieldPolicy.canSkipSaved(label,"30.11.2026 08:00"),"actual date cannot be ignored");
  yes(!FormFieldPolicy.canSkipSaved("Новое поле",""),"unknown saved field cannot be ignored");
  yes(!FormFieldPolicy.canSkipSaved(waste+" *",""),"required saved field cannot be ignored");
  System.out.println("TOTAL "+n+"/"+n+" form policy checks");
 }
}