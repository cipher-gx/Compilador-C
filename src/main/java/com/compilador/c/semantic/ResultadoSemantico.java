package com.compilador.c.semantic;

import com.compilador.c.model.EntradaSimbolo;

import com.compilador.c.model.Diagnostico;
import java.util.List;
import java.util.Objects;

/**
 * Contiene los resultados del analisis semantico:
 * la tabla de simbolos y los diagnosticos encontrados.
 */
public record ResultadoSemantico(
        List<EntradaSimbolo> tablaSimbolos,
        List<Diagnostico> diagnosticos
) {

    public ResultadoSemantico {
        tablaSimbolos = List.copyOf(
                Objects.requireNonNull(
                        tablaSimbolos,
                        "La tabla de simbolos no puede ser null"
                )
        );

        diagnosticos = List.copyOf(
                Objects.requireNonNull(
                        diagnosticos,
                        "La lista de diagnosticos no puede ser null"
                )
        );
    }
}