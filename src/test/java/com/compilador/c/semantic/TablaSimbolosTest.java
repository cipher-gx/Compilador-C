package com.compilador.c.semantic;

import org.junit.jupiter.api.Test;

import com.compilador.c.model.CategoriaSimbolo;
import com.compilador.c.model.EntradaSimbolo;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class TablaSimbolosTest {

    @Test
    void buscaEnAmbitoActualYEnPadres() {
        TablaSimbolos tabla = new TablaSimbolos();
        assertTrue(tabla.declarar(InfoSimbolo.variable(
                "globalX", "int", "global", 1, 1, true, false)));

        tabla.entrarAmbito("main");
        assertTrue(tabla.buscar("globalX").isPresent());

        assertTrue(tabla.declarar(InfoSimbolo.variable(
                "localY", "float", "main", 2, 5, false, false)));
        assertTrue(tabla.buscar("localY").isPresent());
        assertTrue(tabla.salirAmbito());

        assertTrue(tabla.buscar("localY").isEmpty());
    }

    @Test
    void permiteOcultarVariableDeAmbitoPadrePeroNoDuplicarEnElMismo() {
        TablaSimbolos tabla = new TablaSimbolos();

        assertTrue(tabla.declarar(InfoSimbolo.variable(
                "x", "int", "global", 1, 1, true, false)));
        assertFalse(tabla.declarar(InfoSimbolo.variable(
                "x", "float", "global", 2, 1, true, false)));

        tabla.entrarAmbito("main");
        assertTrue(tabla.declarar(InfoSimbolo.variable(
                "x", "float", "main", 3, 5, true, false)));
        assertEquals("float", tabla.buscar("x").orElseThrow().tipoDato());
        assertTrue(tabla.salirAmbito());
        assertEquals("int", tabla.buscar("x").orElseThrow().tipoDato());
    }

    @Test
    void conservaHistorialAunqueSeCierreElAmbito() {
        TablaSimbolos tabla = new TablaSimbolos();
        tabla.entrarAmbito("main");
        tabla.declarar(InfoSimbolo.variable(
                "temporal", "int", "main", 2, 9, true, false));
        tabla.salirAmbito();

        assertTrue(tabla.buscar("temporal").isEmpty());
        assertEquals(1, tabla.getTodosLosSimbolos().size());
        assertEquals("main", tabla.getTodosLosSimbolos().get(0).ambito());
    }

    @Test
    void noPermiteSalirDelAmbitoGlobal() {
        TablaSimbolos tabla = new TablaSimbolos();
        assertFalse(tabla.salirAmbito());
        assertEquals("global", tabla.getRutaAmbitoActual());
    }

    @Test
    void precargaFuncionesSegunCabecerasYAdmiteLlamadasVariadicas() {
        TablaSimbolos tabla = new TablaSimbolos();
        tabla.precargarFunciones(Set.of("<stdio.h>", "math.h", "\"string.h\""));

        InfoSimbolo printf = tabla.buscar("printf").orElseThrow();
        assertEquals("FUNCION", printf.categoria());
        assertTrue(printf.variadica());

        assertTrue(tabla.buscar("sqrt").isPresent());
        assertTrue(tabla.buscar("strlen").isPresent());
        assertTrue(tabla.buscar("puts").isPresent());
        assertTrue(tabla.buscar("malloc").isEmpty());
    }

    @Test
    void precargarDosVecesNoDuplicaSimbolos() {
        TablaSimbolos tabla = new TablaSimbolos();
        tabla.precargarFunciones(Set.of("stdio.h"));
        int cantidad = tabla.getTodosLosSimbolos().size();

        tabla.precargarFunciones(Set.of("stdio.h", "math.h"));

        assertEquals(cantidad + 5, tabla.getTodosLosSimbolos().size());
        assertTrue(tabla.buscar("sqrt").isPresent());
    }

    @Test
    void categoriasInvalidasNoSeAceptan() {
        assertThrows(IllegalArgumentException.class, () ->
                new InfoSimbolo("x", "OTRA", "int", "global",
                        List.of(), 1, 1, false, false, false));
    }

    @Test
    void buscaEnAmbitosAnidadosYRespetaElCierre() {
        TablaSimbolos tabla = new TablaSimbolos();

        // Entramos al ámbito de main.
        tabla.entrarAmbito("main");

        assertTrue(tabla.declarar(InfoSimbolo.variable(
                "variableMain",
                "int",
                tabla.getRutaAmbitoActual(),
                1, 1, true, false
        )));

        // Entramos a un ámbito interno, por ejemplo un if.
        tabla.entrarAmbito("if");

        assertTrue(tabla.declarar(InfoSimbolo.variable(
                "variableIf",
                "float",
                tabla.getRutaAmbitoActual(),
                2, 5, true, false
        )));

        // El ámbito interno puede acceder a su propia variable
        // y a la variable del ámbito padre.
        assertTrue(tabla.buscar("variableIf").isPresent());
        assertTrue(tabla.buscar("variableMain").isPresent());

        // Cerramos el ámbito del if.
        assertTrue(tabla.salirAmbito());

        // La variable interna ya no debe encontrarse.
        assertTrue(tabla.buscar("variableIf").isEmpty());

        // La variable de main debe seguir disponible.
        assertTrue(tabla.buscar("variableMain").isPresent());

        // Cerramos main.
        assertTrue(tabla.salirAmbito());

        // Ninguna variable local debe estar disponible.
        assertTrue(tabla.buscar("variableMain").isEmpty());
        assertTrue(tabla.buscar("variableIf").isEmpty());

        // Ambas variables deben permanecer en el historial.
        assertEquals(2, tabla.getTodosLosSimbolos().size());
    }

    @Test
    void precargaFuncionesDeStdlib() {
        TablaSimbolos tabla = new TablaSimbolos();

        tabla.precargarFunciones(Set.of("stdlib.h"));

        // Funciones que pertenecen a stdlib.h.
        assertTrue(tabla.buscar("malloc").isPresent());
        assertTrue(tabla.buscar("free").isPresent());
        assertTrue(tabla.buscar("exit").isPresent());
        assertTrue(tabla.buscar("atoi").isPresent());
        assertTrue(tabla.buscar("abs").isPresent());

        // Funciones que pertenecen a otras bibliotecas.
        assertTrue(tabla.buscar("printf").isEmpty());
        assertTrue(tabla.buscar("sqrt").isEmpty());
    }

    @Test
    void exportaSimbolosComoEntradasSimbolo() {
        TablaSimbolos tabla = new TablaSimbolos();

        // Declaramos una variable global.
        assertTrue(tabla.declarar(InfoSimbolo.variable(
                "edad", "int", "global", 1, 1, true, false
        )));

        // Declaramos un parametro en un ambito interno.
        tabla.entrarAmbito("main");

        assertTrue(tabla.declarar(InfoSimbolo.parametro(
                "numero", "int", "main", 2, 5, false
        )));

        tabla.salirAmbito();

        // Exportamos el historial.
        List<EntradaSimbolo> entradas = tabla.getEntradasSimbolo();

        assertEquals(2, entradas.size());

        // Verificamos la variable global.
        EntradaSimbolo variable = entradas.get(0);

        assertEquals("edad", variable.nombre());
        assertEquals(CategoriaSimbolo.VARIABLE, variable.categoria());
        assertEquals("int", variable.tipoDato());
        assertEquals("global", variable.ambito());
        assertTrue(variable.inicializada());

        // Verificamos el parametro.
        EntradaSimbolo parametro = entradas.get(1);

        assertEquals("numero", parametro.nombre());
        assertEquals(CategoriaSimbolo.PARAMETRO, parametro.categoria());
        assertEquals("main", parametro.ambito());
    }
}
