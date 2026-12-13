package com.compilador.c.parser;

import com.compilador.c.parser.ast.NodoExpresion;

public interface AnalizadorExpresiones {
    NodoExpresion analizarExpresion();
    NodoExpresion analizarExpresionAsignacion();
}