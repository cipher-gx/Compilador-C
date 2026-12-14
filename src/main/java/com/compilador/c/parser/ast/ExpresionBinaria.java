package com.compilador.c.parser.ast;

import com.compilador.c.model.NodoAstJson;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record ExpresionBinaria(
    String operador,
    NodoExpresion izquierda,
    NodoExpresion derecha,
    int linea,
    int columna
) implements NodoExpresion {
    @Override
    public NodoAstJson aNodoJson() {
        Map<String, Object> attrs = new LinkedHashMap<>();
        attrs.put("operador", operador);
        return new NodoAstJson(
            "ExpresionBinaria",
            "Op (" + operador + ")",
            linea,
            columna,
            attrs,
            List.of(izquierda.aNodoJson(), derecha.aNodoJson())
        );
    }
}
