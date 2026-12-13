package com.compilador.c.parser.ast;

import com.compilador.c.model.NodoAstJson;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record ExpresionError(
    String descripcion,
    int linea,
    int columna
) implements NodoExpresion {
    @Override
    public NodoAstJson aNodoJson() {
        Map<String, Object> attrs = new LinkedHashMap<>();
        attrs.put("error", descripcion);
        return new NodoAstJson("ExpresionError", "Error: " + descripcion, linea, columna, attrs, List.of());
    }
}
