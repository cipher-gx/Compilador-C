package com.compilador.c.semantic;

import com.compilador.c.model.CategoriaSimbolo;
import com.compilador.c.model.EntradaSimbolo;

import org.junit.jupiter.api.Test;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class InfoSimboloTest {

    @Test
    void convierteFuncionAEntradaSimbolo() {
        InfoSimbolo info = InfoSimbolo.funcion(
                "sumar", "int", "global",
                List.of("int", "int"), 1, 1, false
        );

        EntradaSimbolo entrada = info.aEntradaSimbolo();

        assertEquals("sumar", entrada.nombre());
        assertEquals(CategoriaSimbolo.FUNCION, entrada.categoria());
        assertEquals("int", entrada.tipoDato());
        assertEquals(List.of("int", "int"), entrada.parametros());
    }

    @Test
    void convierteVariableAEntradaSimbolo() {
        InfoSimbolo info = InfoSimbolo.variable(
                "edad", "int", "global",
                2, 1, true, false
        );

        EntradaSimbolo entrada = info.aEntradaSimbolo();

        assertEquals("edad", entrada.nombre());
        assertEquals(CategoriaSimbolo.VARIABLE, entrada.categoria());
        assertEquals("int", entrada.tipoDato());
        assertTrue(entrada.inicializada());
    }

    @Test
    void convierteParametroAEntradaSimbolo() {
        InfoSimbolo info = InfoSimbolo.parametro(
                "numero", "int", "main",
                3, 5, false
        );

        EntradaSimbolo entrada = info.aEntradaSimbolo();

        assertEquals("numero", entrada.nombre());
        assertEquals(CategoriaSimbolo.PARAMETRO, entrada.categoria());
        assertEquals("int", entrada.tipoDato());
    }

    @Test
    void convierteStructAEntradaSimbolo() {
        InfoSimbolo info = InfoSimbolo.struct(
                "Alumno", "global", 4, 1
        );

        EntradaSimbolo entrada = info.aEntradaSimbolo();

        assertEquals("Alumno", entrada.nombre());
        assertEquals(CategoriaSimbolo.STRUCT, entrada.categoria());
        assertEquals("struct Alumno", entrada.tipoDato());
    }

    @Test
    void convierteArregloAEntradaSimbolo() {
        InfoSimbolo info = InfoSimbolo.arreglo(
                "numeros", "int", "main",
                5, 1, true, false
        );

        EntradaSimbolo entrada = info.aEntradaSimbolo();

        assertEquals("numeros", entrada.nombre());
        assertEquals(CategoriaSimbolo.ARREGLO, entrada.categoria());
        assertEquals("int", entrada.tipoDato());
        assertTrue(entrada.inicializada());
    }
}