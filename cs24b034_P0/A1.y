%{
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <ctype.h>
#define MAX 100000
int yylex(void);
void yyerror(const char *s);

typedef struct{
    char *data;
    size_t len;
    size_t cap;
}StrBuf;

StrBuf* sb_create(){
    StrBuf *sb = (StrBuf*)malloc(sizeof(StrBuf));
    sb->cap = 32;
    sb->len = 0;
    sb->data = (char*)malloc(sb->cap);
    sb->data[0] = '\0';
    return sb;
}
void sb_append_n(StrBuf *sb, const char *s, size_t n){
    if (sb->len + n + 1 > sb->cap) {
        while(sb->len + n + 1 > sb->cap){
            sb->cap *= 2;
        }
        sb->data = (char*)realloc(sb->data, sb->cap);
    }
    memcpy(sb->data + sb->len,s,n);
    sb->len += n;
    sb->data[sb->len] = '\0';
}

void sb_append(StrBuf *sb, const char *s) {
    if(s){
        sb_append_n(sb,s,strlen(s));
    }
}

void sb_append_char(StrBuf *sb, char c){
    sb_append_n(sb, &c, 1);
}

char* sb_detach(StrBuf *sb){
    char *res = sb->data;
    free(sb);
    return res;
}

char* concat2(const char *s1, const char *s2) {
    StrBuf *sb = sb_create();
    sb_append(sb, s1); 
    sb_append(sb, s2);
    return sb_detach(sb);
}

char* concat3(const char *s1, const char *s2, const char *s3) {
    StrBuf *sb = sb_create();
    sb_append(sb, s1); 
    sb_append(sb, s2); 
    sb_append(sb, s3);
    return sb_detach(sb);
}

char* concat4(const char *s1, const char *s2, const char *s3, const char *s4) {
    StrBuf *sb = sb_create();
    sb_append(sb, s1);
    sb_append(sb, s2); 
    sb_append(sb, s3); 
    sb_append(sb, s4);
    return sb_detach(sb);
}

typedef struct{
    char *identifier;
    int num_params;
    char **params;
    char *body_code;
    int is_expression;
}MacroEntry;

typedef struct{
    MacroEntry *entries;
    int count;
    int capacity;
}MacroTable;

static MacroTable g_macros = {NULL, 0,0 };

void register_macro(char *name, int num_params, char **params, char *body, int is_expr) {
    if (g_macros.count >= g_macros.capacity) {
        g_macros.capacity = (g_macros.capacity == 0) ? 16 : g_macros.capacity * 2;
        g_macros.entries = (MacroEntry*)realloc(g_macros.entries, sizeof(MacroEntry) * g_macros.capacity);
    }
    MacroEntry *m = &g_macros.entries[g_macros.count++];
    m->identifier = strdup(name);
    m->num_params = num_params;
    m->is_expression = is_expr;
    m->body_code = strdup(body);
    if(num_params > 0 && params != NULL){
        m->params = (char**)malloc(sizeof(char*) * num_params);
        for (int i = 0; i < num_params; i++) {
            m->params[i] = strdup(params[i]);
        }
    }else{
        m->params = NULL;
    }
}

int is_ident_char(char c){
    return isalnum((unsigned char)c) || c == '_';
}

char* substitute_parameters(const char *body, int param_cnt, char **formals, char **actuals) {
    StrBuf *sb = sb_create();
    int b_len = strlen(body);
    int i = 0;
    while(i < b_len){
        int matched = 0;
        int prev_ok = (i == 0) || !is_ident_char(body[i - 1]);
        if(prev_ok){
            for(int k = 0; k < param_cnt; k++){
                int f_len = strlen(formals[k]);
                if(i + f_len <= b_len && strncmp(&body[i],formals[k],f_len) == 0){
                    int next_ok = (i + f_len == b_len) || !is_ident_char(body[i + f_len]);
                    if(next_ok){
                        sb_append(sb, actuals[k]);
                        i += f_len;
                        matched = 1;
                        break;
                    }
                }
            }
        }
        if(!matched){
            sb_append_char(sb, body[i]);
            i++;
        }
    }
    return sb_detach(sb);
}
char* process_macro_expansions(char *input){
    char *curr = strdup(input);
    int modified = 1;
    int pass = 0;
    while(modified && pass < MAX){
        modified = 0;
        pass++;
        for(int m = 0; m < g_macros.count; m++){
            char *pos = curr;
            MacroEntry *me = &g_macros.entries[m];
            int name_len = strlen(me->identifier);
            while ((pos = strstr(pos,me->identifier)) != NULL) {
                char prev_char = (pos == curr) ? ' ' : *(pos - 1);
                if(is_ident_char(prev_char) || prev_char == '.'){
                    pos += name_len;
                    continue;
                }
                char *p = pos + name_len;
                while (*p && isspace((unsigned char)*p)){
                    p++;
                }
                if(*p != '('){
                    pos += name_len;
                    continue;
                }
                char *start_paren = p;
                p++;
                int depth = 1;
                while(*p && depth > 0){
                    if (*p == '(') depth++;
                    else if (*p == ')') depth--;
                    p++;
                }
                if(depth != 0){
                    pos += name_len;
                    continue;
                }
                char *end_paren = p;
                int args_str_len = (end_paren - 1) - (start_paren + 1);
                char *args_str = (char*)malloc(args_str_len + 1);
                strncpy(args_str, start_paren + 1, args_str_len);
                args_str[args_str_len] = '\0';
                int actual_cnt = 0;
                char **actual_args = NULL;
                depth = 0;
                int arg_start = 0;
                int a_len = strlen(args_str);
                int is_empty = 1;
                for(int k = 0; k < a_len; k++){
                    if(!isspace((unsigned char)args_str[k])){
                         is_empty = 0; 
                         break; 
                    }
                }
                if(!is_empty){
                    for(int k = 0; k <= a_len; k++){
                        if(k == a_len || (args_str[k] == ',' && depth == 0)){
                            int seg_len = k - arg_start;
                            char *seg = (char*)malloc(seg_len + 1);
                            strncpy(seg,args_str + arg_start,seg_len);
                            seg[seg_len] = '\0';
                            char *t = seg;
                            while(*t && isspace((unsigned char)*t)){
                                t++;
                            }
                            int t_len = strlen(t);
                            while(t_len > 0 && isspace((unsigned char)t[t_len - 1])){
                                t[t_len - 1] = '\0';
                                t_len--;
                            }
                            actual_args = (char**)realloc(actual_args, sizeof(char*) * (actual_cnt + 1));
                            actual_args[actual_cnt++] = strdup(t);
                            free(seg);
                            arg_start = k + 1;
                        }else if(args_str[k] == '('){
                            depth++;
                        }else if (args_str[k] == ')'){
                            depth--;
                        }
                    }
                }
                free(args_str);
                if(actual_cnt == me->num_params){
                    char *replace_end = end_paren;
                    if(!me->is_expression){
                        char *s_ptr = end_paren;
                        while (*s_ptr && isspace((unsigned char)*s_ptr)) s_ptr++;
                        if(*s_ptr == ';'){
                            replace_end = s_ptr + 1;
                        }
                    }
                    char *substituted = substitute_parameters(me->body_code, me->num_params, me->params, actual_args);
                    StrBuf *rep = sb_create();
                    if(me->is_expression){
                        sb_append(rep, "(");
                        sb_append(rep, substituted);
                        sb_append(rep, ")");
                    } else {
                        sb_append(rep, "{\n");
                        sb_append(rep, substituted);
                        sb_append(rep, "\n}");
                    }
                    free(substituted);
                    char *rep_str = sb_detach(rep);
                    StrBuf *next_sb = sb_create();
                    sb_append_n(next_sb, curr, pos - curr);
                    sb_append(next_sb, rep_str);
                    sb_append(next_sb, replace_end);
                    free(rep_str);
                    for(int k = 0; k < actual_cnt; k++){
                        free(actual_args[k]);
                    }
                    free(actual_args);
                    free(curr);
                    curr = sb_detach(next_sb);
                    modified = 1;
                    break;
                }else{
                    for(int k = 0; k < actual_cnt; k++){
                        free(actual_args[k]);
                    }
                    free(actual_args);
                    printf("//Failed to parse input code\n");
                    exit(0);
                }
            }
        }
    }
    return curr;
}
int macro_exists(const char *name){
    for(int m = 0; m < g_macros.count; m++){
        if(strcmp(g_macros.entries[m].identifier, name) == 0) return 1;
    }
    return 0;
}
void require_macro_kind(const char *name, int expect_expr){
    for(int m = 0; m < g_macros.count; m++){
        if(strcmp(g_macros.entries[m].identifier, name) == 0){
            if(g_macros.entries[m].is_expression != expect_expr){
                printf("//Failed to parse input code\n");
                exit(0);
            }
            return;
        }
    }
    printf("//Failed to parse input code\n");
    exit(0);
}
char* join_strings(const char* s1, const char* s2) {
    if (!s1 || !*s1) return strdup(s2 ? s2 : "");
    if (!s2 || !*s2) return strdup(s1);
    return concat3(s1,"\n",s2);
}
char* join_args(int count, char **args) {
    StrBuf *sb = sb_create();
    for (int i = 0; i < count; i++) {
        if (i > 0) sb_append(sb,", ");
        sb_append(sb, args[i]);
    }
    return sb_detach(sb);
}
%}

