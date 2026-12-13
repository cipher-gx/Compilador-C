package com.compilador.c.parser.ast;

import com.compilador.c.model.NodoAstJson;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public record SentenciaDoWhile(
        NodoSentencia cuerpo,
        NodoExpresion condicion,
        int linea,
        int columna
) implements NodoSentencia {

    @Override
    public NodoAstJson aNodoJson() {
        List<NodoAstJson> hijos = new ArrayList<>();
        if (cuerpo != null) {
            hijos.add(cuerpo.aNodoJson());
        }
        if (condicion != null) {
            hijos.add(condicion.aNodoJson());
        }
        return new NodoAstJson(
                "SentenciaDoWhile",
                "Do / While",
                linea,
                columna,
                Map.of(),
                hijos
        );
    }
}
