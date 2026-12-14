/*package com.compilador.c.parser;

import com.compilador.c.parser.ast.NodoExpresion;

public interface AnalizadorExpresiones {
    NodoExpresion analizarExpresion();
    NodoExpresion analizarExpresionAsignacion();
}*/

package com.compilador.c.parser;

import com.compilador.c.model.TipoToken;
import com.compilador.c.model.Token;
import com.compilador.c.parser.ast.*;
import com.compilador.c.parser.core.AnalizadorTipos;
import com.compilador.c.parser.core.FlujoTokens;

import java.util.ArrayList;
import java.util.List;

public class AnalizadorExpresiones {

    private final FlujoTokens flujo;
    private final AnalizadorTipos analizadorTipos;

    public AnalizadorExpresiones(FlujoTokens flujo, AnalizadorTipos analizadorTipos) {
        this.flujo = flujo;
        this.analizadorTipos = analizadorTipos;
    }

    public NodoExpresion analizarExpresion() {
        return analizarAsignacion();
    }

    // No consume ',' para respetar listas de argumentos como f(a, b)
    public NodoExpresion analizarExpresionAsignacion() {
        return analizarAsignacion();
    }

/*********************************************************************/
    //  OPERADORES DE ASIGNACION (=, +=, -=, *=, /=, %=) -> asociativa a la derecha
   
    private NodoExpresion analizarAsignacion() {
        NodoExpresion izquierda = analizarOLogico();

        Token actual = flujo.verActual();
        if (flujo.coincide(
                TipoToken.ASIGNACION,
                TipoToken.SUMA_ASIGNACION,
                TipoToken.RESTA_ASIGNACION,
                TipoToken.MULT_ASIGNACION,
                TipoToken.DIV_ASIGNACION,
                TipoToken.MOD_ASIGNACION
        )) {
            NodoExpresion derecha = analizarAsignacion();
            return new ExpresionAsignacion(
                    actual.lexema(),
                    izquierda,
                    derecha,
                    actual.linea(),
                    actual.columna()
            );
        }

        return izquierda;
    }
/*********************************************************************/

/*********************************************************************/
    //  OPERADORES LOGICOS

    // OR (||) -> izquierda a derecha
    private NodoExpresion analizarOLogico() {
        NodoExpresion expr = analizarYLogico();
        while (flujo.esTipo(TipoToken.O_LOGICO)) {
            Token op = flujo.avanzar();
            NodoExpresion derecha = analizarYLogico();
            expr = crearExpresionBinaria(op, expr, derecha);
        }
        return expr;
    }

    // AND (&&) -> izquierda a derecha
    private NodoExpresion analizarYLogico() {
        NodoExpresion expr = analizarIgualdad();
        while (flujo.esTipo(TipoToken.Y_LOGICO)) {
            Token op = flujo.avanzar();
            NodoExpresion derecha = analizarIgualdad();
            expr = crearExpresionBinaria(op, expr, derecha);
        }
        return expr;
    }

/*********************************************************************/
   
/*********************************************************************/
    //  OPERADORES RELACIONALES
    
    // (==, !=)
    private NodoExpresion analizarIgualdad() {
        NodoExpresion expr = analizarRelacional();
        while (flujo.esTipo(TipoToken.IGUAL) || flujo.esTipo(TipoToken.DIFERENTE)) {
            Token op = flujo.avanzar();
            NodoExpresion derecha = analizarRelacional();
            expr = crearExpresionBinaria(op, expr, derecha);
        }
        return expr;
    }

    // (<, <=, >, >=)
    private NodoExpresion analizarRelacional() {
        NodoExpresion expr = analizarAditiva();
        while (flujo.esTipo(TipoToken.MENOR)
                || flujo.esTipo(TipoToken.MENOR_IGUAL)
                || flujo.esTipo(TipoToken.MAYOR)
                || flujo.esTipo(TipoToken.MAYOR_IGUAL)) {
            Token op = flujo.avanzar();
            NodoExpresion derecha = analizarAditiva();
            expr = crearExpresionBinaria(op, expr, derecha);
        }
        return expr;
    }

/*********************************************************************/
    //OPERADORES ARITMETICOS
    // (+, -)
    private NodoExpresion analizarAditiva() {
        NodoExpresion expr = analizarMultiplicativa();
        while (flujo.esTipo(TipoToken.SUMA) || flujo.esTipo(TipoToken.RESTA)) {
            Token op = flujo.avanzar();
            NodoExpresion derecha = analizarMultiplicativa();
            expr = crearExpresionBinaria(op, expr, derecha);
        }
        return expr;
    }

