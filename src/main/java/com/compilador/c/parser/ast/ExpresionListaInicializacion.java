package com.compilador.c.parser.ast;

import com.compilador.c.model.NodoAstJson;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Representa una lista plana de inicialización, por ejemplo {1, 2, 3}.
 * Cada elemento se conserva como una expresión del AST para su análisis
 * semántico posterior.
 */
public record ExpresionListaInicializacion(
        List<NodoExpresion> elementos,
        int linea,
        int columna
) implements NodoExpresion {

    public ExpresionListaInicializacion {
        elementos = elementos == null ? List.of() : List.copyOf(elementos);
    }

    @Override
    public NodoAstJson aNodoJson() {
        List<NodoAstJson> hijos = new ArrayList<>();
        for (NodoExpresion elemento : elementos) {
            hijos.add(elemento.aNodoJson());
        }

        Map<String, Object> atributos = new LinkedHashMap<>();
        atributos.put("cantidadElementos", elementos.size());

        return new NodoAstJson(
                "ExpresionListaInicializacion",
                "Lista de inicialización (" + elementos.size() + " elementos)",
                linea,
                columna,
                atributos,
                hijos
        );
    }
}
