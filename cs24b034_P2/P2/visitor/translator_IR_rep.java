package visitor;
import syntaxtree.*;
import java.util.*;

public class translator_IR_rep extends GJDepthFirst<String,Env> {
   private Map<String,String> parent_info=new HashMap<>();
   private Map<String,String> label_map=new HashMap<>();
   private Set<String> used_labels=new HashSet<>();
   private Map<String,List<String>> field_info=new HashMap<>();
   private Map<String,List<String>> methods_info=new HashMap<>();
   private Map<String,Map<String,String>> field_type_info=new HashMap<>();
   private Map<String,Map<String,String>> method_ret_info=new HashMap<>();

   static String type_name(Type t){
      Node c = t.f0.choice;
      if(c instanceof ArrayType){
         return "int[]";
      }
      if(c instanceof BooleanType){
         return "boolean";
      }
      if(c instanceof IntegerType){
         return "int";
      }
      return ((Identifier)c).f0.tokenImage;
   }


   private String pack_args(List<String> argv, Env env){
      StringBuilder sb = new StringBuilder();
      if(argv.size() <= 19){
         for (String a : argv){
            sb.append(" ").append(a);
         }
         return sb.toString();
      }
      int direct_args = 18;
      for (int i=0;i<direct_args;i++){
         sb.append(" ").append(argv.get(i));
      }
      String blk = env.new_temp();
      int rest = argv.size() - direct_args;
      sb.append(" BEGIN\nMOVE ").append(blk).append(" HALLOCATE ").append(4*rest).append("\n");
      for (int j=0;j<rest;j++){
         sb.append("HSTORE ").append(blk).append(" ").append(4*j).append(" ").append(argv.get(direct_args+j)).append("\n");
      }
      sb.append("RETURN ").append(blk).append("\nEND");
      direct_args += 24;
      return sb.toString();
   }

   private void reserve_label(String class_name, String m){
      String base = class_name+"_"+m;
      String lbl = base;
      for(int i=1;used_labels.contains(lbl);i++){
         lbl = base+"_"+i;
      }
      used_labels.add(lbl);
      label_map.put(class_name+"."+m,lbl);
   }

   private void build_class_table(Goal n, Map<String,ClassInfo> table){
      for(Enumeration<Node> e=n.f1.elements();e.hasMoreElements();){
         Node choice = ((TypeDeclaration)e.nextElement()).f0.choice;
         String class_name;
         String parent_name=null;
         List<String> fields=new ArrayList<>();
         List<String> methods=new ArrayList<>();
         Map<String,String> f_types=new HashMap<>();
         Map<String,String> m_ret_tps=new HashMap<>();
         if(choice instanceof ClassDeclaration){
            ClassDeclaration cd=(ClassDeclaration)choice;
            class_name=cd.f1.f0.tokenImage;
            for(Enumeration<Node> vare=cd.f3.elements();vare.hasMoreElements();){
               VarDeclaration vd=(VarDeclaration)vare.nextElement();
               fields.add(vd.f1.f0.tokenImage);
               f_types.put(vd.f1.f0.tokenImage,type_name(vd.f0));
            }
            for(Enumeration<Node> methode=cd.f4.elements();methode.hasMoreElements();){
               MethodDeclaration md=(MethodDeclaration)methode.nextElement();
               methods.add(md.f2.f0.tokenImage);
               m_ret_tps.put(md.f2.f0.tokenImage, type_name(md.f1));
               reserve_label(class_name, md.f2.f0.tokenImage);
            }
         }else{
            ClassExtendsDeclaration ced = (ClassExtendsDeclaration) choice;
            class_name = ced.f1.f0.tokenImage;
            parent_name = ced.f3.f0.tokenImage;
            for(Enumeration<Node> vare=ced.f5.elements();vare.hasMoreElements();){
               VarDeclaration vd=(VarDeclaration)vare.nextElement();
               fields.add(vd.f1.f0.tokenImage);
               f_types.put(vd.f1.f0.tokenImage,type_name(vd.f0));
            }
            for(Enumeration<Node> methode=ced.f6.elements();methode.hasMoreElements();){
               MethodDeclaration md=(MethodDeclaration)methode.nextElement();
               methods.add(md.f2.f0.tokenImage);
               m_ret_tps.put(md.f2.f0.tokenImage,type_name(md.f1));
               reserve_label(class_name, md.f2.f0.tokenImage);
            }
         }
         parent_info.put(class_name,parent_name);
         field_type_info.put(class_name,f_types);
         method_ret_info.put(class_name,m_ret_tps);
         field_info.put(class_name,fields);
         methods_info.put(class_name,methods);
      }
      for(String class_name:parent_info.keySet()){
         compute_full_table(class_name,table);
      }
   }

