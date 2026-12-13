package com.compilador.c.parser.ast;

import com.compilador.c.model.NodoAstJson;
import com.compilador.c.parser.core.EspecificacionTipo;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public record DeclaracionFuncion(
        EspecificacionTipo tipoRetorno,
        String nombre,
        List<DeclaracionParametro> parametros,
        SentenciaBloque cuerpo,
        int linea,
        int columna
) implements NodoDeclaracion {

    public boolean esPrototipo() {
        return cuerpo == null;
    }

    @Override
    public NodoAstJson aNodoJson() {
        List<NodoAstJson> hijos = new ArrayList<>();
        for (DeclaracionParametro param : parametros) {
            hijos.add(param.aNodoJson());
        }
        if (cuerpo != null) {
            hijos.add(cuerpo.aNodoJson());
        }
        return new NodoAstJson(
                "DeclaracionFuncion",
                nombre + "() -> " + tipoRetorno.formateado(),
                linea,
                columna,
                Map.of(
                        "nombre", nombre,
                        "tipoRetorno", tipoRetorno.formateado(),
                        "esPrototipo", esPrototipo()
                ),
                hijos
        );
    }
}
