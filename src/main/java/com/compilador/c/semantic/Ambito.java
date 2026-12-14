package com.compilador.c.semantic;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Nodo de la jerarquia de ambitos (scope) del programa C.
 */
public final class Ambito {
    private final String nombre;
    private final String ruta;
    private final Ambito padre;
    private final Map<String, InfoSimbolo> simbolos = new LinkedHashMap<>();

    public Ambito(String nombre, Ambito padre) {
    Objects.requireNonNull(nombre, "El nombre del ambito no puede ser null");

    if (nombre.isBlank()) {
        throw new IllegalArgumentException(
            "El nombre del ambito no puede estar vacio"
        );
    }

    this.nombre = nombre;
    this.padre = padre;

    // El ambito global no se agrega a la ruta de sus hijos directos.
    if (padre == null || padre.padre == null) {
        this.ruta = nombre;
    } else {
        this.ruta = padre.ruta + " > " + nombre;
    }
    }

    public String getNombre() {
        return nombre;
    }

    public String getRuta() {
        return ruta;
    }

    public Ambito getPadre() {
        return padre;
    }

    public Optional<InfoSimbolo> buscarLocal(String nombreSimbolo) {
        return Optional.ofNullable(simbolos.get(nombreSimbolo));
    }

    /**
     * Devuelve una vista de solo lectura, conservando el orden de declaracion.
     */
    public Map<String, InfoSimbolo> getSimbolos() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(simbolos));
    }

    boolean contieneLocal(String nombreSimbolo) {
        return simbolos.containsKey(nombreSimbolo);
    }

    boolean agregarLocal(InfoSimbolo simbolo) {
        if (simbolos.containsKey(simbolo.nombre())) {
            return false;
        }
        simbolos.put(simbolo.nombre(), simbolo);
        return true;
    }
}