   private ClassInfo compute_full_table(String class_name,Map<String,ClassInfo> table){
      if(table.containsKey(class_name)){
         return table.get(class_name);
      }
      String parent = parent_info.get(class_name);
      ClassInfo info = new ClassInfo(class_name,parent);
      info.label_map = label_map;
      if(parent != null){
         ClassInfo p = compute_full_table(parent,table);
         for(Map.Entry<String, Integer> entry : p.field_off.entrySet()){
            info.field_off.put(entry.getKey(), entry.getValue());
         }
         for(Map.Entry<String, Integer> entry : p.method_num.entrySet()){
            info.method_num.put(entry.getKey(), entry.getValue());
         }
         for(Map.Entry<String, String> entry : p.method_own.entrySet()){
            info.method_own.put(entry.getKey(), entry.getValue());
         }
         for(Map.Entry<String, String> entry : p.field_type.entrySet()){
            info.field_type.put(entry.getKey(), entry.getValue());
         }
         for(Map.Entry<String, String> entry : p.method_ret.entrySet()){
            info.method_ret.put(entry.getKey(), entry.getValue());
         }
         info.cnt_fields  = p.cnt_fields;
         info.cnt_methods = p.cnt_methods;
      }
      for(String f : field_info.get(class_name)){
         info.field_off.put(f,info.cnt_fields++);
      }
      for(String m : methods_info.get(class_name)){
         if(!info.method_num.containsKey(m)){
            info.method_num.put(m,info.cnt_methods++);
         }
         info.method_own.put(m,class_name);
      }
      for(Map.Entry<String, String> entry : field_type_info.get(class_name).entrySet()){
         info.field_type.put(entry.getKey(),entry.getValue());
      }
      for(Map.Entry<String, String> entry : method_ret_info.get(class_name).entrySet()){
         info.method_ret.put(entry.getKey(),entry.getValue());
      }
      table.put(class_name,info);
      parent=null;
      //parent=null;
      return info;
   }
   private String helper_concat_func(NodeListOptional l, Env e){
      String out = "";
      for(Enumeration<Node> x=l.elements();x.hasMoreElements();){
         String s = x.nextElement().accept(this,e);
         if(s!=null){
            out += s;
         }
      }
      return out;
   }
   /**
    * f0 -> MainClass()
    * f1 -> ( TypeDeclaration() )*
    * f2 -> <EOF>
    */
   public String visit(Goal n, Env argu) {
		Map<String,ClassInfo> table = new HashMap<>();
      build_class_table(n,table);
      Env root_env = new Env(table,new int[]{0},new int[]{0});
      String res = "";
      res += n.f0.accept(this,root_env);      
      res += helper_concat_func(n.f1,root_env);
      //res += array_allocation_helper;    
      return res;
   }

   /**
    * f0 -> "class"
    * f1 -> Identifier()
    * f2 -> "{"
    * f3 -> "public"
    * f4 -> "static"
    * f5 -> "void"
    * f6 -> "main"
    * f7 -> "("
    * f8 -> "String"
    * f9 -> "["
    * f10 -> "]"
    * f11 -> Identifier()
    * f12 -> ")"
    * f13 -> "{"
    * f14 -> PrintStatement()
    * f15 -> "}"
    * f16 -> "}"
    */
   public String visit(MainClass n, Env argu){
	   return "MAIN\n"+n.f14.accept(this,argu)+"END\n";
   }

   /**
    * f0 -> ClassDeclaration()
    *       | ClassExtendsDeclaration()
    */
   public String visit(TypeDeclaration n, Env argu){
      return n.f0.accept(this,argu);
   }

