package com.compilador.c.model;
import java.util.List;
import java.util.Map;

public record NodoAstJson(String tipoNodo, String etiqueta, int linea, int columna, Map<String, Object> atributos, List<NodoAstJson> hijos) {

}
