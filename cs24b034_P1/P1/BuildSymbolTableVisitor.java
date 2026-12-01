import java.util.HashSet;
import syntaxtree.*;
import visitor.*;
import java.util.*;

public class BuildSymbolTableVisitor extends GJDepthFirst<String, String> {
    SymbolTable table = new SymbolTable();
    boolean symbolNotFound = false;
    boolean typeError = false;
    ClassInfo current_class = null;
    MethodInfo current_method = null;

    boolean isPrimitive(String t){
        return !(!t.equals("int") && !t.equals("boolean") && !t.equals("int[]"));
    }
    
    boolean sameSignature(MethodInfo a, MethodInfo b) {
        if (!table.subtype(a.return_type,b.return_type)){
            return false;
        }else{
            if (a.params_types.size() != b.params_types.size()){
                return false;
            }
            for (int i=0;i<a.params_types.size();i++) {
                if (!a.params_types.get(i).equals(b.params_types.get(i))) return false;
            }
         }
        return true;
    }

    public String visit(Goal n, String argu) {
        n.f0.accept(this, argu);
        n.f1.accept(this, argu);
        n.f2.accept(this, argu);
        for (ClassInfo info : table.all_classes.values()) {
            if((info.parent_class != null && !table.exists_class(info.parent_class))){
                symbolNotFound = true;
            }
            boolean cycle = false;
            HashSet<String> seen = new HashSet<>();
            String current = info.name;
            while (current != null && table.exists_class(current)) {
                if (seen.contains(current)) {
                    cycle=true;
                }
                seen.add(current);
                current = table.all_classes.get(current).parent_class;
            }
            if(cycle){
                typeError=true;
            }
        }
        for(ClassInfo info : table.all_classes.values()){
            for(String field_type:info.map_fields.values()){
                if(!isPrimitive(field_type) && !table.exists_class(field_type)){
                    symbolNotFound=true;
                }
            }
            for(MethodInfo m : info.map_methods.values()){
                if(!isPrimitive(m.return_type) && !table.exists_class(m.return_type)){
                    symbolNotFound=true;
                }
                for(String paramType : m.params_types) {
                    if(!isPrimitive(paramType) && !table.exists_class(paramType)){
                        symbolNotFound=true;
                    }
                }
                for(String localType : m.locals_types.values()) {
                    if(!isPrimitive(localType) && !table.exists_class(localType)){
                        symbolNotFound=true;
                    }
                }
            }
        }
        for (ClassInfo info : table.all_classes.values()) {
            if (info.parent_class != null) {
                for (Map.Entry<String, MethodInfo> entry : info.map_methods.entrySet()) {
                    String methodName = entry.getKey();
                    MethodInfo myMethod = entry.getValue();
                    MethodInfo parentMethod = table.get_info(info.parent_class, methodName);
                    if (parentMethod != null && !sameSignature(myMethod, parentMethod)) {
                        typeError = true;
                    }
                }
            }
        }
        return null;
    }

    // Types

    public String visit(IntegerType n, String argu) {
        return "int";
    }

    public String visit(BooleanType n, String argu) {
        return "boolean";
    }

    public String visit(ArrayType n, String argu) {
        return "int[]";
    }

    public String visit(Identifier n, String argu) {
        return n.f0.accept(this, argu);
    }

    public String visit(Type n, String argu) {
        return n.f0.accept(this, argu);
    }

    //Class declarations

    public String visit(MainClass n, String argu) {
        String name = n.f1.accept(this, argu);
        if(table.exists_class(name)){
            typeError=true;
        }
        current_class = new ClassInfo(name,null);
        table.all_classes.put(name,current_class);
        current_class = null;
        return null;
    }


    public String visit(ClassDeclaration n, String argu) {
        String name = n.f1.accept(this, argu);
        if(table.exists_class(name)){
            typeError=true;
        }
        current_class = new ClassInfo(name,null);
        table.all_classes.put(name,current_class);
        n.f3.accept(this,argu);
        n.f4.accept(this,argu);
        current_class = null;
        return null;
    }

    public String visit(ClassExtendsDeclaration n, String argu) {
        String superclass = n.f3.accept(this, argu);
        String name= n.f1.accept(this, argu);
        if(table.exists_class(name)){
            typeError=true;
        }
        current_class = new ClassInfo(name, superclass);
        n.f5.accept(this, argu);
        n.f6.accept(this, argu);
        table.all_classes.put(name, current_class);
        current_class = null;
        return null;
    }

    //Field / local declarations

    public String visit(VarDeclaration n, String argu) {
        String type = n.f0.accept(this, argu);
        String name = n.f1.accept(this, argu);
        if (current_method == null){
            if(current_class.map_fields.containsKey(name)){
                typeError=true;
            }else{
                current_class.map_fields.put(name, type);
            }
        }else{
            if(current_method.locals_types.containsKey(name) || current_method.params_names.contains(name)){
                typeError=true;
            }else{
                current_method.locals_types.put(name, type);
            }
            
        }
        return null;
    }

    //Method declarations

    public String visit(MethodDeclaration n, String argu) {
        String returnType = n.f1.accept(this, argu);
        String name = n.f2.accept(this, argu);
        if(current_class.map_methods.containsKey(name)){
            typeError=true;
        }else{
            current_method = new MethodInfo(returnType);
            n.f4.accept(this, argu);
            n.f7.accept(this, argu);
            current_class.map_methods.put(name, current_method);
            current_method = null;
        }
        return null;
    }

    public String visit(FormalParameter n, String argu) {
        String type = n.f0.accept(this, argu);
        String name = n.f1.accept(this, argu);
        if (current_method.params_names.contains(name)) {
            typeError = true;
        } else {
            current_method.params_types.add(type);
            current_method.params_names.add(name);
        }
        return null;
    }
}