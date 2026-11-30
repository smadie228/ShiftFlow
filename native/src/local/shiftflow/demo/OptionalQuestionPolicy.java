package local.shiftflow.demo;

/** Only the specific, blank extra questions known to the routine may be left untouched. */
final class OptionalQuestionPolicy {
 static boolean isMilk(String product){
  return "Смесь молочная для коктейля".equals(product)||"Смесь молочная для мороженого".equals(product);
 }
 static boolean isRestaurantDate(String label){
  return "Срок годности по этикетке ресторана".equals(label)||"Срок годности по этикетке".equals(label);
 }
 static boolean known(String label){
  return isRestaurantDate(label)||"Списано (если всё продано, внеси 0)".equals(label);
 }
 static boolean allowed(String product,boolean hasMaker,String label,boolean required){
  return !required&&(hasMaker||isMilk(product))&&known(label);
 }
 static boolean blank(String label,String value){
  if(!known(label)||value==null)return false;
  String v=value.trim();
  return v.isEmpty()||isRestaurantDate(label)&&("Не выбрано".equals(v)||"Не выбрано Не выбрано".equals(v));
 }
}
