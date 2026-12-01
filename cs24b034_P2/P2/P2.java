import syntaxtree.*;
import visitor.*;

public class P2 {
   public static void main(String [] args) {
      try{
         Node root = new MiniJavaParser(System.in).Goal();
         translator_IR_rep t = new translator_IR_rep();
         String out = root.accept(t, null);
         if(out!=null){
            System.out.print(out);
         }
      }catch(ParseException | TokenMgrError e){
         System.out.println(e.toString());
      }
   }
}