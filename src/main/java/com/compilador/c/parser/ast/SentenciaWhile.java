package com.compilador.c.parser.ast;

import com.compilador.c.model.NodoAstJson;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public record SentenciaWhile(
        NodoExpresion condicion,
        NodoSentencia cuerpo,
        int linea,
        int columna
) implements NodoSentencia {

    @Override
    public NodoAstJson aNodoJson() {
        List<NodoAstJson> hijos = new ArrayList<>();
        if (condicion != null) {
            hijos.add(condicion.aNodoJson());
        }
        if (cuerpo != null) {
            hijos.add(cuerpo.aNodoJson());
        }
        return new NodoAstJson(
                "SentenciaWhile",
                "While",
                linea,
                columna,
                Map.of(),
                hijos
        );
    }
}
