import syntaxtree.*;
import visitor.*;

public class P3 {
   public static void main(String [] args) {
      try {
         Node root = new MiniIRParser(System.in).Goal();
         GJDepthFirst v = new GJDepthFirst();
         root.accept(v, null);
         v.firstpass = false;
         v.tempCount = v.maxTempCount + 1;
         root.accept(v,null);
      }
      catch (ParseException e) {
         System.out.println(e.toString());
      }
   }
} 



