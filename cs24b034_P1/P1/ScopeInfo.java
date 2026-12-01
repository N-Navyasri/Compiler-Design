import java.util.HashMap;

public class ScopeInfo {
    String currentClass;            
    HashMap<String,String> env; 

    ScopeInfo(String currentClass, HashMap<String,String> env) {
        this.currentClass = currentClass;
        this.env = env;
    }

    String lookupType(String name) {
        return env.get(name);
    }
}