   /**
    * f0 -> "class"
    * f1 -> Identifier()
    * f2 -> "{"
    * f3 -> ( VarDeclaration() )*
    * f4 -> ( MethodDeclaration() )*
    * f5 -> "}"
    */
   public String visit(ClassDeclaration n, Env argu) {
      Env class_info_env = new Env(argu,n.f1.f0.tokenImage,null,1);
      return helper_concat_func(n.f4,class_info_env);
   }

   /**
    * f0 -> "class"
    * f1 -> Identifier()
    * f2 -> "extends"
    * f3 -> Identifier()
    * f4 -> "{"
    * f5 -> ( VarDeclaration() )*
    * f6 -> ( MethodDeclaration() )*
    * f7 -> "}"
    */
   public String visit(ClassExtendsDeclaration n, Env argu) {
		Env class_info_env = new Env(argu,n.f1.f0.tokenImage,null,1);
        return helper_concat_func(n.f6,class_info_env);
   }

   /**
    * f0 -> "public"
    * f1 -> Type()
    * f2 -> Identifier()
    * f3 -> "("
    * f4 -> ( FormalParameterList() )?
    * f5 -> ")"
    * f6 -> "{"
    * f7 -> ( VarDeclaration() )*
    * f8 -> ( Statement() )*
    * f9 -> "return"
    * f10 -> Expression()
    * f11 -> ";"
    * f12 -> "}"
    */
   public String visit(MethodDeclaration n, Env argu) {
      String class_name = argu.curr_class;
      String m_name = n.f2.f0.tokenImage;
      Env curr_env = new Env(argu,class_name,m_name,1);
      List<String[]> params = new ArrayList<>();
      if(n.f4.present()){
         FormalParameterList fpl = (FormalParameterList) n.f4.node;
         params.add(new String[]{fpl.f0.f1.f0.tokenImage, type_name(fpl.f0.f0)});
         for(Enumeration<Node> e=fpl.f1.elements();e.hasMoreElements();){
            FormalParameter fp = ((FormalParameterRest)e.nextElement()).f1;
            params.add(new String[]{fp.f1.f0.tokenImage, type_name(fp.f0)});
         }
      }
      int n_params = params.size();
      n_params=params.size();
      boolean overflow_f = (n_params>19);
      int direct_args = overflow_f ? 18 : n_params;
      String pre_code = "";
      for(int i=0;i<direct_args;i++){
         curr_env.declare(params.get(i)[0],params.get(i)[1]);
      }
      if(overflow_f){
         int blk = curr_env.temp_counter[0]++;
         for(int i=direct_args;i<n_params;i++){
               curr_env.declare(params.get(i)[0],params.get(i)[1]);
               pre_code += "HLOAD TEMP "+curr_env.locals_vars.get(params.get(i)[0])
                        + " TEMP "+blk+" "+(4*(i-direct_args))+"\n";
         }
      }
      int header = overflow_f ? 20 : n_params + 1;
      String res = argu.table.get(class_name).get_m_label(m_name)+" ["+header+"]\nBEGIN\n" + pre_code;
      for (Enumeration<Node> e=n.f7.elements(); e.hasMoreElements();) {
         VarDeclaration vd = (VarDeclaration)e.nextElement();
         String v = vd.f1.f0.tokenImage;
         curr_env.declare(v,type_name(vd.f0));
         res += "MOVE TEMP "+curr_env.locals_vars.get(v)+" 0\n";
      }
      res += helper_concat_func(n.f8,curr_env);
      res += "RETURN "+n.f10.accept(this,curr_env)+"\nEND\n";
      n_params=params.size();
      n_params=params.size();
      return res;
   }



   /**
    * f0 -> Block()
    *       | AssignmentStatement()
    *       | ArrayAssignmentStatement()
    *       | IfStatement()
    *       | WhileStatement()
    *       | PrintStatement()
    */
  public String visit(Statement n, Env argu){
      return n.f0.accept(this, argu);
   }

   /**
    * f0 -> "{"
    * f1 -> ( Statement() )*
    * f2 -> "}"
    */
   public String visit(Block n, Env argu) {
      return helper_concat_func(n.f1,argu);
   }

