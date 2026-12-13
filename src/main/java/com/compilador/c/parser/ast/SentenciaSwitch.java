package com.compilador.c.parser.ast;

import com.compilador.c.model.NodoAstJson;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public record SentenciaSwitch(
        NodoExpresion expresion,
        List<ClausulaCase> casos,
        int linea,
        int columna
) implements NodoSentencia {

    @Override
    public NodoAstJson aNodoJson() {
        List<NodoAstJson> hijos = new ArrayList<>();
        if (expresion != null) {
            hijos.add(expresion.aNodoJson());
        }
        for (ClausulaCase caso : casos) {
            hijos.add(caso.aNodoJson());
        }
        return new NodoAstJson(
                "SentenciaSwitch",
                "Switch",
                linea,
                columna,
                Map.of("cantidadCasos", casos.size()),
                hijos
        );
    }
}
