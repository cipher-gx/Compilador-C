package com.compilador.c.semantic;

import com.compilador.c.model.CategoriaSimbolo;
import com.compilador.c.model.EntradaSimbolo;

import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Representa un simbolo durante el analisis semantico.
 *
 * <p>Se mantiene independiente del paquete model porque, en la copia del
 * repositorio recibida, todavia no existe CategoriaSimbolo/EntradaSimbolo.
 * Cuando el contrato compartido este disponible, categoria se convierte con
 * CategoriaSimbolo.valueOf(categoria).</p>
 */
public record InfoSimbolo(
        String nombre,
        String categoria,
        String tipoDato,
        String ambito,
        List<String> parametros,
        int linea,
        int columna,
        boolean inicializada,
        boolean variadica,
        boolean constante
) {
    private static final Set<String> CATEGORIAS_VALIDAS = Set.of(
            "FUNCION", "VARIABLE", "PARAMETRO", "STRUCT", "ARREGLO"
    );

    public InfoSimbolo {
        nombre = textoObligatorio(nombre, "nombre");
        categoria = textoObligatorio(categoria, "categoria").toUpperCase();
        tipoDato = textoObligatorio(tipoDato, "tipoDato");
        ambito = textoObligatorio(ambito, "ambito");
        if (!CATEGORIAS_VALIDAS.contains(categoria)) {
            throw new IllegalArgumentException("Categoria no valida: " + categoria);
        }
        parametros = parametros == null ? List.of() : List.copyOf(parametros);
        if (linea < 0 || columna < 0) {
            throw new IllegalArgumentException("Linea y columna no pueden ser negativas");
        }
        if (!"FUNCION".equals(categoria) && variadica) {
            throw new IllegalArgumentException("Solo una funcion puede ser variadica");
        }
    }

    private static String textoObligatorio(String valor, String campo) {
        Objects.requireNonNull(valor, campo + " no puede ser null");
        if (valor.isBlank()) {
            throw new IllegalArgumentException(campo + " no puede estar vacio");
        }
        return valor;
    }

    public static InfoSimbolo variable(
            String nombre, String tipoDato, String ambito,
            int linea, int columna, boolean inicializada, boolean constante
    ) {
        return new InfoSimbolo(nombre, "VARIABLE", tipoDato, ambito, List.of(),
                linea, columna, inicializada, false, constante);
    }

    public static InfoSimbolo parametro(
            String nombre, String tipoDato, String ambito,
            int linea, int columna, boolean constante
    ) {
        return new InfoSimbolo(nombre, "PARAMETRO", tipoDato, ambito, List.of(),
                linea, columna, true, false, constante);
    }

    public static InfoSimbolo funcion(
            String nombre, String tipoRetorno, String ambito,
            List<String> parametros, int linea, int columna, boolean variadica
    ) {
        return new InfoSimbolo(nombre, "FUNCION", tipoRetorno, ambito, parametros,
                linea, columna, true, variadica, false);
    }

    public static InfoSimbolo struct(
            String nombre, String ambito, int linea, int columna
    ) {
        return new InfoSimbolo(nombre, "STRUCT", "struct " + nombre, ambito,
                List.of(), linea, columna, true, false, false);
    }

    public static InfoSimbolo arreglo(
            String nombre, String tipoDato, String ambito,
            int linea, int columna, boolean inicializada, boolean constante
    ) {
        return new InfoSimbolo(nombre, "ARREGLO", tipoDato, ambito, List.of(),
                linea, columna, inicializada, false, constante);
    }

    /**
     * Crea una copia del simbolo asociada al ambito en el que se declara.
     */
    public InfoSimbolo enAmbito(String nuevoAmbito) {
        return new InfoSimbolo(nombre, categoria, tipoDato, nuevoAmbito, parametros,
                linea, columna, inicializada, variadica, constante);
    }

    /**
     * Convierte el simbolo interno al formato de salida del analisis semantico.
     */
    public EntradaSimbolo aEntradaSimbolo() {
        return new EntradaSimbolo(
                nombre,
                CategoriaSimbolo.valueOf(categoria),
                tipoDato,
                ambito,
                parametros,
                linea,
                columna,
                inicializada
        );
    }
}
