%{
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include "A1.tab.h"

static int make_tok(int token_type) {
    yylval.str = strdup(yytext);
    return token_type;
}
%}

%option noyywrap

DIGIT       [0-9]
NUMBER      {DIGIT}+
IDENTIFIER  [a-zA-Z_][a-zA-Z0-9_]*

%%

"#defineStmt0" { return make_tok(DEFINE_SMT0); }
"#defineStmt1" { return make_tok(DEFINE_SMT1); }
"#defineStmt2" { return make_tok(DEFINE_SMT2); }
"#defineStmt"  { return make_tok(DEFINE_SMT); }
"#defineExpr0" { return make_tok(DEFINE_EXPR0); }
"#defineExpr1" { return make_tok(DEFINE_EXPR1); }
"#defineExpr2" { return make_tok(DEFINE_EXPR2); }
"#defineExpr"  { return make_tok(DEFINE_EXPR); }

"class" { return make_tok(CLASS); }
"public" { return make_tok(PUBLIC); }
"static" { return make_tok(STATIC); }
"void"  { return make_tok(VOID); }
"main"  { return make_tok(MAIN); }
"String"  { return make_tok(STRING); }
"extends" { return make_tok(EXTENDS); }
"return" { return make_tok(RETURN); }
"int" { return make_tok(INT); }
"boolean" { return make_tok(BOOLEAN); }
"if"   { return make_tok(IF); }
"else"  { return make_tok(ELSE); }
"while" { return make_tok(WHILE); }
"System.out.println" { return make_tok(PRINTLN); }
"this" { return make_tok(THIS); }
"new"  { return make_tok(NEW); }
"length" { return make_tok(LENGTH); }
"true"   { return make_tok(TRUE); }
"false"  { return make_tok(FALSE); }

"&&" { return make_tok(AND); }
"||" { return make_tok(OR); }
"!=" { return make_tok(NEQ); }
"<=" { return make_tok(LEQ); }

"{" { return '{'; }
"}" { return '}'; }
"(" { return '('; }
")" { return ')'; }
"[" { return '['; }
"]" { return ']'; }
";" { return ';'; }
"," { return ','; }
"=" { return '='; }
"+" { return '+'; }
"-" { return '-'; }
"*" { return '*'; }
"/" { return '/'; }
"!" { return '!'; }
"." { return '.'; }
"<" { return '<'; }

{NUMBER}     { return make_tok(INTEGER); }
{IDENTIFIER} { return make_tok(IDENTIFIER); }

"//".*                    /* ignore inline comments */
"/*"([^*]|\*+[^/*])*\*+"/" /* ignore multiline comments */
[ \t\r\n\f\v\xc2\xa0]+     /* ignore whitespace */

. { return yytext[0]; }

%%