package com.compilador.c.model;

public record Diagnostico(
    Fase fase,
    Severidad severidad,
    String mensaje,
    int linea,
    int columna,
    String lexema
) {}