   /**
    * f0 -> Identifier()
    * f1 -> "="
    * f2 -> Expression()
    * f3 -> ";"
    */
   public String visit(AssignmentStatement n, Env argu) {
	   String name = n.f0.f0.tokenImage;
      String rhs  = n.f2.accept(this,argu);
      if (argu.is_local(name)){
         return "MOVE TEMP "+argu.locals_vars.get(name)+" "+rhs+"\n";
      }
      int off = argu.table.get(argu.curr_class).get_f_off(name);
      return ("HSTORE TEMP 0 "+off+" "+rhs+"\n");
   }

   /**
    * f0 -> Identifier()
    * f1 -> "["
    * f2 -> Expression()
    * f3 -> "]"
    * f4 -> "="
    * f5 -> Expression()
    * f6 -> ";"
    */
   public String visit(ArrayAssignmentStatement n, Env argu) {
      String arr = null;
      String name = n.f0.f0.tokenImage;
      argu.last_type = argu.type_of(name);
      if(argu.is_local(name)){
         arr = "TEMP " + argu.locals_vars.get(name);
      }
      if(arr == null){
         ClassInfo class_info = argu.table.get(argu.curr_class);
         String t = argu.new_temp();
         arr = ("BEGIN\n"
               + "HLOAD " + t + " TEMP 0 " + class_info.get_f_off(name) + "\n"
               + "RETURN " + t + "\n"
               + "END");
      }
      String index = n.f2.accept(this, argu);
      String val = n.f5.accept(this, argu);
      String a = argu.new_temp();
      String i = argu.new_temp();
      String v = argu.new_temp();
      String off = argu.new_temp();
      String ptr_element = argu.new_temp();
      return ("MOVE " + a + " " + arr + "\n"
            + "MOVE " + i + " " + index + "\n"
            + "MOVE " + v + " " + val + "\n"
            + "MOVE " + off + " TIMES " + i + " 4\n"
            + "MOVE " + ptr_element + " PLUS " + a + " " + off + "\n"
            + "HSTORE " + ptr_element + " 4 " + v + "\n");
}

   /**
    * f0 -> IfthenElseStatement()
    *       | IfthenStatement()
    */
   public String visit(IfStatement n, Env argu) {
      return n.f0.accept(this,argu);
   }

   /**
    * f0 -> "if"
    * f1 -> "("
    * f2 -> Expression()
    * f3 -> ")"
    * f4 -> Statement()
    */
   public String visit(IfthenStatement n, Env argu) {
		String c = n.f2.accept(this,argu);
      String lbl = argu.new_label();
      return ("CJUMP "+c+" "+lbl+"\n"
         + n.f4.accept(this,argu)
         + lbl+" NOOP\n");
   }

   /**
    * f0 -> "if"
    * f1 -> "("
    * f2 -> Expression()
    * f3 -> ")"
    * f4 -> Statement()
    * f5 -> "else"
    * f6 -> Statement()
    */
   public String visit(IfthenElseStatement n, Env argu) {
		String c = n.f2.accept(this,argu);
      String l_else = argu.new_label();
      String lbl  = argu.new_label();
      return ("CJUMP "+c+" "+l_else+"\n"
         + n.f4.accept(this,argu)
         + "JUMP "+lbl+"\n"
         + l_else+" NOOP\n"
         + n.f6.accept(this,argu)
         + lbl+" NOOP\n");
   }

   /**
    * f0 -> "while"
    * f1 -> "("
    * f2 -> Expression()
    * f3 -> ")"
    * f4 -> Statement()
    */
   public String visit(WhileStatement n, Env argu) {
		String l_start = argu.new_label();
      String lbl = argu.new_label();
      String c = n.f2.accept(this,argu);
      return (l_start+" NOOP\n"
         + "CJUMP "+c+" "+lbl+"\n"
         + n.f4.accept(this,argu)
         + "JUMP "+l_start+"\n"
         + lbl+" NOOP\n");
   }

   /**
    * f0 -> "System.out.println"
    * f1 -> "("
    * f2 -> Expression()
    * f3 -> ")"
    * f4 -> ";"
    */
   public String visit(PrintStatement n, Env argu) {
        return "PRINT " + n.f2.accept(this,argu) + "\n";
   }

