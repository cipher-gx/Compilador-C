package com.compilador.c.parser.ast;

import com.compilador.c.model.NodoAstJson;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record ExpresionIdentificador(
    String nombre,
    int linea,
    int columna
) implements NodoExpresion {
    @Override
    public NodoAstJson aNodoJson() {
        Map<String, Object> attrs = new LinkedHashMap<>();
        attrs.put("nombre", nombre);
        return new NodoAstJson("ExpresionIdentificador", nombre, linea, columna, attrs, List.of());
    }
}
