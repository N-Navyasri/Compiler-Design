import syntaxtree.*;
import visitor.*;

public class P5 {
   public static void main(String [] args) {
      try {
         Node root = new MiniRAParser(System.in).Goal();
         Object value = root.accept(new GJDepthFirst(), null);
      }
      catch (ParseException e) {
         System.out.println(e.toString());
      }
   }
} 



