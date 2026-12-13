package com.compilador.c.lexer;
import com.compilador.c.model.*;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;


%%

%class AnalizadorLexicoC
%public
%unicode
%line
%column
%type Token
%xstate COMENTARIO

%{
    private int indiceToken = 0;
    private final List<Diagnostico> diagnosticos = new ArrayList<>();
    private final List<Directiva> directivas = new ArrayList<>();
    private final Set<String> cabecerasIncluidas = new LinkedHashSet<>();
    private int lineaInicioComentario = 0;
    private int columnaInicioComentario = 0;

    private Token crearToken(TipoToken tipo){
        return new Token(indiceToken++, tipo, yytext(), yyline + 1, yycolumn +1);
    }

    private void reportarError(String mensaje, int linea, int columna, String lexema){
        diagnosticos.add(new Diagnostico(Fase.LEXICO, Severidad.ERROR, mensaje, linea, columna, lexema));
    }
    private void registrarCabecera(String texto) {
        int inicio = texto.indexOf('<');
        int fin = texto.indexOf('>', inicio + 1);
        if (inicio < 0 || fin < 0) {
            inicio = texto.indexOf('"');
            fin = texto.indexOf('"', inicio + 1);
        }
        if (inicio >= 0 && fin > inicio) {
            String nombre = texto.substring(inicio + 1, fin).trim();
            if (!nombre.isEmpty()) {
                cabecerasIncluidas.add(nombre);
            }
        }
    }

    public List<Diagnostico> getDiagnostico(){
        return diagnosticos;
    }

    public List<Directiva> getDirectiva(){
        return directivas;
    }

    public Set<String> getCabecerasIncluidas() {
    return cabecerasIncluidas;
}
%}

FIN_LINEA = \r|\n|\r\n
ESPACIO   = [ \t\f]
IDENTIFICADOR = [a-zA-Z_][a-zA-Z0-9_]*
DIGITO          = [0-9]
DIGITO_HEX      = [0-9a-fA-F]
EXPONENTE       = [eE][+-]?{DIGITO}+
SUFIJO_ENTERO   = [uUlL]+
SUFIJO_FLOTANTE = [fFlL]

%%