   /**
    * f0 -> OrExpression()
    *       | AndExpression()
    *       | CompareExpression()
    *       | neqExpression()
    *       | PlusExpression()
    *       | MinusExpression()
    *       | TimesExpression()
    *       | DivExpression()
    *       | NotExpression()
    *       | PostfixExpression()
    */
   public String visit(Expression n, Env argu) {
        return n.f0.accept(this,argu);
   }

   /**
    * f0 -> UnaryExpression()
    * f1 -> "&&"
    * f2 -> UnaryExpression()
    */
   public String visit(AndExpression n, Env argu) {
      String a = n.f0.accept(this,argu);
      String t = argu.new_temp();
      String lbl = argu.new_label();
      String b = n.f2.accept(this,argu);
      argu.last_type = "boolean";
      return ("BEGIN\n"
         + "MOVE "+t+" 0\n"
         + "CJUMP "+a+" "+lbl+"\n"
         + "MOVE "+t+" "+b+"\n"
         + lbl+" NOOP\n"
         + "RETURN "+t+"\nEND");
   }

   /**
    * f0 -> UnaryExpression()
    * f1 -> "||"
    * f2 -> UnaryExpression()
    */
   public String visit(OrExpression n, Env argu) {
      String a = n.f0.accept(this,argu);
      String t = argu.new_temp();
      String lbl = argu.new_label();
      String b = n.f2.accept(this,argu);
      argu.last_type = "boolean";
      return ("BEGIN\n"
         + "MOVE "+t+" MINUS 1 "+a+"\n"
         + "CJUMP "+t+" "+lbl+"\n"
         + "MOVE "+t+" MINUS 1 "+b+"\n"
         + lbl+" NOOP\n"
         + "RETURN MINUS 1 "+t+"\nEND");
   }

   /**
    * f0 -> UnaryExpression()
    * f1 -> "<="
    * f2 -> UnaryExpression()
    */
   public String visit(CompareExpression n, Env argu) {
		String l = n.f0.accept(this,argu);
      String r = n.f2.accept(this,argu);
      argu.last_type="boolean";
      return ("LE "+l+" "+r);
   }

   /**
    * f0 -> UnaryExpression()
    * f1 -> "!="
    * f2 -> UnaryExpression()
    */
   public String visit(neqExpression n, Env argu) {
		String l = n.f0.accept(this,argu);
      String r = n.f2.accept(this,argu);
      argu.last_type="int";
      argu.last_type="boolean";
      return ("NE "+l+" "+r);
   }

   /**
    * f0 -> UnaryExpression()
    * f1 -> "+"
    * f2 -> UnaryExpression()
    */
   public String visit(PlusExpression n, Env argu) {
		String l = n.f0.accept(this,argu);
      String r = n.f2.accept(this,argu);
      argu.last_type="boolean";
      argu.last_type="int";
      return ("PLUS "+l+" "+r);
   }

   /**
    * f0 -> UnaryExpression()
    * f1 -> "-"
    * f2 -> UnaryExpression()
    */
   public String visit(MinusExpression n, Env argu) {
		String l = n.f0.accept(this,argu);
      String r = n.f2.accept(this,argu);
      argu.last_type="int";
      return ("MINUS "+l+" "+r);
   }

   /**
    * f0 -> UnaryExpression()
    * f1 -> "*"
    * f2 -> UnaryExpression()
    */
   public String visit(TimesExpression n, Env argu) {
		String l = n.f0.accept(this,argu);
      String r = n.f2.accept(this,argu);
      argu.last_type="boolean";
      argu.last_type="int";
      return ("TIMES "+l+" "+r);
   }

   /**
    * f0 -> UnaryExpression()
    * f1 -> "/"
    * f2 -> UnaryExpression()
    */
   public String visit(DivExpression n, Env argu) {
		String l = n.f0.accept(this,argu);
      String r = n.f2.accept(this,argu);
      argu.last_type="int";
      return ("DIV "+l+" "+r);
   }

