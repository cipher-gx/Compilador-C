package com.compilador.c.model;

public record ResumenAnalisis(
    int totalTokens,
    int erroresLexicos,
    int erroresSintacticos,
    int erroresSemanticos,
    int advertencias,
    long tiempoMs
) {}