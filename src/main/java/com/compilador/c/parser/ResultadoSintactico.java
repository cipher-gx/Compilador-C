package com.compilador.c.parser;

import com.compilador.c.model.Diagnostico;
import com.compilador.c.parser.ast.UnidadTraduccion;
import java.util.List;

public record ResultadoSintactico(
        UnidadTraduccion raizAst,
        List<Diagnostico> diagnosticos
) {
}
