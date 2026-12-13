package com.compilador.c.model;

import java.util.List;

public record EntradaSimbolo(
    String nombre,
    CategoriaSimbolo categoria,
    String tipoDato,
    String ambito,
    List<String> parametros,
    int linea,
    int columna,
    boolean inicializada
) {}