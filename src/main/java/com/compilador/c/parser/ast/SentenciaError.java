package com.compilador.c.parser.ast;

import com.compilador.c.model.NodoAstJson;
import java.util.List;
import java.util.Map;

public record SentenciaError(
        String mensaje,
        int linea,
        int columna
) implements NodoSentencia, NodoDeclaracion {

    @Override
    public NodoAstJson aNodoJson() {
        String texto = (mensaje == null) ? "Error sintáctico" : mensaje;
        return new NodoAstJson(
                "SentenciaError",
                "Error: " + texto,
                linea,
                columna,
                Map.of("mensaje", texto),
                List.of()
        );
    }
}