<YYINITIAL> {

    // 1. Espacios y saltos de línea
    {ESPACIO}+  {}       
    {FIN_LINEA} {}

    // 2. Comentario de una línea
    "//"[^\r\n]*  {}

    // 3. Inicio de comentario multilínea:
    "/*" {
        lineaInicioComentario = yyline + 1;
        columnaInicioComentario = yycolumn + 1;
        yybegin(COMENTARIO);
    }

    //Directivas del preprocesado
    "#"[ \t]*"include"[^\r\n]* {
        directivas.add(new Directiva("INCLUDE", yytext().trim(), yyline+1));
        registrarCabecera(yytext());
    }

    "#"[ \t]*"define"[^\r\n]* {
        directivas.add(new Directiva("DEFINE", yytext().trim(), yyline+1));
    }

    "#"[^\r\n]* {
        directivas.add(new Directiva("OTRA", yytext().trim(), yyline+1));
        }


    "int"       {return crearToken(TipoToken.PR_INT); }
    "float"     {return crearToken(TipoToken.PR_FLOAT); }
    "double"    {return crearToken(TipoToken.PR_DOUBLE); }
    "char"      {return crearToken(TipoToken.PR_CHAR); }
    "void"      { return crearToken(TipoToken.PR_VOID); }
    "short"     { return crearToken(TipoToken.PR_SHORT); }
    "long"      { return crearToken(TipoToken.PR_LONG); }
    "unsigned"  { return crearToken(TipoToken.PR_UNSIGNED); }
    "signed"    { return crearToken(TipoToken.PR_SIGNED); }
    "const"     { return crearToken(TipoToken.PR_CONST); }
    "struct"    { return crearToken(TipoToken.PR_STRUCT); }
    "typedef"   { return crearToken(TipoToken.PR_TYPEDEF); }

    "if"        { return crearToken(TipoToken.PR_IF); }
    "else"      { return crearToken(TipoToken.PR_ELSE); }
    "while"     { return crearToken(TipoToken.PR_WHILE); }
    "do"        { return crearToken(TipoToken.PR_DO); }
    "for"       { return crearToken(TipoToken.PR_FOR); }
    "switch"    { return crearToken(TipoToken.PR_SWITCH); }
    "case"      { return crearToken(TipoToken.PR_CASE); }
    "default"   { return crearToken(TipoToken.PR_DEFAULT); }
    "break"     { return crearToken(TipoToken.PR_BREAK); }
    "continue"  { return crearToken(TipoToken.PR_CONTINUE); }
    "return"    { return crearToken(TipoToken.PR_RETURN); }
    "sizeof"    { return crearToken(TipoToken.PR_SIZEOF); }

    // Identificadores
    {IDENTIFICADOR} { return crearToken(TipoToken.IDENTIFICADOR); }

    //Literales 

    ({DIGITO}+"."{DIGITO}*{EXPONENTE}?|"."{DIGITO}+{EXPONENTE}?|{DIGITO}+{EXPONENTE}){SUFIJO_FLOTANTE}? {
        return crearToken(TipoToken.LITERAL_FLOTANTE);
    }

    // Literales enteros
    0[xX]{DIGITO_HEX}+{SUFIJO_ENTERO}? {
        return crearToken(TipoToken.LITERAL_ENTERO);
    }
    {DIGITO}+{SUFIJO_ENTERO}? {
        return crearToken(TipoToken.LITERAL_ENTERO);
    }

    // Literal de carácter
    \'([^\\\'\r\n]|\\.)\' {
        return crearToken(TipoToken.LITERAL_CARACTER);
    }

    // Literal de cadena
    \"([^\\\"\r\n]|\\.)*\" {
        return crearToken(TipoToken.LITERAL_CADENA);
    }

    // Error: cadena que abrió comillas " pero nunca las cerró antes del Enter
    \"([^\\\"\r\n]|\\.)* {
        reportarError("Cadena de texto sin cerrar", yyline + 1, yycolumn + 1, yytext());
    }

        // Operadores de 2 caracteres 
    "++"    { return crearToken(TipoToken.INCREMENTO); }
    "--"    { return crearToken(TipoToken.DECREMENTO); }
    "+="    { return crearToken(TipoToken.SUMA_ASIGNACION); }
    "-="    { return crearToken(TipoToken.RESTA_ASIGNACION); }
    "*="    { return crearToken(TipoToken.MULT_ASIGNACION); }
    "/="    { return crearToken(TipoToken.DIV_ASIGNACION); }
    "%="    { return crearToken(TipoToken.MOD_ASIGNACION); }
    "=="    { return crearToken(TipoToken.IGUAL); }
    "!="    { return crearToken(TipoToken.DIFERENTE); }
    "<="    { return crearToken(TipoToken.MENOR_IGUAL); }
    ">="    { return crearToken(TipoToken.MAYOR_IGUAL); }
    "&&"    { return crearToken(TipoToken.Y_LOGICO); }
    "||"    { return crearToken(TipoToken.O_LOGICO); }
    "->"    { return crearToken(TipoToken.FLECHA); }
    "<<"    { return crearToken(TipoToken.DESP_IZQ); }
    ">>"    { return crearToken(TipoToken.DESP_DER); }

    // Operadores de 1 carácter
    "+"     { return crearToken(TipoToken.SUMA); }
    "-"     { return crearToken(TipoToken.RESTA); }
    "*"     { return crearToken(TipoToken.ASTERISCO); }
    "/"     { return crearToken(TipoToken.DIVISION); }
    "%"     { return crearToken(TipoToken.MODULO); }
    "="     { return crearToken(TipoToken.ASIGNACION); }
    "<"     { return crearToken(TipoToken.MENOR); }
    ">"     { return crearToken(TipoToken.MAYOR); }
    "!"     { return crearToken(TipoToken.NEGACION); }
    "&"     { return crearToken(TipoToken.AMPERSAND); }
    "|"     { return crearToken(TipoToken.BARRA); }
    "^"     { return crearToken(TipoToken.CIRCUNFLEJO); }
    "~"     { return crearToken(TipoToken.TILDE); }
    "."     { return crearToken(TipoToken.PUNTO); }
    "?"     { return crearToken(TipoToken.INTERROGACION); }
    ":"     { return crearToken(TipoToken.DOS_PUNTOS); }

    // Signos de puntuación
    "("     { return crearToken(TipoToken.PAREN_IZQ); }
    ")"     { return crearToken(TipoToken.PAREN_DER); }
    "{"     { return crearToken(TipoToken.LLAVE_IZQ); }
    "}"     { return crearToken(TipoToken.LLAVE_DER); }
    "["     { return crearToken(TipoToken.CORCHETE_IZQ); }
    "]"     { return crearToken(TipoToken.CORCHETE_DER); }
    ";"     { return crearToken(TipoToken.PUNTO_Y_COMA); }
    ","     { return crearToken(TipoToken.COMA); }

    // Atrapa-errores final
    [^] {
        reportarError("Carácter no reconocido: " + yytext(), yyline + 1, yycolumn + 1, yytext());
    }


    <<EOF>> {
        return new Token(indiceToken++, TipoToken.FIN_ARCHIVO, "", yyline + 1, yycolumn + 1);
    }
}

<COMENTARIO> {

    //1. Si cierra comentario
    "*/" {
            yybegin(YYINITIAL);
        }
    
    // 2. Si encuentra cualquier cosa en comentario
    [^] {}

    // 3. Si llega al fin de archivo sin encontrar "*/":
    <<EOF>> {
        reportarError("Comentario multilínea sin cerrar", lineaInicioComentario, columnaInicioComentario, "/*");
        yybegin(YYINITIAL);
        return new Token(indiceToken++, TipoToken.FIN_ARCHIVO, "", yyline + 1, yycolumn + 1);
    }
}
