package com.compilador.c.semantic;

import com.compilador.c.model.EntradaSimbolo;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;


/**
 * Administra la jerarquia de ambitos y el historial de simbolos del programa.
 *
 * <p>buscar() consulta el ambito actual y despues sus padres. declarar()
 * solamente impide duplicados en el ambito actual, permitiendo ocultamiento
 * (shadowing) en un bloque interno. Los simbolos declarados se conservan en
 * el historial aunque su ambito deje de estar activo.</p>
 */
public final class TablaSimbolos {
    private final Ambito global;
    private final List<InfoSimbolo> todosLosSimbolos = new ArrayList<>();
    private Ambito actual;

    public TablaSimbolos() {
        this.global = new Ambito("global", null);
        this.actual = global;
    }

    public Ambito getGlobal() {
        return global;
    }

    public Ambito getAmbitoActual() {
        return actual;
    }

    public String getRutaAmbitoActual() {
        return actual.getRuta();
    }

    /**
     * Crea un ambito hijo y lo convierte en el ambito activo.
     * El nombre puede incluir un numero, por ejemplo "if#1" o "for#2".
     */
    public Ambito entrarAmbito(String nombre) {
        actual = new Ambito(nombre, actual);
        return actual;
    }

    /**
     * Regresa al ambito padre. Devuelve false si ya se esta en global.
     */
    public boolean salirAmbito() {
        if (actual.getPadre() == null) {
            return false;
        }
        actual = actual.getPadre();
        return true;
    }

    /**
     * Declara un simbolo en el ambito actual.
     *
     * @return false si ya existe el mismo nombre en el ambito actual.
     */
    public boolean declarar(InfoSimbolo simbolo) {
        Objects.requireNonNull(simbolo, "El simbolo no puede ser null");
        if (actual.contieneLocal(simbolo.nombre())) {
            return false;
        }

        InfoSimbolo asociadoAlAmbito = simbolo.enAmbito(actual.getRuta());
        boolean agregado = actual.agregarLocal(asociadoAlAmbito);
        if (agregado) {
            todosLosSimbolos.add(asociadoAlAmbito);
        }
        return agregado;
    }

    /**
     * Busca desde el ambito actual hacia sus padres.
     */
    public Optional<InfoSimbolo> buscar(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            return Optional.empty();
        }

        for (Ambito cursor = actual; cursor != null; cursor = cursor.getPadre()) {
            Optional<InfoSimbolo> encontrado = cursor.buscarLocal(nombre);
            if (encontrado.isPresent()) {
                return encontrado;
            }
        }
        return Optional.empty();
    }

    /**
     * Busca exclusivamente en el ambito actual.
     */
    public Optional<InfoSimbolo> buscarEnAmbitoActual(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            return Optional.empty();
        }
        return actual.buscarLocal(nombre);
    }

    /**
     * Historial completo para exportar a la futura tabla EntradaSimbolo.
     * Incluye variables de bloques que ya fueron cerrados.
     */
    public List<InfoSimbolo> getTodosLosSimbolos() {
        return List.copyOf(todosLosSimbolos);
    }
    
    /**
     * Devuelve el historial de simbolos en el formato EntradaSimbolo.
     */
    public List<EntradaSimbolo> getEntradasSimbolo() {
        return todosLosSimbolos.stream()
                .map(InfoSimbolo::aEntradaSimbolo)
                .toList();
    }

    /**
     * Registra funciones de biblioteca de acuerdo con los #include.
     * Cada función se registra únicamente si se incluye su cabecera.
     */
    public void precargarFunciones(Set<String> cabecerasIncluidas) {
        Set<String> cabeceras = normalizarCabeceras(cabecerasIncluidas);

        if (cabeceras.contains("stdio.h")) {
            registrarFuncion("printf", "int", List.of("const char*"), true);
            registrarFuncion("scanf", "int", List.of("const char*"), true);
            registrarFuncion("puts", "int", List.of("const char*"), false);
            registrarFuncion("getchar", "int", List.of(), false);
            registrarFuncion("putchar", "int", List.of("int"), false);
        }

        if (cabeceras.contains("stdlib.h")) {
            registrarFuncion("malloc", "void*", List.of("size_t"), false);
            registrarFuncion("free", "void", List.of("void*"), false);
            registrarFuncion("exit", "void", List.of("int"), false);
            registrarFuncion("atoi", "int", List.of("const char*"), false);
            registrarFuncion("abs", "int", List.of("int"), false);
        }

        if (cabeceras.contains("string.h")) {
            registrarFuncion("strlen", "size_t", List.of("const char*"), false);
            registrarFuncion("strcpy", "char*", List.of("char*", "const char*"), false);
            registrarFuncion("strcmp", "int", List.of("const char*", "const char*"), false);
            registrarFuncion("strcat", "char*", List.of("char*", "const char*"), false);
        }

        if (cabeceras.contains("math.h")) {
            registrarFuncion("sqrt", "double", List.of("double"), false);
            registrarFuncion("pow", "double", List.of("double", "double"), false);
            registrarFuncion("sin", "double", List.of("double"), false);
            registrarFuncion("cos", "double", List.of("double"), false);
            registrarFuncion("fabs", "double", List.of("double"), false);
        }
    }

    private void registrarFuncion(
            String nombre, String retorno, List<String> parametros, boolean variadica
    ) {
        InfoSimbolo funcion = InfoSimbolo.funcion(
                nombre, retorno, global.getRuta(), parametros, 0, 0, variadica
        );
        // Una segunda llamada a precargar no debe duplicar las funciones.
        if (!global.contieneLocal(nombre)) {
            global.agregarLocal(funcion);
            todosLosSimbolos.add(funcion);
        }
    }

    private Set<String> normalizarCabeceras(Set<String> cabeceras) {
        if (cabeceras == null || cabeceras.isEmpty()) {
            return Set.of();
        }

        Set<String> resultado = new LinkedHashSet<>();
        for (String cabecera : cabeceras) {
            if (cabecera == null || cabecera.isBlank()) {
                continue;
            }
            String normalizada = cabecera.trim()
                    .replace("<", "")
                    .replace(">", "")
                    .replace("\"", "")
                    .toLowerCase(Locale.ROOT);
            resultado.add(normalizada);
        }
        return resultado;
    }
}
