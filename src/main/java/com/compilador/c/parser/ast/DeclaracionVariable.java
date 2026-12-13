package com.compilador.c.parser.ast;

import com.compilador.c.model.NodoAstJson;
import com.compilador.c.parser.core.EspecificacionTipo;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public record DeclaracionVariable(
        EspecificacionTipo tipo,
        String nombre,
        List<NodoExpresion> dimensionesArreglo,
        NodoExpresion inicializador,
        int linea,
        int columna
) implements NodoDeclaracion, NodoSentencia {

    public boolean esArreglo() {
        return dimensionesArreglo != null && !dimensionesArreglo.isEmpty();
    }

    @Override
    public NodoAstJson aNodoJson() {
        List<NodoAstJson> hijos = new ArrayList<>();
        if (dimensionesArreglo != null) {
            for (NodoExpresion dim : dimensionesArreglo) {
                if (dim != null) {
                    hijos.add(dim.aNodoJson());
                }
            }
        }
        if (inicializador != null) {
            hijos.add(inicializador.aNodoJson());
        }
        String sufijo = esArreglo() ? "[]".repeat(dimensionesArreglo.size()) : "";
        return new NodoAstJson(
                "DeclaracionVariable",
                "Variable: " + tipo.formateado() + " " + nombre + sufijo,
                linea,
                columna,
                Map.of(
                        "nombre", nombre,
                        "tipo", tipo.formateado(),
                        "esArreglo", esArreglo(),
                        "dimensiones", esArreglo() ? dimensionesArreglo.size() : 0,
                        "tieneInicializador", inicializador != null
                ),
                hijos
        );
    }
}
