package com.compilador.c.parser.ast;

import com.compilador.c.model.NodoAstJson;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record ExpresionUnaria(
    String operador,
    NodoExpresion operando,
    boolean esPostfija,
    int linea,
    int columna
) implements NodoExpresion {
    @Override
    public NodoAstJson aNodoJson() {
        Map<String, Object> attrs = new LinkedHashMap<>();
        attrs.put("operador", operador);
        attrs.put("esPostfija", esPostfija);
        String etiqueta = esPostfija
            ? operando.aNodoJson().etiqueta() + operador
            : operador + " (unario)";
        return new NodoAstJson(
            "ExpresionUnaria",
            etiqueta,
            linea,
            columna,
            attrs,
            List.of(operando.aNodoJson())
        );
    }
}
