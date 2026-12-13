package com.compilador.c.parser.ast;

import com.compilador.c.model.NodoAstJson;
import java.util.List;
import java.util.Map;

public record SentenciaExpresion(
        NodoExpresion expresion,
        int linea,
        int columna
) implements NodoSentencia {

    @Override
    public NodoAstJson aNodoJson() {
        List<NodoAstJson> hijos = (expresion != null) ? List.of(expresion.aNodoJson()) : List.of();
        return new NodoAstJson(
                "SentenciaExpresion",
                "Expresion",
                linea,
                columna,
                Map.of(),
                hijos
        );
    }
}
