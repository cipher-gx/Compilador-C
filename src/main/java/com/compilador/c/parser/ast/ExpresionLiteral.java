package com.compilador.c.parser.ast;

import com.compilador.c.model.NodoAstJson;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record ExpresionLiteral(
    String valor,
    String tipoLiteral, // "ENTERO", "FLOTANTE", "CARACTER", "CADENA"
    int linea,
    int columna
) implements NodoExpresion {
    @Override
    public NodoAstJson aNodoJson() {
        Map<String, Object> attrs = new LinkedHashMap<>();
        attrs.put("valor", valor);
        attrs.put("tipoLiteral", tipoLiteral);
        return new NodoAstJson("ExpresionLiteral", valor, linea, columna, attrs, List.of());
    }
}
