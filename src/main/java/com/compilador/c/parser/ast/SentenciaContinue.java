package com.compilador.c.parser.ast;

import com.compilador.c.model.NodoAstJson;
import java.util.List;
import java.util.Map;

public record SentenciaContinue(
        int linea,
        int columna
) implements NodoSentencia {

    @Override
    public NodoAstJson aNodoJson() {
        return new NodoAstJson(
                "SentenciaContinue",
                "Continue",
                linea,
                columna,
                Map.of(),
                List.of()
        );
    }
}
