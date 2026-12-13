package com.compilador.c.parser.ast;

import com.compilador.c.model.NodoAstJson;
import java.util.List;
import java.util.Map;

public record DeclaracionStruct(
        String nombre,
        List<DeclaracionVariable> campos,
        int linea,
        int columna
) implements NodoDeclaracion {

    @Override
    public NodoAstJson aNodoJson() {
        List<NodoAstJson> hijos = campos.stream()
                .map(NodoAst::aNodoJson)
                .toList();
        return new NodoAstJson(
                "DeclaracionStruct",
                "struct " + nombre,
                linea,
                columna,
                Map.of(
                        "nombre", nombre,
                        "cantidadCampos", campos.size()
                ),
                hijos
        );
    }
}
