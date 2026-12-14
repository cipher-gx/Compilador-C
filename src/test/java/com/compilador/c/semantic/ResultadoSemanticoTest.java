package com.compilador.c.semantic;

import com.compilador.c.model.CategoriaSimbolo;
import com.compilador.c.model.EntradaSimbolo;

import com.compilador.c.model.Diagnostico;
import com.compilador.c.model.Fase;
import com.compilador.c.model.Severidad;



import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ResultadoSemanticoTest {

    @Test
    void conservaSimbolosYDiagnosticosSinPermitirModificaciones() {

        List<EntradaSimbolo> simbolos = new ArrayList<>();

        simbolos.add(new EntradaSimbolo(
                "edad",
                CategoriaSimbolo.VARIABLE,
                "int",
                "global",
                List.of(),
                1,
                1,
                true
        ));

        List<Diagnostico> diagnosticos = new ArrayList<>();

        diagnosticos.add(new Diagnostico(
                Fase.SEMANTICO,
                Severidad.ERROR,
                "Variable no declarada",
                2,
                5,
                "altura"
        ));

        // Construimos el resultado semantico.
        ResultadoSemantico resultado = new ResultadoSemantico(
                simbolos,
                diagnosticos
        );

        // Modificamos las listas originales.
        simbolos.clear();
        diagnosticos.clear();

        // El resultado debe conservar sus datos.
        assertEquals(1, resultado.tablaSimbolos().size());
        assertEquals(1, resultado.diagnosticos().size());

        assertEquals(
                CategoriaSimbolo.VARIABLE,
                resultado.tablaSimbolos().get(0).categoria()
        );

        assertEquals(
                Fase.SEMANTICO,
                resultado.diagnosticos().get(0).fase()
        );

        // Las listas del resultado no deben poder modificarse.
        assertThrows(
                UnsupportedOperationException.class,
                () -> resultado.tablaSimbolos().clear()
        );

        assertThrows(
                UnsupportedOperationException.class,
                () -> resultado.diagnosticos().clear()
        );
    }

    @Test
    void integraTablaSimbolosConResultadoSemantico() {

        TablaSimbolos tabla = new TablaSimbolos();

        // Declarar una variable global.
        assertTrue(tabla.declarar(InfoSimbolo.variable(
                "edad", "int", "global",
                1, 1, true, false
        )));

        // Declarar una variable local.
        tabla.entrarAmbito("main");

        assertTrue(tabla.declarar(InfoSimbolo.variable(
                "altura", "float", "main",
                2, 5, false, false
        )));

        tabla.salirAmbito();

        // Crear un diagnostico semantico.
        List<Diagnostico> diagnosticos = List.of(
                new Diagnostico(
                        Fase.SEMANTICO,
                        Severidad.ERROR,
                        "Variable no declarada",
                        3, 1,
                        "peso"
                )
        );

        // Construir el resultado completo.
        ResultadoSemantico resultado = new ResultadoSemantico(
                tabla.getEntradasSimbolo(),
                diagnosticos
        );

        // Verificar los simbolos.
        assertEquals(2, resultado.tablaSimbolos().size());
        assertEquals("edad",
                resultado.tablaSimbolos().get(0).nombre());
        assertEquals("altura",
                resultado.tablaSimbolos().get(1).nombre());

        // Verificar el diagnostico.
        assertEquals(1, resultado.diagnosticos().size());
        assertEquals(
                Fase.SEMANTICO,
                resultado.diagnosticos().get(0).fase()
        );
        assertEquals(
                Severidad.ERROR,
                resultado.diagnosticos().get(0).severidad()
        );
    }
}