package com.compilador.c.parser.core;

public interface AnalizadorTipos {
    boolean iniciaTipo(FlujoTokens flujo);
    EspecificacionTipo analizarTipo(FlujoTokens flujo);
}