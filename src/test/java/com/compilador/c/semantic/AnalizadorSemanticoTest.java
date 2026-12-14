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

        @Test
        void detectaIdentificadorNoDeclaradoEnExpresion() {

        SentenciaExpresion sentencia = new SentenciaExpresion(
                new ExpresionIdentificador("desconocida", 4, 12),
                4,
                12
        );

        DeclaracionFuncion funcion = crearFuncion(
                "main",
                List.of(),
                List.of(sentencia)
        );

        ResultadoSemantico resultado = analizar(funcion);

        assertEquals(1, resultado.diagnosticos().size());

        var diagnostico = resultado.diagnosticos().get(0);

        assertEquals("desconocida", diagnostico.lexema());
        assertEquals(4, diagnostico.linea());
        assertEquals(12, diagnostico.columna());
        assertEquals("SEMANTICO", diagnostico.fase().name());
        }

        @Test
        void permiteIdentificadoresDeclaradosEnExpresiones() {

        DeclaracionVariable variable = new DeclaracionVariable(
                INT, "edad", List.of(), null, 2, 9
        );

        ExpresionBinaria expresion = new ExpresionBinaria(
                "+",
                new ExpresionIdentificador("edad", 3, 15),
                new ExpresionLiteral("5", "ENTERO", 3, 22),
                3,
                20
        );

        SentenciaExpresion sentencia = new SentenciaExpresion(
                expresion, 3, 15
        );

        DeclaracionFuncion funcion = crearFuncion(
                "main",
                List.of(),
                List.of(variable, sentencia)
        );

        ResultadoSemantico resultado = analizar(funcion);

        assertTrue(resultado.diagnosticos().isEmpty());
        }

        @Test
        void detectaLlamadaAFuncionNoDeclarada() {

        ExpresionLlamada llamada = new ExpresionLlamada(
                new ExpresionIdentificador("funcionInexistente", 4, 5),
                List.of(),
                4,
                5
        );

        SentenciaExpresion sentencia = new SentenciaExpresion(
                llamada, 4, 5
        );

        DeclaracionFuncion funcion = crearFuncion(
                "main",
                List.of(),
                List.of(sentencia)
        );

        ResultadoSemantico resultado = analizar(funcion);

        assertEquals(1, resultado.diagnosticos().size());

        assertEquals(
                "funcionInexistente",
                resultado.diagnosticos().get(0).lexema()
        );

        assertTrue(
                resultado.diagnosticos().get(0).mensaje()
                        .contains("Funcion")
        );
        }

        @Test
        void detectaTipoDeRetornoIncompatible() {

        SentenciaReturn retorno = new SentenciaReturn(
                new ExpresionLiteral("\"Hola\"", "CADENA", 3, 12),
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
                resultado.diagnosticos().get(0).mensaje()
                        .contains("Tipo de retorno incompatible")
        );
        }

        @Test
        void permiteRetornoConConversionNumerica() {

        ExpresionBinaria expresion = new ExpresionBinaria(
                "+",
                new ExpresionLiteral("5", "ENTERO", 3, 12),
                new ExpresionLiteral("2.5", "FLOTANTE", 3, 16),
                3,
                14
        );

        SentenciaReturn retorno = new SentenciaReturn(
                expresion,
                3,
                5
        );

        DeclaracionFuncion funcion = crearFuncion(
                "calcular",
                List.of(),
                List.of(retorno)
        );

        ResultadoSemantico resultado = analizar(funcion);

        assertTrue(resultado.diagnosticos().isEmpty());
        }

        @Test
        void detectaAsignacionAConstante() {

        EspecificacionTipo tipoConstante =
                new EspecificacionTipo("int", 0, true, false);

        DeclaracionVariable constante = new DeclaracionVariable(
                tipoConstante, "limite", List.of(), null, 2, 9
        );

        ExpresionAsignacion asignacion = new ExpresionAsignacion(
                "=",
                new ExpresionIdentificador("limite", 3, 5),
                new ExpresionLiteral("200", "ENTERO", 3, 14),
                3,
                12
        );

        DeclaracionFuncion funcion = crearFuncion(
                "main",
                List.of(),
                List.of(
                        constante,
                        new SentenciaExpresion(asignacion, 3, 5)
                )
        );

        ResultadoSemantico resultado = analizar(funcion);

        assertEquals(1, resultado.diagnosticos().size());

        assertTrue(
                resultado.diagnosticos().get(0).mensaje()
                        .contains("variable constante")
        );
        }

        @Test
        void detectaAsignacionDeTiposIncompatibles() {

        DeclaracionVariable variable = new DeclaracionVariable(
                INT, "edad", List.of(), null, 2, 9
        );

        ExpresionAsignacion asignacion = new ExpresionAsignacion(
                "=",
                new ExpresionIdentificador("edad", 3, 5),
                new ExpresionLiteral("\"veinte\"", "CADENA", 3, 12),
                3,
                10
        );

        DeclaracionFuncion funcion = crearFuncion(
                "main",
                List.of(),
                List.of(
                        variable,
                        new SentenciaExpresion(asignacion, 3, 5)
                )
        );

        ResultadoSemantico resultado = analizar(funcion);

        assertEquals(1, resultado.diagnosticos().size());

        assertTrue(
                resultado.diagnosticos().get(0).mensaje()
                        .contains("Asignacion incompatible")
        );
        }

        @Test
        void detectaModuloConOperandosNoEnteros() {

        ExpresionBinaria modulo = new ExpresionBinaria(
                "%",
                new ExpresionLiteral("5.5", "FLOTANTE", 3, 12),
                new ExpresionLiteral("2", "ENTERO", 3, 18),
                3,
                16
        );

        DeclaracionFuncion funcion = crearFuncion(
                "main",
                List.of(),
                List.of(new SentenciaExpresion(modulo, 3, 12))
        );

        ResultadoSemantico resultado = analizar(funcion);

        assertEquals(1, resultado.diagnosticos().size());

        assertTrue(
                resultado.diagnosticos().get(0).mensaje()
                        .contains("requiere operandos enteros")
        );
        }

        @Test
        void permiteAsignacionEntreTiposNumericos() {

        DeclaracionVariable variable = new DeclaracionVariable(
                INT, "resultado", List.of(), null, 2, 9
        );

        ExpresionAsignacion asignacion = new ExpresionAsignacion(
                "=",
                new ExpresionIdentificador("resultado", 3, 5),
                new ExpresionLiteral("8.5", "FLOTANTE", 3, 18),
                3,
                15
        );

        DeclaracionFuncion funcion = crearFuncion(
                "main",
                List.of(),
                List.of(
                        variable,
                        new SentenciaExpresion(asignacion, 3, 5)
                )
        );

        ResultadoSemantico resultado = analizar(funcion);

        assertTrue(resultado.diagnosticos().isEmpty());
        }

        @Test
        void detectaCantidadIncorrectaDeArgumentos() {

        DeclaracionParametro a = new DeclaracionParametro(
                INT, "a", false, 1, 15
        );

        DeclaracionParametro b = new DeclaracionParametro(
                INT, "b", false, 1, 22
        );

        DeclaracionFuncion prototipo = new DeclaracionFuncion(
                INT, "sumar", List.of(a, b), null, 1, 5
        );

        ExpresionLlamada llamada = new ExpresionLlamada(
                new ExpresionIdentificador("sumar", 4, 5),
                List.of(new ExpresionLiteral("10", "ENTERO", 4, 11)),
                4,
                5
        );

        DeclaracionFuncion main = crearFuncion(
                "main",
                List.of(),
                List.of(new SentenciaExpresion(llamada, 4, 5))
        );

        ResultadoSemantico resultado = analizar(prototipo, main);

        assertEquals(1, resultado.diagnosticos().size());

        assertTrue(
                resultado.diagnosticos().get(0).mensaje()
                        .contains("Cantidad de argumentos incorrecta")
        );
        }

        @Test
        void detectaArgumentosDeTiposIncompatibles() {

        DeclaracionParametro parametro = new DeclaracionParametro(
                INT, "numero", false, 1, 15
        );

        DeclaracionFuncion prototipo = new DeclaracionFuncion(
                INT, "procesar", List.of(parametro), null, 1, 5
        );

        ExpresionLlamada llamada = new ExpresionLlamada(
                new ExpresionIdentificador("procesar", 4, 5),
                List.of(new ExpresionLiteral(
                        "\"Hola\"", "CADENA", 4, 14
                )),
                4,
                5
        );

        DeclaracionFuncion main = crearFuncion(
                "main",
                List.of(),
                List.of(new SentenciaExpresion(llamada, 4, 5))
        );

        ResultadoSemantico resultado = analizar(prototipo, main);

        assertEquals(1, resultado.diagnosticos().size());

        assertTrue(
                resultado.diagnosticos().get(0).mensaje()
                        .contains("Tipo incompatible en el argumento")
        );
        }

        @Test
        void permiteLlamadasConArgumentosCompatibles() {

        EspecificacionTipo FLOAT =
                new EspecificacionTipo("float", 0, false, false);

        DeclaracionParametro a = new DeclaracionParametro(
                INT, "a", false, 1, 15
        );

        DeclaracionParametro b = new DeclaracionParametro(
                FLOAT, "b", false, 1, 22
        );

        DeclaracionFuncion prototipo = new DeclaracionFuncion(
                INT, "sumar", List.of(a, b), null, 1, 5
        );

        ExpresionLlamada llamada = new ExpresionLlamada(
                new ExpresionIdentificador("sumar", 4, 5),
                List.of(
                        new ExpresionLiteral("10", "ENTERO", 4, 11),
                        new ExpresionLiteral("2.5", "FLOTANTE", 4, 15)
                ),
                4,
                5
        );

        DeclaracionFuncion main = crearFuncion(
                "main",
                List.of(),
                List.of(new SentenciaExpresion(llamada, 4, 5))
        );

        ResultadoSemantico resultado = analizar(prototipo, main);

        assertTrue(resultado.diagnosticos().isEmpty());
        }

        @Test
        void permiteArgumentosAdicionalesEnFuncionVariadica() {

        ExpresionLlamada llamada = new ExpresionLlamada(
                new ExpresionIdentificador("printf", 3, 5),
                List.of(
                        new ExpresionLiteral(
                                "\"Valor: %d %.1f\"",
                                "CADENA",
                                3,
                                12
                        ),
                        new ExpresionLiteral("10", "ENTERO", 3, 30),
                        new ExpresionLiteral("2.5", "FLOTANTE", 3, 34)
                ),
                3,
                5
        );

        DeclaracionFuncion main = crearFuncion(
                "main",
                List.of(),
                List.of(new SentenciaExpresion(llamada, 3, 5))
        );

        UnidadTraduccion programa = new UnidadTraduccion(
                List.of(main),
                1,
                1
        );

        ResultadoSemantico resultado = new AnalizadorSemantico()
                .analizar(programa, Set.of("stdio.h"));

        assertTrue(resultado.diagnosticos().isEmpty());
        }

        @Test
        void detectaComparacionRelacionalIncompatible() {

        ExpresionBinaria expresion = new ExpresionBinaria(
                "<",
                new ExpresionLiteral("10", "ENTERO", 3, 5),
                new ExpresionLiteral("\"hola\"", "CADENA", 3, 10),
                3,
                8
        );

        DeclaracionFuncion funcion = crearFuncion(
                "main",
                List.of(),
                List.of(new SentenciaExpresion(expresion, 3, 5))
        );

        ResultadoSemantico resultado = analizar(funcion);

        assertEquals(1, resultado.diagnosticos().size());
        assertTrue(
                resultado.diagnosticos().get(0).mensaje()
                        .contains("requiere operandos numericos")
        );
        }

        @Test
        void detectaOperadorLogicoConTipoNoEscalar() {

        EspecificacionTipo tipoStruct =
                new EspecificacionTipo("struct Punto", 0, false, false);

        DeclaracionVariable punto = new DeclaracionVariable(
                tipoStruct, "punto", List.of(), null, 2, 9
        );

        ExpresionBinaria expresion = new ExpresionBinaria(
                "&&",
                new ExpresionIdentificador("punto", 3, 5),
                new ExpresionLiteral("1", "ENTERO", 3, 15),
                3,
                12
        );

        DeclaracionFuncion funcion = crearFuncion(
                "main",
                List.of(),
                List.of(
                        punto,
                        new SentenciaExpresion(expresion, 3, 5)
                )
        );

        ResultadoSemantico resultado = analizar(funcion);

        assertEquals(1, resultado.diagnosticos().size());
        assertTrue(
                resultado.diagnosticos().get(0).mensaje()
                        .contains("operandos escalares")
        );
        }

        @Test
        void detectaIncrementoSobreLiteral() {

        ExpresionUnaria incremento = new ExpresionUnaria(
                "++",
                new ExpresionLiteral("10", "ENTERO", 3, 5),
                false,
                3,
                3
        );

        DeclaracionFuncion funcion = crearFuncion(
                "main",
                List.of(),
                List.of(new SentenciaExpresion(incremento, 3, 3))
        );

        ResultadoSemantico resultado = analizar(funcion);

        assertEquals(1, resultado.diagnosticos().size());
        assertTrue(
                resultado.diagnosticos().get(0).mensaje()
                        .contains("expresion modificable")
        );
        }

        @Test
        void detectaDesreferenciacionDeTipoNoPuntero() {

        ExpresionUnaria desreferencia = new ExpresionUnaria(
                "*",
                new ExpresionLiteral("10", "ENTERO", 3, 6),
                false,
                3,
                5
        );

        DeclaracionFuncion funcion = crearFuncion(
                "main",
                List.of(),
                List.of(new SentenciaExpresion(desreferencia, 3, 5))
        );

        ResultadoSemantico resultado = analizar(funcion);

        assertEquals(1, resultado.diagnosticos().size());
        assertTrue(
                resultado.diagnosticos().get(0).mensaje()
                        .contains("tipo puntero")
        );
        }

        @Test
        void detectaAsignacionAUnLiteral() {

        ExpresionAsignacion asignacion = new ExpresionAsignacion(
                "=",
                new ExpresionLiteral("10", "ENTERO", 3, 5),
                new ExpresionLiteral("20", "ENTERO", 3, 10),
                3,
                8
        );

        DeclaracionFuncion funcion = crearFuncion(
                "main",
                List.of(),
                List.of(new SentenciaExpresion(asignacion, 3, 5))
        );

        ResultadoSemantico resultado = analizar(funcion);

        assertEquals(1, resultado.diagnosticos().size());
        assertTrue(
                resultado.diagnosticos().get(0).mensaje()
                        .contains("destino de la asignacion")
        );
        }

        @Test
        void detectaInicializadorDeTipoIncompatible() {

        DeclaracionVariable variable = new DeclaracionVariable(
                INT,
                "edad",
                List.of(),
                new ExpresionLiteral("\"veinte\"", "CADENA", 2, 16),
                2,
                9
        );

        DeclaracionFuncion funcion = crearFuncion(
                "main",
                List.of(),
                List.of(variable)
        );

        ResultadoSemantico resultado = analizar(funcion);

        assertEquals(1, resultado.diagnosticos().size());

        assertTrue(
                resultado.diagnosticos().get(0).mensaje()
                        .contains("Inicializacion incompatible")
        );
        }

        @Test
        void permiteInicializadorNumericoCompatible() {

        DeclaracionVariable variable = new DeclaracionVariable(
                INT,
                "resultado",
                List.of(),
                new ExpresionLiteral("8.5", "FLOTANTE", 2, 20),
                2,
                9
        );

        DeclaracionFuncion funcion = crearFuncion(
                "main",
                List.of(),
                List.of(variable)
        );

        ResultadoSemantico resultado = analizar(funcion);

        assertTrue(resultado.diagnosticos().isEmpty());
        }

        @Test
        void detectaCondicionNoEscalarEnIf() {

        EspecificacionTipo tipoStruct =
                new EspecificacionTipo("struct Punto", 0, false, false);

        DeclaracionVariable punto = new DeclaracionVariable(
                tipoStruct, "punto", List.of(), null, 2, 9
        );

        SentenciaIf sentenciaIf = new SentenciaIf(
                new ExpresionIdentificador("punto", 3, 8),
                new SentenciaBloque(List.of(), 3, 15),
                null,
                3,
                5
        );

        DeclaracionFuncion funcion = crearFuncion(
                "main",
                List.of(),
                List.of(punto, sentenciaIf)
        );

        ResultadoSemantico resultado = analizar(funcion);

        assertEquals(1, resultado.diagnosticos().size());

        assertTrue(
                resultado.diagnosticos().get(0).mensaje()
                        .contains("La condicion de 'if'")
        );
        }

        @Test
        void permiteCondicionNumericaEnWhile() {

        DeclaracionVariable activo = new DeclaracionVariable(
                INT, "activo", List.of(), null, 2, 9
        );

        SentenciaWhile ciclo = new SentenciaWhile(
                new ExpresionIdentificador("activo", 3, 12),
                new SentenciaBloque(List.of(), 3, 20),
                3,
                5
        );

        DeclaracionFuncion funcion = crearFuncion(
                "main",
                List.of(),
                List.of(activo, ciclo)
        );

        ResultadoSemantico resultado = analizar(funcion);

        assertTrue(resultado.diagnosticos().isEmpty());
        }

        @Test
        void detectaCondicionNoEscalarEnFor() {

        EspecificacionTipo tipoStruct =
                new EspecificacionTipo("struct Punto", 0, false, false);

        DeclaracionVariable punto = new DeclaracionVariable(
                tipoStruct, "punto", List.of(), null, 2, 9
        );

        SentenciaFor ciclo = new SentenciaFor(
                null,
                new ExpresionIdentificador("punto", 3, 10),
                null,
                new SentenciaBloque(List.of(), 3, 20),
                3,
                5
        );

        DeclaracionFuncion funcion = crearFuncion(
                "main",
                List.of(),
                List.of(punto, ciclo)
        );

        ResultadoSemantico resultado = analizar(funcion);

        assertEquals(1, resultado.diagnosticos().size());

        assertTrue(
                resultado.diagnosticos().get(0).mensaje()
                        .contains("La condicion de 'for'")
        );
        }
        @Test
        void detectaAsignacionEntreArreglosCompletos() {

        DeclaracionVariable arregloA = new DeclaracionVariable(
                INT,
                "a",
                List.of(new ExpresionLiteral("3", "ENTERO", 2, 10)),
                null,
                2,
                9
        );

        DeclaracionVariable arregloB = new DeclaracionVariable(
                INT,
                "b",
                List.of(new ExpresionLiteral("3", "ENTERO", 2, 20)),
                null,
                2,
                19
        );

        ExpresionAsignacion asignacion = new ExpresionAsignacion(
                "=",
                new ExpresionIdentificador("a", 3, 5),
                new ExpresionIdentificador("b", 3, 9),
                3,
                7
        );

        DeclaracionFuncion funcion = crearFuncion(
                "main",
                List.of(),
                List.of(
                        arregloA,
                        arregloB,
                        new SentenciaExpresion(asignacion, 3, 5)
                )
        );

        ResultadoSemantico resultado = analizar(funcion);

        assertEquals(1, resultado.diagnosticos().size());

        assertTrue(
                resultado.diagnosticos().get(0).mensaje()
                        .contains("No se puede asignar al identificador")
        );
        }

        @Test
        void permiteInicializadorDeArregloConTiposCompatibles() {

        DeclaracionVariable arreglo = new DeclaracionVariable(
                INT,
                "numeros",
                List.of(new ExpresionLiteral("3", "ENTERO", 2, 10)),
                new ExpresionListaInicializacion(
                        List.of(
                                new ExpresionLiteral("1", "ENTERO", 2, 15),
                                new ExpresionLiteral("2", "ENTERO", 2, 18),
                                new ExpresionLiteral("3", "ENTERO", 2, 21)
                        ),
                        2,
                        14
                ),
                2,
                9
        );

        DeclaracionFuncion funcion = crearFuncion(
                "main",
                List.of(),
                List.of(arreglo)
        );

        ResultadoSemantico resultado = analizar(funcion);

        assertTrue(resultado.diagnosticos().isEmpty());

        assertTrue(
                resultado.tablaSimbolos().stream().anyMatch(simbolo ->
                        "numeros".equals(simbolo.nombre())
                                && simbolo.categoria() == CategoriaSimbolo.ARREGLO
                                && simbolo.inicializada()
                ),
                "El arreglo debe aparecer en la tabla de símbolos como inicializado"
        );
        }

        @Test
        void detectaTiposIncompatiblesEnInicializadorDeArreglo() {

        DeclaracionVariable arreglo = new DeclaracionVariable(
                INT,
                "numeros",
                List.of(new ExpresionLiteral("3", "ENTERO", 2, 10)),
                new ExpresionListaInicializacion(
                        List.of(
                                new ExpresionLiteral("1", "ENTERO", 2, 15),
                                new ExpresionLiteral("\"dos\"", "CADENA", 2, 18),
                                new ExpresionLiteral("3", "ENTERO", 2, 25)
                        ),
                        2,
                        14
                ),
                2,
                9
        );

        DeclaracionFuncion funcion = crearFuncion(
                "main",
                List.of(),
                List.of(arreglo)
        );

        ResultadoSemantico resultado = analizar(funcion);

        assertEquals(1, resultado.diagnosticos().size());

        assertTrue(
                resultado.diagnosticos().get(0).mensaje()
                        .contains("Inicializacion incompatible para el arreglo")
        );
        }

        @Test
        void detectaInicializadorEscalarEnArreglo() {

        DeclaracionVariable arreglo = new DeclaracionVariable(
                INT,
                "numeros",
                List.of(new ExpresionLiteral("3", "ENTERO", 2, 10)),
                new ExpresionLiteral("5", "ENTERO", 2, 15),
                2,
                9
        );

        DeclaracionFuncion funcion = crearFuncion(
                "main",
                List.of(),
                List.of(arreglo)
        );

        ResultadoSemantico resultado = analizar(funcion);

        assertEquals(1, resultado.diagnosticos().size());

        assertTrue(
                resultado.diagnosticos().get(0).mensaje()
                        .contains("requiere una lista de inicializacion")
        );
        }

        @Test
        void permiteInicializadorDeCadenaEnArregloChar() {

        EspecificacionTipo CHAR =
                new EspecificacionTipo("char", 0, false, false);

        DeclaracionVariable texto = new DeclaracionVariable(
                CHAR,
                "texto",
                List.of(new ExpresionLiteral("10", "ENTERO", 2, 15)),
                new ExpresionLiteral("\"Hola\"", "CADENA", 2, 20),
                2,
                9
        );

        DeclaracionFuncion funcion = crearFuncion(
                "main",
                List.of(),
                List.of(texto)
        );

        ResultadoSemantico resultado = analizar(funcion);

        assertTrue(resultado.diagnosticos().isEmpty());
        }

        @Test
        void detectaIdentificadorNoDeclaradoEnInicializadorDeArreglo() {

        DeclaracionVariable arreglo = new DeclaracionVariable(
                INT,
                "numeros",
                List.of(new ExpresionLiteral("3", "ENTERO", 2, 10)),
                new ExpresionListaInicializacion(
                        List.of(
                                new ExpresionLiteral("1", "ENTERO", 2, 15),
                                new ExpresionIdentificador("x", 2, 18),
                                new ExpresionLiteral("3", "ENTERO", 2, 21)
                        ),
                        2,
                        14
                ),
                2,
                9
        );

        DeclaracionFuncion funcion = crearFuncion(
                "main",
                List.of(),
                List.of(arreglo)
        );

        ResultadoSemantico resultado = analizar(funcion);

        assertEquals(1, resultado.diagnosticos().size());

        assertTrue(
                resultado.diagnosticos().get(0).mensaje()
                        .contains("Identificador 'x' no declarado")
        );
        }

        @Test
        void permiteOcultarVariableDelForEnSuBloqueInterno() {

        DeclaracionVariable variableFor = new DeclaracionVariable(
                INT,
                "i",
                List.of(),
                new ExpresionLiteral("0", "ENTERO", 2, 14),
                2,
                10
        );

        DeclaracionVariable variableInterna = new DeclaracionVariable(
                INT,
                "i",
                List.of(),
                null,
                3,
                13
        );

        SentenciaFor ciclo = new SentenciaFor(
                variableFor,
                null,
                null,
                new SentenciaBloque(
                        List.of(variableInterna),
                        3,
                        9
                ),
                2,
                5
        );

        DeclaracionFuncion funcion = crearFuncion(
                "main",
                List.of(),
                List.of(ciclo)
        );

        ResultadoSemantico resultado = analizar(funcion);

        assertTrue(
                resultado.diagnosticos().isEmpty(),
                "No debe existir redeclaración entre ámbitos distintos: "
                        + resultado.diagnosticos()
        );

        var variables = resultado.tablaSimbolos()
                .stream()
                .filter(simbolo -> "i".equals(simbolo.nombre()))
                .toList();

        assertEquals(2, variables.size());

        assertEquals("main > for#1", variables.get(0).ambito());

        assertEquals(
                "main > for#1 > forBody#1",
                variables.get(1).ambito()
        );
        }

        @Test
        void detectaVariableDelForFueraDelCiclo() {

        DeclaracionVariable variableFor = new DeclaracionVariable(
                INT,
                "i",
                List.of(),
                new ExpresionLiteral("0", "ENTERO", 2, 14),
                2,
                10
        );

        SentenciaFor ciclo = new SentenciaFor(
                variableFor,
                null,
                null,
                new SentenciaBloque(List.of(), 2, 20),
                2,
                5
        );

        SentenciaExpresion usoPosterior = new SentenciaExpresion(
                new ExpresionIdentificador("i", 4, 5),
                4,
                5
        );

        DeclaracionFuncion funcion = crearFuncion(
                "main",
                List.of(),
                List.of(ciclo, usoPosterior)
        );

        ResultadoSemantico resultado = analizar(funcion);

        assertEquals(1, resultado.diagnosticos().size());

        assertTrue(
                resultado.diagnosticos().get(0).mensaje()
                        .contains("Identificador 'i' no declarado")
        );
        }

        @Test
        void detectaVariableDelCuerpoForFueraDelCiclo() {

        DeclaracionVariable temporal = new DeclaracionVariable(
                INT,
                "temporal",
                List.of(),
                null,
                3,
                13
        );

        SentenciaFor ciclo = new SentenciaFor(
                null,
                null,
                null,
                new SentenciaBloque(
                        List.of(temporal),
                        3,
                        9
                ),
                2,
                5
        );

        SentenciaExpresion usoPosterior = new SentenciaExpresion(
                new ExpresionIdentificador("temporal", 5, 5),
                5,
                5
        );

        DeclaracionFuncion funcion = crearFuncion(
                "main",
                List.of(),
                List.of(ciclo, usoPosterior)
        );

        ResultadoSemantico resultado = analizar(funcion);

        assertEquals(1, resultado.diagnosticos().size());

        assertTrue(
                resultado.diagnosticos().get(0).mensaje()
                        .contains("Identificador 'temporal' no declarado")
        );
        }
}