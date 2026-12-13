package com.compilador.c.parser.ast;

import com.compilador.c.model.NodoAstJson;
import com.compilador.c.parser.core.EspecificacionTipo;
import java.util.List;
import java.util.Map;

public record DeclaracionParametro(
        EspecificacionTipo tipo,
        String nombre,
        boolean esArreglo,
        int linea,
        int columna
) implements NodoAst {

    @Override
    public NodoAstJson aNodoJson() {
        String sufijo = esArreglo ? "[]" : "";
        String etiqueta = (nombre == null || nombre.isBlank())
                ? tipo.formateado() + sufijo
                : tipo.formateado() + " " + nombre + sufijo;
        return new NodoAstJson(
                "DeclaracionParametro",
                etiqueta,
                linea,
                columna,
                Map.of(
                        "nombre", nombre == null ? "" : nombre,
                        "tipo", tipo.formateado(),
                        "esArreglo", esArreglo
                ),
                List.of()
        );
    }
}
