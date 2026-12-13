package com.compilador.c.parser.ast;

import com.compilador.c.model.NodoAstJson;
import java.util.List;
import java.util.Map;

public record SentenciaBloque(
        List<NodoSentencia> sentencias,
        int linea,
        int columna
) implements NodoSentencia {

    @Override
    public NodoAstJson aNodoJson() {
        List<NodoAstJson> hijos = sentencias.stream()
                .map(NodoAst::aNodoJson)
                .toList();
        return new NodoAstJson(
                "SentenciaBloque",
                "Bloque",
                linea,
                columna,
                Map.of("cantidadSentencias", sentencias.size()),
                hijos
        );
    }
}
