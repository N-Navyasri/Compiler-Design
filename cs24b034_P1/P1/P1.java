import syntaxtree.*;
import visitor.*;
import java.util.*;

public class P1 {
   public static void main(String [] args) {
      try {
         Node root = new MiniJavaParser(System.in).Goal();
         BuildSymbolTableVisitor pass1 = new BuildSymbolTableVisitor();
         root.accept(pass1, null);
         if(pass1.symbolNotFound){
            System.out.println("Symbol not found");
         }else if(pass1.typeError) {
            System.out.println("Type error");
         }else{
            TypeCheckVisitor pass2 = new TypeCheckVisitor(pass1.table);
            root.accept(pass2,null);
            if (pass2.symbolNotFound) {
               System.out.println("Symbol not found");
            } else if (pass2.typeError) {
               System.out.println("Type error");
            } else {
               System.out.println("Program type checked successfully");
            }
         }
      }
      catch (ParseException e) {
         System.out.println(e.toString());
      }
   }
}
