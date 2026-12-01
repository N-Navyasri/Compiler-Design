import syntaxtree.*;
import visitor.*;
import java.util.*;

public class TypeCheckVisitor extends GJDepthFirst<String, ScopeInfo> {
    SymbolTable table;
    boolean symbolNotFound = false;
    boolean typeError = false;
    static final String ERROR_TYPE = "$ERROR$";

    TypeCheckVisitor(SymbolTable table) {
        this.table = table;
    }
    boolean isPrimitive(String t) {
        return !(!t.equals("int") && !t.equals("boolean") && !t.equals("int[]"));
    }

    public String visit(MainClass n, ScopeInfo argu) {
        ScopeInfo scope = new ScopeInfo(null, new HashMap<>());
        n.f14.accept(this, scope);
        return null;
    }

    public String visit(ClassDeclaration n, ScopeInfo argu) {
        String className = n.f1.f0.accept(this, argu);
        ScopeInfo classScope = new ScopeInfo(className, new HashMap<>());
        n.f4.accept(this, classScope);
        return null;
    }

    public String visit(ClassExtendsDeclaration n, ScopeInfo argu) {
        String className = n.f1.f0.accept(this, argu);
        ScopeInfo classScope = new ScopeInfo(className, new HashMap<>());
        n.f6.accept(this, classScope);
        return null;
    }

    public String visit(MethodDeclaration n, ScopeInfo argu) {
        String className = argu.currentClass;
        String methodName = n.f2.f0.accept(this, argu);
        MethodInfo m = table.get_info(className, methodName);
        HashMap<String,String> env = new HashMap<>();
        HashMap<String, String> fields = table.get_fields(className);
        for(String key : fields.keySet()){
            env.put(key, fields.get(key));
        }   
        for(int i = 0; i < m.params_names.size(); i++) {
            env.put(m.params_names.get(i), m.params_types.get(i));
        }
        for (String localKey : m.locals_types.keySet()) {
            env.put(localKey, m.locals_types.get(localKey));
        }
        for(String localKey : m.locals_types.keySet()) {
            env.put(localKey, m.locals_types.get(localKey));
        }
        ScopeInfo scope = new ScopeInfo(className, env);
        n.f8.accept(this, scope);
        String returnType = n.f10.accept(this, scope);
        if (!returnType.equals(ERROR_TYPE) && !table.subtype(returnType,m.return_type)) {
            typeError = true;
        }
        return null;
    }


    public String visit(Block n, ScopeInfo argu) {
        n.f1.accept(this, argu);
        return null;
    }

    public String visit(AssignmentStatement n, ScopeInfo argu) {
        String name = n.f0.f0.accept(this, argu);
        String lhsType = argu.lookupType(name);
        if (lhsType == null) {
            symbolNotFound = true;
            return null;
        }
        String rhsType = n.f2.accept(this, argu);
        if (rhsType.equals(ERROR_TYPE)) {
            typeError = true;
        }
        if (!rhsType.equals(ERROR_TYPE) && !table.subtype(rhsType, lhsType)) {
            typeError = true;
        }
        return null;
    }

    public String visit(ArrayAssignmentStatement n, ScopeInfo argu) {
        String t1=n.f0.accept(this, argu);
        String t2=n.f2.accept(this, argu);
        String t3=n.f5.accept(this, argu);
        if(!t1.equals("int[]") || !t2.equals("int") || !t3.equals("int")){
            typeError=true;
        }
        return null;
    }

    public String visit(IfthenStatement n, ScopeInfo argu) {
        String t2=n.f2.accept(this, argu);
        if(!t2.equals("boolean") ){
            typeError=true;
        }
        n.f4.accept(this, argu);
        return null;
    }

    public String visit(IfthenElseStatement n, ScopeInfo argu) {
        String t2=n.f2.accept(this, argu);
        if(!t2.equals("boolean") ){
            typeError=true;
        }
        n.f4.accept(this, argu);
        n.f6.accept(this, argu);
        return null;
    }

    public String visit(WhileStatement n, ScopeInfo argu) {
        String t2=n.f2.accept(this, argu);
        if(!t2.equals("boolean") ){
            typeError=true;
        }
        n.f4.accept(this, argu);
        return null;
    }

    public String visit(PrintStatement n, ScopeInfo argu) {
        String t2=n.f2.accept(this, argu);
        if(!t2.equals("int") ){
            typeError=true;
        }
        return null;
    }


    public String visit(PlusExpression n, ScopeInfo argu) {
        String t1 = n.f0.accept(this, argu);
        String t2 = n.f2.accept(this, argu);
        if(t1.equals("int")){
            if(t2.equals("int")){ 
                return "int"; 
            }
        }
        typeError = true;
        return ERROR_TYPE;
    }

    public String visit(MinusExpression n, ScopeInfo argu) {
        String t1 = n.f0.accept(this, argu);
        String t2 = n.f2.accept(this, argu);
        if(t1.equals("int")){
            if(t2.equals("int")){ 
                return "int"; 
            }
        }
        typeError = true;
        return ERROR_TYPE;
    }

    public String visit(TimesExpression n, ScopeInfo argu) {
        String t1 = n.f0.accept(this, argu);
        String t2 = n.f2.accept(this, argu);
        if(t1.equals("int")){
            if(t2.equals("int")){ 
                return "int"; 
            }
        }
        typeError = true;
        return ERROR_TYPE;
    }

