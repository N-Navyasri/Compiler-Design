package visitor;
import java.util.*;

class Env{
   String curr_class;
   String curr_method;
   Map<String,Integer> locals_vars; 
   Map<String,String>  local_type;   
   String last_type;                  
   int[] label_counter;
   int[] temp_counter;
   Map<String,ClassInfo> table;

   Env(Map<String,ClassInfo> table,int[] temp_counter,int[] label_counter){
      this.table=table;
      this.label_counter=label_counter;
      this.temp_counter=temp_counter;
      this.locals_vars=new HashMap<>();
      this.local_type=new HashMap<>();
   }
   Env(Env par,String cls,String method,int first_temp){
      this.curr_class=cls;
      this.curr_method=method;
      this.table=par.table;
      this.temp_counter=new int[]{first_temp};
      this.label_counter=par.label_counter;
      this.locals_vars=new HashMap<>();
      this.local_type=new HashMap<>();
   }
   String new_temp(){ 
      return "TEMP "+(temp_counter[0]++);
   }
   String new_label(){
      return "Label"+(label_counter[0]++);
   }

   void declare(String name,String type){
      locals_vars.put(name,temp_counter[0]++);
      local_type.put(name,type);
   }
   boolean is_local(String n){ 
    return locals_vars.containsKey(n); 
  }

   String type_of(String n){
      if(local_type.containsKey(n)){
         return local_type.get(n);
      }
      if(curr_class != null && table.containsKey(curr_class)) {
         return table.get(curr_class).field_type.get(n);
      }
      return null;
   }
}