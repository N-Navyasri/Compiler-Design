import java.util.HashMap;
import java.util.ArrayList;

public class SymbolTable {
    HashMap<String,ClassInfo> all_classes = new HashMap<>();

    boolean exists_class(String name){
        return all_classes.containsKey(name);
    }
    
    boolean subtype(String t1,String t2){
        if ((t1 == null) || (t2 == null)) {
            return false;
        }
        if(t1.equals(t2)){
            return true;
        }
        while(t1 != null && exists_class(t1)){
            ClassInfo class_t1 = all_classes.get(t1);
            String parent = class_t1.parent_class;
            if(parent != null && parent.equals(t2)){
                return true;
            }
            t1=class_t1.parent_class;
        }
        return false;
    }

    HashMap<String,String> get_fields(String class_name){
        if(class_name == null || !exists_class(class_name)){
            return  new HashMap<>();
        }
        ClassInfo class_info = all_classes.get(class_name);
        HashMap<String,String> fields = get_fields(class_info.parent_class);
        (class_info.map_fields).forEach((key, value) -> {
            fields.put(key, value);
        });
        return fields;
    }
    
    MethodInfo get_info(String class_name,String method_name){
        if(class_name == null || !exists_class(class_name)){
            return  null;
        }
        ClassInfo class_info = all_classes.get(class_name);
        if(class_info.map_methods.containsKey(method_name)){
            return class_info.map_methods.get(method_name);
        }
        return get_info(class_info.parent_class,method_name);
    }
}

class MethodInfo {
    String return_type=null;
    ArrayList<String> params_types = new ArrayList<>();
    ArrayList<String> params_names = new ArrayList<>();
    HashMap<String,String> locals_types = new HashMap<>();
    MethodInfo(String return_type) {
        this.return_type = return_type;
    }
}

class ClassInfo {
    String name;
    String parent_class=null;
    HashMap<String,String> map_fields = new HashMap<>();
    HashMap<String,MethodInfo> map_methods = new HashMap<>();
    ClassInfo(String name, String parent_class) {
        this.name = name;
        this.parent_class = parent_class;
    }
}