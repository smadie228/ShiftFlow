package local.shiftflow.demo;

/** Only known, truly blank optional fields may be omitted from a saved-record schema. */
final class FormFieldPolicy {
 private static final String LABEL="Срок годности по этикетке ресторана";
 private static final String WASTE="Списано (если всё продано, внеси 0)";
 static String normalized(String s){return s==null?"":s.replace('\u00a0',' ').replace('\u202f',' ').trim().replaceAll("\\s+"," ");}
 static String label(String s){
  String v=normalized(s).replaceFirst("\\s*\\*\\s*$","").trim();
  return "Срок годности по этикетке".equals(v)?LABEL:v;
 }
 static boolean canSkipEditor(String raw){
  String v=normalized(raw);
  return !v.endsWith("*")&&(LABEL.equals(label(v))||WASTE.equals(label(v)));
 }
 static boolean blank(String raw){
  String v=normalized(raw);
  return v.isEmpty()||"Не выбрано".equals(v)||"Не выбрано Не выбрано".equals(v)||"Ответ не выбран".equals(v)||"Выбрать ответ".equals(v)||"Выберите ответ".equals(v);
 }
 static boolean canSkipSaved(String raw,String value){return canSkipEditor(raw)&&blank(value);}
}
