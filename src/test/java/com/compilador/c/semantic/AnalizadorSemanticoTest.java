package com.compilador.c.semantic;

import com.compilador.c.model.CategoriaSimbolo;
import com.compilador.c.parser.ast.*;
import com.compilador.c.parser.core.EspecificacionTipo;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class AnalizadorSemanticoTest {

    private static final EspecificacionTipo INT =
            new EspecificacionTipo("int", 0, false, false);

    private static final EspecificacionTipo VOID =
            new EspecificacionTipo("void", 0, false, false);

    private ResultadoSemantico analizar(NodoDeclaracion... declaraciones) {
        UnidadTraduccion programa = new UnidadTraduccion(
                Arrays.asList(declaraciones),
                1,
                1
        );

        return new AnalizadorSemantico().analizar(programa, Set.of());
    }

    private DeclaracionFuncion crearFuncion(
            String nombre,
            List<DeclaracionParametro> parametros,
            List<NodoSentencia> sentencias
    ) {
        SentenciaBloque cuerpo = new SentenciaBloque(
                sentencias,
                1,
                1
        );

        return new DeclaracionFuncion(
                INT,
                nombre,
                parametros,
                cuerpo,
                1,
                5
        );
    }

    @Test
    void registraFuncionParametroYVariableLocal() {

        DeclaracionParametro parametro = new DeclaracionParametro(
                INT, "n", false, 1, 10
        );

        DeclaracionVariable variable = new DeclaracionVariable(
                INT, "resultado", List.of(), null, 2, 9
        );

        DeclaracionFuncion funcion = crearFuncion(
                "main",
                List.of(parametro),
                List.of(variable)
        );

        ResultadoSemantico resultado = analizar(funcion);

        assertEquals(3, resultado.tablaSimbolos().size());
        assertTrue(resultado.diagnosticos().isEmpty());

        var funcionRegistrada = resultado.tablaSimbolos().get(0);
        var parametroRegistrado = resultado.tablaSimbolos().get(1);
        var variableRegistrada = resultado.tablaSimbolos().get(2);

        assertEquals("main", funcionRegistrada.nombre());
        assertEquals(CategoriaSimbolo.FUNCION, funcionRegistrada.categoria());
        assertEquals("global", funcionRegistrada.ambito());

        assertEquals("n", parametroRegistrado.nombre());
        assertEquals(CategoriaSimbolo.PARAMETRO, parametroRegistrado.categoria());
        assertEquals("main", parametroRegistrado.ambito());

        assertEquals("resultado", variableRegistrada.nombre());
        assertEquals(CategoriaSimbolo.VARIABLE, variableRegistrada.categoria());
        assertEquals("main", variableRegistrada.ambito());
    }

    @Test
    void detectaVariablesDuplicadasEnElMismoAmbito() {

        DeclaracionVariable primera = new DeclaracionVariable(
                INT, "x", List.of(), null, 2, 9
        );

        DeclaracionVariable segunda = new DeclaracionVariable(
                INT, "x", List.of(), null, 3, 9
        );

        DeclaracionFuncion funcion = crearFuncion(
                "main",
                List.of(),
                List.of(primera, segunda)
        );

        ResultadoSemantico resultado = analizar(funcion);

        assertEquals(1, resultado.diagnosticos().size());

        assertTrue(
                resultado.diagnosticos().get(0)
                        .mensaje().contains("Redeclaracion")
        );

        assertEquals("x", resultado.diagnosticos().get(0).lexema());
    }

    @Test
    void permiteVariablesConElMismoNombreEnAmbitosDistintos() {

        DeclaracionVariable variableExterna = new DeclaracionVariable(
                INT, "x", List.of(), null, 2, 9
        );

        DeclaracionVariable variableInterna = new DeclaracionVariable(
                INT, "x", List.of(), null, 4, 13
        );

        SentenciaBloque rama = new SentenciaBloque(
                List.of(variableInterna),
                3,
                5
        );

        SentenciaIf sentenciaIf = new SentenciaIf(
                null,
                rama,
                null,
                3,
                2
        );

        DeclaracionFuncion funcion = crearFuncion(
                "main",
                List.of(),
                List.of(variableExterna, sentenciaIf)
        );

        ResultadoSemantico resultado = analizar(funcion);

        assertTrue(resultado.diagnosticos().isEmpty());

        var variablesX = resultado.tablaSimbolos()
                .stream()
                .filter(s -> s.nombre().equals("x"))
                .toList();

        assertEquals(2, variablesX.size());
        assertEquals("main", variablesX.get(0).ambito());
        assertEquals("main > if#1", variablesX.get(1).ambito());
    }

    @Test
    void detectaBreakYContinueFueraDeCiclos() {

        SentenciaBreak breakIncorrecto = new SentenciaBreak(2, 5);
        SentenciaContinue continueIncorrecto = new SentenciaContinue(3, 5);

        SentenciaBloque cuerpoWhile = new SentenciaBloque(
                List.of(
                        new SentenciaBreak(6, 9),
                        new SentenciaContinue(7, 9)
                ),
                5,
                5
        );

        SentenciaWhile ciclo = new SentenciaWhile(
                null,
                cuerpoWhile,
                4,
                2
        );

        DeclaracionFuncion funcion = crearFuncion(
                "main",
                List.of(),
                List.of(
                        breakIncorrecto,
                        continueIncorrecto,
                        ciclo
                )
        );

        ResultadoSemantico resultado = analizar(funcion);

        assertEquals(2, resultado.diagnosticos().size());

        assertTrue(
                resultado.diagnosticos().get(0)
                        .mensaje().contains("break")
        );

        assertTrue(
                resultado.diagnosticos().get(1)
                        .mensaje().contains("continue")
        );
    }

    @Test
    void detectaReturnSinValorEnFuncionNoVoid() {

        SentenciaReturn retorno = new SentenciaReturn(
                null,
                3,
                5
        );

        DeclaracionFuncion funcion = crearFuncion(
                "calcular",
                List.of(),
                List.of(retorno)
        );

        ResultadoSemantico resultado = analizar(funcion);

        assertEquals(1, resultado.diagnosticos().size());

        assertTrue(
                resultado.diagnosticos().get(0)
                        .mensaje().contains("debe regresar un valor")
        );
    }

    @Test
    void registraVariablesGlobalesYStructs() {

        DeclaracionStruct estructura = new DeclaracionStruct(
                "Alumno",
                List.of(),
                1,
                1
        );

        DeclaracionVariable global = new DeclaracionVariable(
                INT,
                "total",
                List.of(),
                null,
                5,
                5
        );

        ResultadoSemantico resultado = analizar(estructura, global);

        assertEquals(2, resultado.tablaSimbolos().size());
        assertTrue(resultado.diagnosticos().isEmpty());

        assertEquals(
                CategoriaSimbolo.STRUCT,
                resultado.tablaSimbolos().get(0).categoria()
        );

        assertEquals(
                CategoriaSimbolo.VARIABLE,
                resultado.tablaSimbolos().get(1).categoria()
        );

        assertEquals("global", resultado.tablaSimbolos().get(1).ambito());
    }

    @Test
    void validaQueFuncionVoidNoRegreseUnValor() {

        SentenciaReturn retorno = new SentenciaReturn(
                null,
                3,
                5
        );

        SentenciaBloque cuerpo = new SentenciaBloque(
                List.of(retorno),
                2,
                1
        );

        DeclaracionFuncion funcion = new DeclaracionFuncion(
                VOID,
                "mostrar",
                List.of(),
                cuerpo,
                1,
                6
        );

        ResultadoSemantico resultado = analizar(funcion);

        assertTrue(resultado.diagnosticos().isEmpty());
    }

    @Test
        void permitePrototipoYDefinicionCompatible() {

        DeclaracionParametro parametro = new DeclaracionParametro(
                INT, "a", false, 1, 12
        );

        DeclaracionFuncion prototipo = new DeclaracionFuncion(
                INT, "sumar", List.of(parametro), null, 1, 5
        );

        DeclaracionFuncion definicion = crearFuncion(
                "sumar",
                List.of(parametro),
                List.of()
        );

        ResultadoSemantico resultado = analizar(prototipo, definicion);

        long funcionesSumar = resultado.tablaSimbolos()
                .stream()
                .filter(s -> s.nombre().equals("sumar"))
                .count();

        assertEquals(1, funcionesSumar);
        assertTrue(resultado.diagnosticos().isEmpty());
        }

        @Test
        void detectaDosDefinicionesDeLaMismaFuncion() {

        DeclaracionFuncion primera = crearFuncion(
                "calcular", List.of(), List.of()
        );

        DeclaracionFuncion segunda = new DeclaracionFuncion(
                INT,
                "calcular",
                List.of(),
                new SentenciaBloque(List.of(), 5, 1),
                5,
                5
        );

        ResultadoSemantico resultado = analizar(primera, segunda);

        assertEquals(1, resultado.diagnosticos().size());
        assertTrue(
                resultado.diagnosticos().get(0)
                        .mensaje().contains("Definicion duplicada")
        );
        }

        @Test
        void precargaFuncionesDeBibliotecaSegunCabecera() {

        UnidadTraduccion programa = new UnidadTraduccion(
                List.of(), 1, 1
        );

        ResultadoSemantico resultado = new AnalizadorSemantico()
                .analizar(programa, Set.of("stdio.h"));

        assertTrue(resultado.diagnosticos().isEmpty());

        assertTrue(resultado.tablaSimbolos().stream()
                .anyMatch(s -> s.nombre().equals("printf")));

        assertTrue(resultado.tablaSimbolos().stream()
                .anyMatch(s -> s.nombre().equals("scanf")));

        long funciones = resultado.tablaSimbolos().stream()
                .filter(s -> s.categoria() == CategoriaSimbolo.FUNCION)
                .count();

        assertEquals(5, funciones);
        }
}