package com.compilador.c.parser.ast;

import com.compilador.c.model.NodoAstJson;
import java.util.List;
import java.util.Map;

public record UnidadTraduccion(
        List<NodoDeclaracion> declaraciones,
        int linea,
        int columna
) implements NodoAst {

    @Override
    public NodoAstJson aNodoJson() {
        List<NodoAstJson> hijos = declaraciones.stream()
                .map(NodoAst::aNodoJson)
                .toList();
        return new NodoAstJson(
                "UnidadTraduccion",
                "Programa",
                linea,
                columna,
                Map.of("cantidadDeclaraciones", declaraciones.size()),
                hijos
        );
    }
}