    public String visit(DivExpression n, ScopeInfo argu) {
        String t1 = n.f0.accept(this, argu);
        String t2 = n.f2.accept(this, argu);
        if(t1.equals("int")){
            if(t2.equals("int")){ 
                return "int"; 
            }
        }
        typeError = true;
        return ERROR_TYPE;
    }

    public String visit(AndExpression n, ScopeInfo argu) {
        String t1 = n.f0.accept(this, argu);
        String t2 = n.f2.accept(this, argu);
        if(t1.equals("boolean")){
            if(t2.equals("boolean")){ 
                return "boolean"; 
            }
        }
        typeError = true;
        return ERROR_TYPE;
    }

    public String visit(OrExpression n, ScopeInfo argu) {
        String t1 = n.f0.accept(this, argu);
        String t2 = n.f2.accept(this, argu);
        if(t1.equals("boolean")){
            if(t2.equals("boolean")){ 
                return "boolean"; 
            }
        }
        typeError = true;
        return ERROR_TYPE;
    }

    public String visit(CompareExpression n, ScopeInfo argu) {
        String t1 = n.f0.accept(this, argu);
        String t2 = n.f2.accept(this, argu);
        if(t1.equals("int")){
            if(t2.equals("int")){ 
                return "boolean"; 
            }
        }
        typeError = true;
        return ERROR_TYPE;
    }

    public String visit(neqExpression n, ScopeInfo argu) {
        String t1 = n.f0.accept(this, argu);
        String t2 = n.f2.accept(this, argu);
        if(t1.equals(ERROR_TYPE) || t2.equals(ERROR_TYPE)){
            return ERROR_TYPE;
        }
        if(t1.equals(ERROR_TYPE) || t2.equals(ERROR_TYPE)){
            return ERROR_TYPE;
        }
        if(!table.subtype(t1,t2) && !table.subtype(t2,t1)){
            typeError = true;
            return ERROR_TYPE;
        }
        return "boolean";
    }


    public String visit(Identifier n, ScopeInfo argu) {
        String name = n.f0.accept(this, argu);
        String type = argu.lookupType(name);
        if (type == null) {
            symbolNotFound = true;
            return ERROR_TYPE;
        }
        return type;
    }

    public String visit(IntegerLiteral n, ScopeInfo argu) { return "int"; }
    public String visit(TrueLiteral n, ScopeInfo argu) { return "boolean"; }
    public String visit(FalseLiteral n, ScopeInfo argu) { return "boolean"; }

    public String visit(ThisExpression n, ScopeInfo argu) {
        if(argu.currentClass == null){
            typeError=true;
            return ERROR_TYPE;
        }
        return argu.currentClass;
    }

    public String visit(ArrayLookup n, ScopeInfo argu) { 
        String t1 = n.f0.accept(this, argu);
        String t2 = n.f2.accept(this, argu);
        if(t1.equals("int[]")){
            if(t2.equals("int")){ 
                return "int"; 
            }
        }
        typeError = true;
        return ERROR_TYPE;
    }

    public String visit(ArrayLength n, ScopeInfo argu) { 
        String t1 = n.f0.accept(this, argu);
        if (!t1.equals("int[]")) {
            typeError = true;
            return ERROR_TYPE;
        }
        return "int"; 
    }

    public String visit( ArrayAllocationExpression n, ScopeInfo argu) { 
        String t1 = n.f3.accept(this, argu);
        if (!t1.equals("int")) {
            typeError = true;
            return ERROR_TYPE;
        }
        return "int[]"; 
    }


    public String visit(AllocationExpression n, ScopeInfo argu) {
        String className = n.f1.f0.accept(this, argu);
        if (!table.exists_class(className)) {
            symbolNotFound = true;
            return ERROR_TYPE;
        }
        return className;
    }

    public String visit(NotExpression n, ScopeInfo argu) {
        String t1 = n.f1.accept(this, argu);
        if (!t1.equals("boolean")) {
            typeError = true;
            return ERROR_TYPE;
        }
        return "boolean"; 
    }

    public String visit(BracketExpression n, ScopeInfo argu) {
        return n.f1.accept(this, argu);
    }

    public String visit(MessageSend n, ScopeInfo argu) {
        String receiverType = n.f0.accept(this, argu);
        if (receiverType.equals(ERROR_TYPE)) return ERROR_TYPE;
        String methodName = n.f2.f0.accept(this, argu);
        MethodInfo m = table.get_info(receiverType, methodName);
        if (m == null) {
            symbolNotFound = true;
            return ERROR_TYPE;
        }
        // System.out.println(methodName);
        ArrayList<String> argTypes = new ArrayList<>();
        NodeOptional exprListOpt=n.f4;
        if (exprListOpt.present()) {
            ExpressionList list = (ExpressionList) exprListOpt.node;
            argTypes.add(list.f0.accept(this, argu));
            if (list.f1.present()) {
                for(Enumeration<Node> e = list.f1.elements(); e.hasMoreElements();){
                    ExpressionRest er = (ExpressionRest) e.nextElement();
                    argTypes.add(er.f1.accept(this, argu));
                }
            }
        }
        if (argTypes.size() != m.params_types.size()) {
            typeError = true;
        } else {
            for (int i = 0; i < argTypes.size(); i++) {
                if (!argTypes.get(i).equals(ERROR_TYPE)
                        && !table.subtype(argTypes.get(i), m.params_types.get(i))) {
                    typeError = true;
                }
            }
        }
        return m.return_type;
    }
    public String visit(Expression n, ScopeInfo argu) {
        return n.f0.accept(this, argu);
    }

    public String visit(PrimaryExpression n, ScopeInfo argu) {
        return n.f0.accept(this, argu);
    }
}