%union{
    char* str;
    struct{
        int count;
        char** args;
    }arg_list;
}

%glr-parser

%expect 1

%token <str> CLASS PUBLIC STATIC VOID MAIN STRING EXTENDS RETURN INT BOOLEAN
%token <str> IF ELSE WHILE PRINTLN THIS NEW LENGTH TRUE FALSE
%token <str> AND OR NEQ LEQ
%token <str> DEFINE_SMT0 DEFINE_SMT1 DEFINE_SMT2 DEFINE_SMT
%token <str> DEFINE_EXPR0 DEFINE_EXPR1 DEFINE_EXPR2 DEFINE_EXPR
%token <str> INTEGER IDENTIFIER

%type <str> Goal MacroDefinition MainClass TypeDeclaration MethodDeclaration VarDeclaration
%type <str> Type Statement Statements Expression PrimaryExpression
%type <str> MacroDefinitions TypeDeclarations VarDeclarations MethodDeclarations
%type <arg_list> FormalArgList3Plus ActualArgList MethodFormalList MethodFormalListNotEmpty

%nonassoc LOW
%nonassoc LOWER_THAN_ELSE
%nonassoc ELSE
%right '='
%left OR
%left AND
%left NEQ
%left LEQ
%left '+' '-'
%left '*' '/'
%right '!'
%left '[' ']' '.'

