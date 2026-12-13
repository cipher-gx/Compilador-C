package com.compilador.c.parser.ast;

import com.compilador.c.model.NodoAstJson;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public record SentenciaFor(
        NodoSentencia inicializacion,
        NodoExpresion condicion,
        NodoExpresion actualizacion,
        NodoSentencia cuerpo,
        int linea,
        int columna
) implements NodoSentencia {

    @Override
    public NodoAstJson aNodoJson() {
        List<NodoAstJson> hijos = new ArrayList<>();
        if (inicializacion != null) {
            hijos.add(inicializacion.aNodoJson());
        }
        if (condicion != null) {
            hijos.add(condicion.aNodoJson());
        }
        if (actualizacion != null) {
            hijos.add(actualizacion.aNodoJson());
        }
        if (cuerpo != null) {
            hijos.add(cuerpo.aNodoJson());
        }
        return new NodoAstJson(
                "SentenciaFor",
                "For",
                linea,
                columna,
                Map.of(
                        "tieneInicializacion", inicializacion != null,
                        "tieneCondicion", condicion != null,
                        "tieneActualizacion", actualizacion != null
                ),
                hijos
        );
    }
}