   /**
    * f0 -> PrimaryExpression()
    * f1 -> "["
    * f2 -> UnaryExpression()
    * f3 -> "]"
    */
   public String visit(ArrayLookup n, Env argu) {
    String a = n.f0.accept(this, argu);
    String index = n.f2.accept(this, argu);
    String off = argu.new_temp();
    String ptr_element = argu.new_temp();
    String res = argu.new_temp();
    //System.out.println(index);
    //System.out.println(off);
    argu.last_type = "int";
    return ("BEGIN\n"
         +"MOVE "+off +" TIMES "+index+ " 4\n"
         +"MOVE "+ptr_element+ " PLUS "+a + " " + off + "\n"
         +"HLOAD "+res +" " + ptr_element + " 4\n"
         +"RETURN "+res + "\n"
         +"END");
}

   /**
    * f0 -> PrimaryExpression()
    * f1 -> "."
    * f2 -> "length"
    */
   public String visit(ArrayLength n, Env argu) {
		String arr = n.f0.accept(this,argu);
      String v = argu.new_temp();
      argu.last_type = "int";
      return ("BEGIN\nHLOAD "+v+" "+arr+" 0\nRETURN "+v+"\nEND");
   }

   /**
    * f0 -> PrimaryExpression()
    * f1 -> "."
    * f2 -> Identifier()
    * f3 -> "("
    * f4 -> ( ExpressionList() )?
    * f5 -> ")"
    */
   public String visit(MessageSend n, Env argu) {
      String reciever_expr = n.f0.accept(this,argu);
      String class_name  = argu.last_type;
      ClassInfo class_info = argu.table.get(class_name);
      String m_name = n.f2.f0.tokenImage;
      String r  = argu.new_temp();
      String vt = argu.new_temp();
      String fn = argu.new_temp();
      List<String> argv = new ArrayList<>();
      if(n.f4.present()){
         ExpressionList el = (ExpressionList) n.f4.node;
         argv.add(el.f0.accept(this,argu));
         for (Enumeration<Node> e=el.f1.elements(); e.hasMoreElements();){
            argv.add(((ExpressionRest)e.nextElement()).f1.accept(this,argu));
         }
      }
      String args = pack_args(argv, argu);
      argu.last_type = class_info.method_ret.get(m_name);
      return ("CALL BEGIN\n"
         + "MOVE "+r+" "+reciever_expr+"\n"
         + "HLOAD "+vt+" "+r+" 0\n"
         + "HLOAD "+fn+" "+vt+" "+class_info.get_m_off(m_name)+"\n"
         + "RETURN "+fn+"\nEND ( "+r+args+" )");
   }


   /**
    * f0 -> PrimaryExpression()
    *       | NotExpression()
    */
   public String visit(UnaryExpression n, Env argu) {
		return n.f0.accept(this,argu);
   }

   /**
    * f0 -> ArrayLookup()
    *       | ArrayLength()
    *       | MessageSend()
    *       | PrimaryExpression()
    */
   public String visit(PostfixExpression n, Env argu) {
		return n.f0.accept(this,argu);
   }

   /**
    * f0 -> IntegerLiteral()
    *       | TrueLiteral()
    *       | FalseLiteral()
    *       | Identifier()
    *       | ThisExpression()
    *       | ArrayAllocationExpression()
    *       | AllocationExpression()
    *       | BracketExpression()
    */
   public String visit(PrimaryExpression n, Env env) {
		if(n.f0.choice instanceof Identifier){
         String name = ((Identifier)n.f0.choice).f0.tokenImage;
         env.last_type = env.type_of(name);
         if(env.is_local(name)){
            return "TEMP "+env.locals_vars.get(name);
         }
         ClassInfo class_info = env.table.get(env.curr_class);
         String t = env.new_temp();
         return "BEGIN\nHLOAD "+t+" TEMP 0 "+class_info.get_f_off(name)+"\nRETURN "+t+"\nEND";
      }
      return n.f0.accept(this,env);
   }

   /**
    * f0 -> <INTEGER_LITERAL>
    */
   public String visit(IntegerLiteral n, Env argu) {
		argu.last_type = "int";
        return n.f0.tokenImage;
   }

   /**
    * f0 -> "true"
    */
   public String visit(TrueLiteral n, Env argu) {
		argu.last_type="boolean"; 
      return "1";
   }

