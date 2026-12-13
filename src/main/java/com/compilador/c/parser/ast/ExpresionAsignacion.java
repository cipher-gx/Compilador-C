package com.compilador.c.parser.ast;

import com.compilador.c.model.NodoAstJson;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record ExpresionAsignacion(
    String operador, // "=", "+=", "-=", "*=", "/=", "%="
    NodoExpresion destino,
    NodoExpresion valor,
    int linea,
    int columna
) implements NodoExpresion {
    @Override
    public NodoAstJson aNodoJson() {
        Map<String, Object> attrs = new LinkedHashMap<>();
        attrs.put("operador", operador);
        return new NodoAstJson(
            "ExpresionAsignacion",
            "Asignacion (" + operador + ")",
            linea,
            columna,
            attrs,
            List.of(destino.aNodoJson(), valor.aNodoJson())
        );
    }
}
