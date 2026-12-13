package com.compilador.c.parser.ast;

import com.compilador.c.model.NodoAstJson;
import java.util.List;
import java.util.Map;

public record SentenciaReturn(
        NodoExpresion valor,
        int linea,
        int columna
) implements NodoSentencia {

    @Override
    public NodoAstJson aNodoJson() {
        List<NodoAstJson> hijos = (valor != null) ? List.of(valor.aNodoJson()) : List.of();
        return new NodoAstJson(
                "SentenciaReturn",
                valor != null ? "Return (con valor)" : "Return",
                linea,
                columna,
                Map.of("tieneValor", valor != null),
                hijos
        );
    }
}
