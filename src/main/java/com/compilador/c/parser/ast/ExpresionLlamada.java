package com.compilador.c.parser.ast;

import com.compilador.c.model.NodoAstJson;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record ExpresionLlamada(
    NodoExpresion callee,
    List<NodoExpresion> argumentos,
    int linea,
    int columna
) implements NodoExpresion {
    @Override
    public NodoAstJson aNodoJson() {
        Map<String, Object> attrs = new LinkedHashMap<>();
        attrs.put("cantidadArgumentos", argumentos.size());
        List<NodoAstJson> hijos = new ArrayList<>();
        hijos.add(callee.aNodoJson());
        for (NodoExpresion arg : argumentos) {
            hijos.add(arg.aNodoJson());
        }
        return new NodoAstJson("ExpresionLlamada", "Llamada()", linea, columna, attrs, hijos);
    }
}
