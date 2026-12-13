package com.compilador.c.model;

import java.util.List;

public record RespuestaAnalisis(
    boolean exito,
    ResumenAnalisis resumen,
    List<Directiva> directivas,
    List<Token> tokens,
    NodoAstJson ast,
    List<EntradaSimbolo> tablaSimbolos,
    List<Diagnostico> diagnosticos
) {}