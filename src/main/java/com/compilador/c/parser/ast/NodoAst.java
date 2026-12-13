package com.compilador.c.parser.ast;

import com.compilador.c.model.NodoAstJson;

public interface NodoAst {
    int linea();
    int columna();
    NodoAstJson aNodoJson();
}