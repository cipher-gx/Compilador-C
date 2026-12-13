package com.compilador.c.parser;

import com.compilador.c.lexer.ResultadoLexico;
import com.compilador.c.lexer.ServicioLexico;
import com.compilador.c.model.Fase;
import com.compilador.c.model.NodoAstJson;
import com.compilador.c.model.TipoToken;
import com.compilador.c.model.Token;
import com.compilador.c.parser.ast.*;
import com.compilador.c.parser.core.FlujoTokens;
import com.compilador.c.parser.core.FlujoTokensLista;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AnalizadorExpresionesTest {

    private final ServicioLexico servicioLexico = new ServicioLexico();

    private NodoExpresion parsearExpresion(String codigoExpr, List<com.compilador.c.model.Diagnostico> salidaDiagnosticos) {
        ResultadoLexico lexico = servicioLexico.analizar(codigoExpr);
        FlujoTokens flujo = new FlujoTokensLista(lexico.tokens());
        AnalizadorExpresiones parser = new AnalizadorExpresiones(flujo, null);
        NodoExpresion raiz = parser.analizarExpresion();
        salidaDiagnosticos.addAll(flujo.obtenerDiagnosticos());
        return raiz;
    }

    @Test
    void respetaPrecedenciaYAsociatividadIzquierda() {
        var diag = new java.util.ArrayList<com.compilador.c.model.Diagnostico>();
        NodoExpresion raiz = parsearExpresion("1 + 2 * 3 - 4", diag);

        assertTrue(diag.isEmpty(), "No debería haber errores: " + diag);
        ExpresionBinaria resta = assertInstanceOf(ExpresionBinaria.class, raiz);
        assertEquals("-", resta.operador());

        ExpresionBinaria suma = assertInstanceOf(ExpresionBinaria.class, resta.izquierda());
        assertEquals("+", suma.operador());
        assertInstanceOf(ExpresionBinaria.class, suma.derecha());
        assertEquals("*", ((ExpresionBinaria) suma.derecha()).operador());
    }

    @Test
    void respetaAsociatividadDerechaEnAsignacion() {
        var diag = new java.util.ArrayList<com.compilador.c.model.Diagnostico>();
        NodoExpresion raiz = parsearExpresion("a = b = 5", diag);

        assertTrue(diag.isEmpty());
        ExpresionAsignacion asign1 = assertInstanceOf(ExpresionAsignacion.class, raiz);
        assertEquals("=", asign1.operador());
        ExpresionAsignacion asign2 = assertInstanceOf(ExpresionAsignacion.class, asign1.valor());
        assertEquals("=", asign2.operador());
    }

    @Test
    void analizaLlamadaConMultiplesArgumentosYNoConsumePuntoYComa() {
        ResultadoLexico lexico = servicioLexico.analizar("calcular(x + 1, y);");
        FlujoTokens flujo = new FlujoTokensLista(lexico.tokens());
        AnalizadorExpresiones parser = new AnalizadorExpresiones(flujo, null);

        NodoExpresion expr = parser.analizarExpresion();

        ExpresionLlamada llamada = assertInstanceOf(ExpresionLlamada.class, expr);
        assertEquals(2, llamada.argumentos().size());
        assertEquals(TipoToken.PUNTO_Y_COMA, flujo.verActual().tipo());
        assertTrue(flujo.obtenerDiagnosticos().isEmpty());

        NodoAstJson json = llamada.aNodoJson();
        assertEquals("ExpresionLlamada", json.tipoNodo());
        assertEquals(3, json.hijos().size());
    }

    @Test
    void reportaErrorSintacticoSinDevolverNull() {
        var diag = new java.util.ArrayList<com.compilador.c.model.Diagnostico>();
        NodoExpresion raiz = parsearExpresion("5 + ;", diag);

        assertNotNull(raiz);
        assertInstanceOf(ExpresionError.class, raiz);
        assertFalse(diag.isEmpty());
        assertEquals(Fase.SINTACTICO, diag.getFirst().fase());
    }
}
