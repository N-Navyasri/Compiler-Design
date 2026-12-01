package visitor;
import java.util.*;


public class ClassInfo {
   String name;
   String parent;
   Map<String,Integer> field_off;
   Map<String,Integer> method_num;
   Map<String,String>  method_own;
   int cnt_fields;
   int cnt_methods;
   Map<String,String> field_type;
    Map<String,String> method_ret;
    Map<String,String> label_map;
   ClassInfo(String name,String p){
      this.name=name;
      this.parent=p;
      this.cnt_fields=0;
      this.cnt_methods=0;
      this.field_off=new HashMap<>();
      this.method_num=new HashMap<>();
      this.method_own=new HashMap<>();
      this.field_type=new HashMap<>();
      this.method_ret=new HashMap<>();
   }
    public int obj_sz(){
        return 4*(cnt_fields+1);
    }
    public int vtable_sz(){
        return 4*Math.max(1,cnt_methods);
    }
    public int get_f_off(String f){
        return 4*(field_off.get(f)+1);
    }
    public int get_m_off(String m){
        return 4*(method_num.get(m));
    }
    public String get_m_label(String m){
        return label_map.get(method_own.get(m)+"."+m);
    }
}