    // (*, /, %)
    private NodoExpresion analizarMultiplicativa() {
        NodoExpresion expr = analizarUnaria();
        while (flujo.esTipo(TipoToken.ASTERISCO)
                || flujo.esTipo(TipoToken.DIVISION)
                || flujo.esTipo(TipoToken.MODULO)) {
            Token op = flujo.avanzar();
            NodoExpresion derecha = analizarUnaria();
            expr = crearExpresionBinaria(op, expr, derecha);
        }
        return expr;
    }

    // (-, +, !, ++, --, *, &)
    private NodoExpresion analizarUnaria() {
        if (flujo.esTipo(TipoToken.RESTA)
                || flujo.esTipo(TipoToken.SUMA)
                || flujo.esTipo(TipoToken.NEGACION)
                || flujo.esTipo(TipoToken.INCREMENTO)
                || flujo.esTipo(TipoToken.DECREMENTO)
                || flujo.esTipo(TipoToken.ASTERISCO)
                || flujo.esTipo(TipoToken.AMPERSAND)) {
            Token op = flujo.avanzar();
            NodoExpresion operando = analizarUnaria();
            return new ExpresionUnaria(op.lexema(), operando, false, op.linea(), op.columna());
        }

        return analizarPostfija();
    }

    // llamadas f(a, b) y ++/-- 
    private NodoExpresion analizarPostfija() {
        NodoExpresion expr = analizarPrimaria();

        while (true) {
            if (flujo.esTipo(TipoToken.PAREN_IZQ)) {
                Token paren = flujo.avanzar();
                List<NodoExpresion> argumentos = new ArrayList<>();

                if (!flujo.esTipo(TipoToken.PAREN_DER)) {
                    do {
                        argumentos.add(analizarExpresionAsignacion());
                    } while (flujo.coincide(TipoToken.COMA));
                }

                flujo.esperar(TipoToken.PAREN_DER, "Se esperaba ')' al cerrar la llamada a función");
                expr = new ExpresionLlamada(expr, argumentos, paren.linea(), paren.columna());
            } else if (flujo.esTipo(TipoToken.INCREMENTO) || flujo.esTipo(TipoToken.DECREMENTO)) {
                Token op = flujo.avanzar();
                expr = new ExpresionUnaria(op.lexema(), expr, true, op.linea(), op.columna());
            } else {
                break;
            }
        }

        return expr;
    }

    private NodoExpresion crearExpresionBinaria(
            Token operador,
            NodoExpresion izquierda,
            NodoExpresion derecha) {

        if (izquierda instanceof ExpresionError) {
            return izquierda;
        }

        if (derecha instanceof ExpresionError) {
            return derecha;
        }

        return new ExpresionBinaria(
                operador.lexema(),
                izquierda,
                derecha,
                operador.linea(),
                operador.columna()
        );
    }
    // literales, identificadores, parentesis
    private NodoExpresion analizarPrimaria() {
        Token actual = flujo.verActual();

        if (flujo.esTipo(TipoToken.LITERAL_ENTERO)) {
            flujo.avanzar();
            return new ExpresionLiteral(actual.lexema(), "ENTERO", actual.linea(), actual.columna());
        }
        if (flujo.esTipo(TipoToken.LITERAL_FLOTANTE)) {
            flujo.avanzar();
            return new ExpresionLiteral(actual.lexema(), "FLOTANTE", actual.linea(), actual.columna());
        }
        if (flujo.esTipo(TipoToken.LITERAL_CARACTER)) {
            flujo.avanzar();
            return new ExpresionLiteral(actual.lexema(), "CARACTER", actual.linea(), actual.columna());
        }
        if (flujo.esTipo(TipoToken.LITERAL_CADENA)) {
            flujo.avanzar();
            return new ExpresionLiteral(actual.lexema(), "CADENA", actual.linea(), actual.columna());
        }
        if (flujo.esTipo(TipoToken.IDENTIFICADOR)) {
            flujo.avanzar();
            return new ExpresionIdentificador(actual.lexema(), actual.linea(), actual.columna());
        }
        if (flujo.esTipo(TipoToken.PAREN_IZQ)) {
            flujo.avanzar();
            NodoExpresion interna = analizarExpresion();
            flujo.esperar(TipoToken.PAREN_DER, "Se esperaba ')' después de la expresión");
            return interna;
        }

        flujo.reportarError(actual, "Expresión inválida o inesperada cerca de '" + actual.lexema() + "'");
        return new ExpresionError(actual.lexema(), actual.linea(), actual.columna());
    }
}