%start Goal

%%

Goal:
    MacroDefinitions MainClass TypeDeclarations {
        char* combined = join_strings($2, $3);
        char* expanded = process_macro_expansions(combined);
        printf("%s\n", expanded);
        free(combined);
        free(expanded);
    };

MacroDefinitions:
    /*empty*/ { $$ = strdup(""); }
    | MacroDefinitions MacroDefinition { $$ = strdup(""); }
;

TypeDeclarations:
    /*empty*/ { $$ = strdup(""); }
    | TypeDeclarations TypeDeclaration { $$ = join_strings($1, $2); }
;

MacroDefinition:
    DEFINE_SMT0 IDENTIFIER '(' ')' '{' Statements '}' {
        register_macro($2, 0, NULL, $6, 0);
        $$ = strdup("");
    }
    | DEFINE_SMT1 IDENTIFIER '(' IDENTIFIER ')' '{' Statements '}' {
        char *params[1] = { $4 };
        register_macro($2, 1, params, $7, 0);
        $$ = strdup("");
    }
    | DEFINE_SMT2 IDENTIFIER '(' IDENTIFIER ',' IDENTIFIER ')' '{' Statements '}' {
        char *params[2] = { $4, $6 };
        register_macro($2, 2, params, $9, 0);
        $$ = strdup("");
    }
    | DEFINE_SMT IDENTIFIER '(' FormalArgList3Plus ')' '{' Statements '}' {
        register_macro($2, $4.count, $4.args, $7, 0);
        $$ = strdup("");
    }
    | DEFINE_EXPR0 IDENTIFIER '(' ')' '(' Expression ')' {
        register_macro($2, 0, NULL, $6, 1);
        $$ = strdup("");
    }
    | DEFINE_EXPR1 IDENTIFIER '(' IDENTIFIER ')' '(' Expression ')' {
        char *params[1] = { $4 };
        register_macro($2, 1, params, $7, 1);
        $$ = strdup("");
    }
    | DEFINE_EXPR2 IDENTIFIER '(' IDENTIFIER ',' IDENTIFIER ')' '(' Expression ')' {
        char *params[2] = { $4, $6 };
        register_macro($2, 2, params, $9, 1);
        $$ = strdup("");
    }
    | DEFINE_EXPR IDENTIFIER '(' FormalArgList3Plus ')' '(' Expression ')' {
        register_macro($2, $4.count, $4.args, $7, 1);
        $$ = strdup("");
    };

FormalArgList3Plus:
    IDENTIFIER ',' IDENTIFIER ',' IDENTIFIER {
        $$.count = 3;
        $$.args = (char**)malloc(sizeof(char*) * 3);
        $$.args[0] = strdup($1);
        $$.args[1] = strdup($3);
        $$.args[2] = strdup($5);
    }
    | FormalArgList3Plus ',' IDENTIFIER {
        $$.count = $1.count + 1;
        $$.args = (char**)realloc($1.args, sizeof(char*) * $$.count);
        $$.args[$$.count - 1] = strdup($3);
    };