   /**
    * f0 -> "false"
    */
   public String visit(FalseLiteral n, Env argu) {
		argu.last_type="boolean"; 
      return "0";
   }

   /**
    * f0 -> <IDENTIFIER>
    */
   public String visit(Identifier n, Env argu) {
      return n.f0.accept(this,argu);
   }

   /**
    * f0 -> "this"
    */
   public String visit(ThisExpression n, Env argu) {
		argu.last_type=argu.curr_class;
      return "TEMP 0";
   }

   /**
    * f0 -> "new"
    * f1 -> "int"
    * f2 -> "["
    * f3 -> Expression()
    * f4 -> "]"
    */
   public String visit(ArrayAllocationExpression n, Env argu) {
      String size = n.f3.accept(this, argu);
      argu.last_type = "int[]";
      String t_size = argu.new_temp();
      String res = argu.new_temp();
      String bytesize = argu.new_temp();
      String total_words = argu.new_temp();
      //System.out.println("size");
      //System.out.println("res");
      //System.out.println("bytesize");
      String iter_temp = argu.new_temp();
      String cond = argu.new_temp();
      String off = argu.new_temp();
      argu.last_type = "int[]";
      String ptr = argu.new_temp();
      String start_label = argu.new_label();
      String end_label = argu.new_label();
      argu.last_type = "int[]";
      return ("BEGIN\n"
            + "MOVE " + t_size + " " + size + "\n"
            + "MOVE " + total_words + " PLUS " + t_size + " 1\n"
            + "MOVE " + bytesize + " TIMES " + total_words + " 4\n"
            + "MOVE " + res + " HALLOCATE " + bytesize + "\n"
            + "HSTORE " + res + " 0 " + t_size + "\n"
            + "MOVE " + iter_temp + " 1\n"
            + start_label + " NOOP\n"
            + "MOVE " + cond + " LE " + iter_temp + " " + t_size + "\n"
            + "CJUMP " + cond + " " + end_label + "\n"
            + "MOVE " + off + " TIMES " + iter_temp + " 4\n"
            + "MOVE " + ptr + " PLUS " + res + " " + off + "\n"
            + "HSTORE " + ptr + " 0 0\n"
            + "MOVE " + iter_temp + " PLUS " + iter_temp + " 1\n"
            + "JUMP " + start_label + "\n"
            + end_label + " NOOP\n"
            + "RETURN " + res + "\n"
            + "END");
   }

   /**
    * f0 -> "new"
    * f1 -> Identifier()
    * f2 -> "("
    * f3 -> ")"
    */
   public String visit(AllocationExpression n, Env argu) {
		String class_name = n.f1.f0.tokenImage;
      ClassInfo class_info = argu.table.get(class_name);
      String obj = argu.new_temp();
      String vt  = argu.new_temp();
      String[] slots = new String[class_info.cnt_methods];
      for (String m : class_info.method_num.keySet()){
         slots[class_info.method_num.get(m)] = class_info.get_m_label(m);
      }
      String out = "BEGIN\n";
      out += "MOVE "+obj+" HALLOCATE "+class_info.obj_sz()+"\n";
      out += "MOVE "+vt+" HALLOCATE "+class_info.vtable_sz()+"\n";
      for(int i=0;i<slots.length;i++){
         out += "HSTORE "+vt+" "+(4*i)+" "+slots[i]+"\n";
      }
      for(int i=1;i<=class_info.cnt_fields;i++){
         out += "HSTORE "+obj+" "+(4*i)+" 0\n";
      }
      out += "HSTORE "+obj+" 0 "+vt+"\n";
      out += "RETURN "+obj+"\nEND";
      argu.last_type = class_name;
      return out;
   }
   /**
    * f0 -> "!"
    * f1 -> ( PostfixExpression() | NotExpression() )
    */
   public String visit(NotExpression n, Env argu) {
		 String expr = n.f1.choice.accept(this,argu);
      argu.last_type = "boolean";
      return "MINUS 1 "+expr;
   }
   /**
    * f0 -> "("
    * f1 -> Expression()
    * f2 -> ")"
    */
   public String visit(BracketExpression n, Env argu) {
		return n.f1.accept(this,argu);
   }
}