package com.compilador.c.model;

public record Token(
    int indice,
    TipoToken tipo,
    String lexema,
    int linea,
    int columna
) {}