MainClass:
    CLASS IDENTIFIER '{' PUBLIC STATIC VOID MAIN '(' STRING '[' ']' IDENTIFIER ')' '{' PRINTLN '(' Expression ')' ';' '}' '}' {
        StrBuf *sb = sb_create();
        sb_append(sb, "class "); sb_append(sb, $2);
        sb_append(sb, " {\n  public static void main(String[] "); sb_append(sb, $12);
        sb_append(sb, ") {\nSystem.out.println("); sb_append(sb, $17);
        sb_append(sb, ");\n  }\n}");
        $$ = sb_detach(sb);
    };

TypeDeclaration:
    CLASS IDENTIFIER '{' VarDeclarations MethodDeclarations '}' {
        StrBuf *sb = sb_create();
        sb_append(sb, "class "); sb_append(sb, $2); sb_append(sb, " {\n");
        sb_append(sb, $4); sb_append(sb, "\n"); sb_append(sb, $5); sb_append(sb, "\n}\n");
        $$ = sb_detach(sb);
    }
    | CLASS IDENTIFIER EXTENDS IDENTIFIER '{' VarDeclarations MethodDeclarations '}' {
        StrBuf *sb = sb_create();
        sb_append(sb, "class "); sb_append(sb, $2); sb_append(sb, " extends "); sb_append(sb, $4);
        sb_append(sb, " {\n"); sb_append(sb, $6); sb_append(sb, "\n");
        sb_append(sb, $7); sb_append(sb, "\n}\n");
        $$ = sb_detach(sb);
    };

VarDeclarations:
    /*empty*/ { $$ = strdup(""); }
    | VarDeclarations VarDeclaration { $$ = join_strings($1, $2); };

VarDeclaration:
    Type IDENTIFIER ';' {
        $$ = concat4($1," ",$2,";");
    };

MethodDeclarations:
    /* empty */ { $$ = strdup(""); }
    | MethodDeclarations MethodDeclaration { $$ = join_strings($1, $2); };

MethodDeclaration:
    PUBLIC Type IDENTIFIER '(' MethodFormalList ')' '{' VarDeclarations Statements RETURN Expression ';' '}' {
        char* params = join_args($5.count, $5.args);
        StrBuf *sb = sb_create();
        sb_append(sb, "public "); sb_append(sb, $2); sb_append(sb, " "); sb_append(sb, $3);
        sb_append(sb, "("); sb_append(sb, params); sb_append(sb, ") {\n");
        sb_append(sb, $8);
         sb_append(sb, "\n");
         sb_append(sb, $9);
         sb_append(sb, "\nreturn "); sb_append(sb, $11); sb_append(sb, ";\n}");
        $$ = sb_detach(sb);
        free(params);
    };

MethodFormalList:
    /* empty */ { $$.count = 0; $$.args = NULL; }
    | MethodFormalListNotEmpty { $$ = $1; };

MethodFormalListNotEmpty:
    Type IDENTIFIER{
        $$.count = 1;
        $$.args = (char**)malloc(sizeof(char*));
        $$.args[0] = concat3($1, " ", $2);
    }
    | MethodFormalListNotEmpty ',' Type IDENTIFIER{
        $$.count = $1.count + 1;
        $$.args = (char**)realloc($1.args, sizeof(char*) * $$.count);
        $$.args[$$.count - 1] = concat3($3, " ", $4);
    };

Type:
    INT '[' ']'  { $$ = strdup("int[]"); }
    | BOOLEAN    { $$ = strdup("boolean"); }
    | INT        { $$ = strdup("int"); }
    | IDENTIFIER { $$ = strdup($1); };

Statements:
    /*empty*/ { $$ = strdup(""); }
    | Statements Statement { 
        StrBuf *sb = sb_create();
        sb_append(sb,$1);
         sb_append(sb, "\n");
         sb_append(sb,$2);
        $$ = sb_detach(sb);
    };

