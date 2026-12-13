package com.compilador.c.parser.ast;

import com.compilador.c.model.NodoAstJson;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public record ClausulaCase(
        NodoExpresion valor, // null si es "default:"
        List<NodoSentencia> sentencias,
        int linea,
        int columna
) implements NodoAst {

    public boolean esDefault() {
        return valor == null;
    }

    @Override
    public NodoAstJson aNodoJson() {
        List<NodoAstJson> hijos = new ArrayList<>();
        if (valor != null) {
            hijos.add(valor.aNodoJson());
        }
        for (NodoSentencia sentencia : sentencias) {
            hijos.add(sentencia.aNodoJson());
        }
        return new NodoAstJson(
                "ClausulaCase",
                esDefault() ? "Default" : "Case",
                linea,
                columna,
                Map.of("esDefault", esDefault()),
                hijos
        );
    }
}
