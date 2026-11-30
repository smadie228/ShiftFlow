package local.shiftflow.demo;

import java.util.Arrays;
import java.util.Locale;

/** Identify one verified action container, never a generic text match or blind tap. */
final class WorkActionPolicy {
 static boolean label(String text) {
  return "В РАБОТУ".equals(RoutineSearchPolicy.normalized(text).toUpperCase(new Locale("ru","RU")));
 }
 static boolean contains(int[] outer,int[] inner) {
  return outer!=null&&inner!=null&&outer.length==4&&inner.length==4&&
   inner[0]>=outer[0]&&inner[1]>=outer[1]&&inner[2]<=outer[2]&&inner[3]<=outer[3]&&inner[2]>inner[0]&&inner[3]>inner[1];
 }
 static boolean eligible(String status,int markers,int labels,int scopedLabels,boolean live,boolean clickable,int[] screen,int[] marker,int[] parent,int[] label) {
  return "Новая".equals(RoutineSearchPolicy.normalized(status))&&markers==1&&labels==1&&scopedLabels==1&&live&&clickable&&
   Arrays.equals(marker,parent)&&contains(screen,parent)&&contains(parent,label)&&
   marker[2]-marker[0]>=30&&marker[3]-marker[1]>=20&&label[2]-label[0]>=10&&label[3]-label[1]>=10;
 }
}