Statement:
    '{' Statements '}' {
        $$ = concat3("{\n",$2,"\n}");
    }
    | PRINTLN '(' Expression ')' ';' {
        $$ = concat3("System.out.println(",$3,");");
    }
    | IDENTIFIER '=' Expression ';' {
        $$ = concat4($1, " = ", $3, ";");
    }
    | IDENTIFIER '[' Expression ']' '=' Expression ';' {
        StrBuf *sb = sb_create();
        sb_append(sb, $1); sb_append(sb, "["); sb_append(sb, $3);
        sb_append(sb, "] = "); sb_append(sb, $6); sb_append(sb, ";");
        $$ = sb_detach(sb);
    }
    | IF '(' Expression ')' Statement %prec LOWER_THAN_ELSE {
        $$ = concat4("if (", $3, ") ", $5);
    }
    | IF '(' Expression ')' Statement ELSE Statement {
        StrBuf *sb = sb_create();
        sb_append(sb, "if ("); sb_append(sb, $3); sb_append(sb, ") ");
        sb_append(sb, $5); sb_append(sb, " else "); sb_append(sb, $7);
        $$ = sb_detach(sb);
    }
    | WHILE '(' Expression ')' Statement {
        $$ = concat4("while (", $3, ") ", $5);
    }
    | IDENTIFIER '(' ')' ';' {
        require_macro_kind($1, 0);
        $$ = concat2($1, "();");
    }
    | IDENTIFIER '(' ActualArgList ')' ';' {
        require_macro_kind($1, 0);
        char* args = join_args($3.count, $3.args);
        StrBuf *sb = sb_create();
        sb_append(sb, $1); sb_append(sb, "("); sb_append(sb, args); sb_append(sb, ");");
        $$ = sb_detach(sb);
        free(args);
    };

ActualArgList:
    Expression{
        $$.count = 1;
        $$.args = (char**)malloc(sizeof(char*));
        $$.args[0] = strdup($1);
    }
    | ActualArgList ',' Expression{
        $$.count = $1.count + 1;
        $$.args = (char**)realloc($1.args, sizeof(char*) * $$.count);
        $$.args[$$.count - 1] = strdup($3);
    };

Expression:
    PrimaryExpression AND PrimaryExpression { $$ = concat3($1, " && ", $3); }
    | PrimaryExpression OR PrimaryExpression { $$ = concat3($1, " || ", $3); }
    | PrimaryExpression NEQ PrimaryExpression { $$ = concat3($1, " != ", $3); }
    | PrimaryExpression LEQ PrimaryExpression { $$ = concat3($1, " <= ", $3); }
    | PrimaryExpression '+' PrimaryExpression { $$ = concat3($1, " + ", $3); }
    | PrimaryExpression '-' PrimaryExpression { $$ = concat3($1, " - ", $3); }
    | PrimaryExpression '*' PrimaryExpression { $$ = concat3($1, " * ", $3); }
    | PrimaryExpression '/' PrimaryExpression { $$ = concat3($1, " / ", $3); }
    | PrimaryExpression '[' PrimaryExpression ']' { $$ = concat4($1, "[", $3, "]"); }
    | PrimaryExpression '.' LENGTH { $$ = concat2($1, ".length"); }
    | PrimaryExpression '.' IDENTIFIER '(' ')' { $$ = concat4($1, ".", $3, "()"); }
    | PrimaryExpression '.' IDENTIFIER '(' ActualArgList ')' {
        char* args = join_args($5.count, $5.args);
        StrBuf *sb = sb_create();
        sb_append(sb, $1); sb_append(sb, "."); sb_append(sb, $3);
        sb_append(sb, "("); sb_append(sb, args); sb_append(sb, ")");
        $$ = sb_detach(sb);
        free(args);
    }
    | IDENTIFIER '(' ')' {
        require_macro_kind($1, 1);
        $$ = concat2($1, "()");
    }
    | IDENTIFIER '(' ActualArgList ')' {
        require_macro_kind($1, 1);
        char* args = join_args($3.count, $3.args);
        $$ = concat4($1, "(", args, ")");
        free(args);
    }
    | PrimaryExpression %prec LOW { $$ = $1; };

PrimaryExpression:
    INTEGER { $$ = strdup($1); }
    | TRUE  { $$ = strdup("true"); }
    | FALSE { $$ = strdup("false"); }
    | IDENTIFIER { $$ = strdup($1); }
    | THIS { $$ = strdup("this"); }
    | NEW INT '[' Expression ']' { $$ = concat3("new int[", $4, "]"); }
    | NEW IDENTIFIER '(' ')' { $$ = concat3("new ", $2, "()"); }
    | '!' Expression  { $$ = concat2("!", $2); }
    | '(' Expression ')' { $$ = concat3("(", $2, ")"); };

%%

void yyerror(const char *s) {
    printf("//Failed to parse input code\n");
    exit(0);
}

int main(void) {
    yyparse();
    return 0;
}