package com.compilador.c.model;

public enum TipoToken {
    //Tipos
    PR_INT,
    PR_FLOAT,
    PR_DOUBLE,
    PR_CHAR,
    PR_VOID,
    PR_SHORT,
    PR_LONG,
    PR_UNSIGNED,
    PR_SIGNED,
    PR_CONST,
    PR_STRUCT,
    PR_TYPEDEF,
    
    //Control

    PR_IF,
    PR_FOR,
    PR_ELSE,
    PR_WHILE,
    PR_DO,
    PR_SWITCH,
    PR_CASE,
    PR_DEFAULT,
    PR_BREAK,
    PR_CONTINUE,
    PR_RETURN,
    PR_SIZEOF,

    //Valores
    IDENTIFICADOR,
    LITERAL_ENTERO,
    LITERAL_FLOTANTE,
    LITERAL_CARACTER,
    LITERAL_CADENA,

    //Aritmetico

    SUMA,
    RESTA,
    ASTERISCO,
    DIVISION,
    MODULO,
    INCREMENTO,
    DECREMENTO,

    //Asignacion
    ASIGNACION,
    SUMA_ASIGNACION,
    RESTA_ASIGNACION,
    MULT_ASIGNACION,
    DIV_ASIGNACION,
    MOD_ASIGNACION,

    //Comparacion y logicos
    IGUAL,
    DIFERENTE,
    MENOR,
    MAYOR,
    MENOR_IGUAL,
    MAYOR_IGUAL,
    Y_LOGICO,
    O_LOGICO,
    NEGACION,

    //Otros operadores
    AMPERSAND,
    BARRA,
    CIRCUNFLEJO,
    TILDE,
    DESP_IZQ,
    DESP_DER,
    PUNTO,
    FLECHA,
    INTERROGACION,
    DOS_PUNTOS,

    //Signos y fin

    PAREN_IZQ,
    PAREN_DER,
    LLAVE_IZQ,
    LLAVE_DER,
    CORCHETE_IZQ,
    CORCHETE_DER,
    PUNTO_Y_COMA,
    COMA,
    FIN_ARCHIVO

}
