package com.compilador.c.semantic;

import java.util.List;
import java.util.Objects;

/**
 * Representa un simbolo en la tabla que entrega el analizador semantico.
 */
public record EntradaSimbolo(
        String nombre,
        CategoriaSimbolo categoria,
        String tipoDato,
        String ambito,
        List<String> parametros,
        int linea,
        int columna,
        boolean inicializada
) {

    public EntradaSimbolo {
        Objects.requireNonNull(nombre, "El nombre no puede ser null");
        Objects.requireNonNull(categoria, "La categoria no puede ser null");
        Objects.requireNonNull(tipoDato, "El tipo de dato no puede ser null");
        Objects.requireNonNull(ambito, "El ambito no puede ser null");

        if (nombre.isBlank() || tipoDato.isBlank() || ambito.isBlank()) {
            throw new IllegalArgumentException(
                    "Nombre, tipo de dato y ambito no pueden estar vacios"
            );
        }

        parametros = parametros == null
                ? List.of()
                : List.copyOf(parametros);

        if (linea < 0 || columna < 0) {
            throw new IllegalArgumentException(
                    "Linea y columna no pueden ser negativas"
            );
        }
    }
}