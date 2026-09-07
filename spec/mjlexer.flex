package rs.ac.bg.etf.pp1;

import java_cup.runtime.Symbol;

%%

%{

	// ukljucivanje informacije o poziciji tokena
	private Symbol new_symbol(int type) {
		return new Symbol(type, yyline+1, yycolumn);
	}
	
	// ukljucivanje informacije o poziciji tokena sa vrednoscu
	private Symbol new_symbol(int type, Object value) {
		return new Symbol(type, yyline+1, yycolumn, value);
	}

%}

%cup
%line
%column

%eofval{
	return new_symbol(sym.EOF);
%eofval}

%%

" " 	{ }
"\b" 	{ }
"\t" 	{ }
"\r\n" | "\n" | "\r" 	{ }
"\f" 	{ }

"//"[^\r\n]*("\r\n" | "\n" | "\r")? { }

"program"   { return new_symbol(sym.PROG,     yytext()); }
"const"     { return new_symbol(sym.CONST,    yytext()); }
"new"       { return new_symbol(sym.NEW,      yytext()); }
"print"     { return new_symbol(sym.PRINT,    yytext()); }
"read"      { return new_symbol(sym.READ,     yytext()); }
"void"      { return new_symbol(sym.VOID,     yytext()); }
"length"    { return new_symbol(sym.LENGTH,   yytext()); }
"findAny"   { return new_symbol(sym.FINDANY,  yytext()); }

"=="        { return new_symbol(sym.EQEQ,   yytext()); }
"!="        { return new_symbol(sym.NOT,    yytext()); }
">="        { return new_symbol(sym.BEQ,    yytext()); }
"<="        { return new_symbol(sym.LEQ,    yytext()); }
"++"        { return new_symbol(sym.INC,    yytext()); }
"--"        { return new_symbol(sym.DEC,    yytext()); }

"+"         { return new_symbol(sym.PLUS,           yytext()); }
"-"         { return new_symbol(sym.MINUS,          yytext()); }
"*"         { return new_symbol(sym.MUL,            yytext()); }
"/"         { return new_symbol(sym.DIV,            yytext()); }
"%"         { return new_symbol(sym.MOD,            yytext()); }
">"         { return new_symbol(sym.BIGGER,         yytext()); }
"<"         { return new_symbol(sym.LESS,           yytext()); }
"="         { return new_symbol(sym.EQ,             yytext()); }
";"         { return new_symbol(sym.SEMI,           yytext()); }
":"         { return new_symbol(sym.COLON,          yytext()); }
","         { return new_symbol(sym.COMMA,          yytext()); }
"."         { return new_symbol(sym.DOT,            yytext()); }
"("         { return new_symbol(sym.OBRACKETS,      yytext()); }
")"         { return new_symbol(sym.CBRACKETS,      yytext()); }
"["         { return new_symbol(sym.OBRACES,        yytext()); }
"]"         { return new_symbol(sym.CBRACES,        yytext()); }
"{"         { return new_symbol(sym.OPARENTHESES,   yytext()); }
"}"         { return new_symbol(sym.CPARENTHESES,   yytext()); }
"?"         { return new_symbol(sym.QUESTION,       yytext()); }
"#"			{ return new_symbol(sym.TARABA,         yytext()); }

("true"|"false") 				{ return new_symbol(sym.BOOL, yytext().equals("true") ? 1 : 0);}
([a-z]|[A-Z])[a-zA-Z0-9_]*   { return new_symbol(sym.IDENT, yytext());}
[0-9]+ 							{ return new_symbol(sym.NUMBER, new Integer (yytext()));}
"'"."'" 						{ return new_symbol(sym.CHARACTER, new Character(yytext().charAt(1)));}

. { System.err.println("Leksicka greska (" + yytext() + ") u liniji " +(yyline+1) + " u koloni " + (yycolumn+1) + "\n"); }

