package com.compilador.c.parser.ast;

import com.compilador.c.model.NodoAstJson;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public record SentenciaIf(
        NodoExpresion condicion,
        NodoSentencia ramaThen,
        NodoSentencia ramaElse,
        int linea,
        int columna
) implements NodoSentencia {

    @Override
    public NodoAstJson aNodoJson() {
        List<NodoAstJson> hijos = new ArrayList<>();
        if (condicion != null) {
            hijos.add(condicion.aNodoJson());
        }
        if (ramaThen != null) {
            hijos.add(ramaThen.aNodoJson());
        }
        if (ramaElse != null) {
            hijos.add(ramaElse.aNodoJson());
        }
        return new NodoAstJson(
                "SentenciaIf",
                ramaElse != null ? "If / Else" : "If",
                linea,
                columna,
                Map.of("tieneElse", ramaElse != null),
                hijos
        );
    }
}
