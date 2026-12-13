package com.compilador.c.parser.core;

import com.compilador.c.model.TipoToken;
import com.compilador.c.model.Token;

public class AnalizadorTiposC implements AnalizadorTipos {

    @Override
    public boolean iniciaTipo(FlujoTokens flujo) {
        return switch (flujo.verActual().tipo()) {
            case PR_INT, PR_FLOAT, PR_DOUBLE, PR_CHAR, PR_VOID,
                 PR_SHORT, PR_LONG, PR_UNSIGNED, PR_SIGNED,
                 PR_CONST, PR_STRUCT -> true;
            default -> false;
        };
    }

    @Override
    public EspecificacionTipo analizarTipo(FlujoTokens flujo) {
        boolean esConst = false;
        boolean esUnsigned = false;
        boolean tieneModificadorSigno = false;

        // 1. Leer calificadores iniciales (const, unsigned, signed)
        while (true) {
            if (flujo.coincide(TipoToken.PR_CONST)) {
                esConst = true;
            } else if (flujo.coincide(TipoToken.PR_UNSIGNED)) {
                esUnsigned = true;
                tieneModificadorSigno = true;
            } else if (flujo.coincide(TipoToken.PR_SIGNED)) {
                tieneModificadorSigno = true;
            } else {
                break;
            }
        }

        // 2. Leer el tipo base
        String tipoBase;
        if (flujo.coincide(TipoToken.PR_STRUCT)) {
            Token nombreStruct = flujo.esperar(TipoToken.IDENTIFICADOR, "Se esperaba el nombre del struct");
            tipoBase = "struct " + nombreStruct.lexema();
        } else if (flujo.coincide(TipoToken.PR_SHORT)) {
            flujo.coincide(TipoToken.PR_INT); // "short" o "short int"
            tipoBase = "short";
        } else if (flujo.coincide(TipoToken.PR_LONG)) {
            if (flujo.coincide(TipoToken.PR_LONG)) {
                flujo.coincide(TipoToken.PR_INT); // "long long" o "long long int"
                tipoBase = "long long";
            } else if (flujo.coincide(TipoToken.PR_DOUBLE)) {
                tipoBase = "long double";
            } else {
                flujo.coincide(TipoToken.PR_INT); // "long" o "long int"
                tipoBase = "long";
            }
        } else if (flujo.esTipo(TipoToken.PR_INT)
                || flujo.esTipo(TipoToken.PR_FLOAT)
                || flujo.esTipo(TipoToken.PR_DOUBLE)
                || flujo.esTipo(TipoToken.PR_CHAR)
                || flujo.esTipo(TipoToken.PR_VOID)) {
            tipoBase = flujo.avanzar().lexema();
        } else if (tieneModificadorSigno || esConst) {
            // En C, "unsigned x;" equivale a "unsigned int x;"
            tipoBase = "int";
        } else {
            flujo.reportarError(flujo.verActual(), "Se esperaba un tipo de dato");
            tipoBase = "desconocido";
        }

        // 3. Calificador const opcional después del tipo (ej. int const *p)
        if (flujo.coincide(TipoToken.PR_CONST)) {
            esConst = true;
        }

        // 4. Contar asteriscos de puntero (*, **, ...)
        int nivelPuntero = 0;
        while (flujo.coincide(TipoToken.ASTERISCO)) {
            nivelPuntero++;
            flujo.coincide(TipoToken.PR_CONST); // soporta char * const p
        }

        return new EspecificacionTipo(tipoBase, nivelPuntero, esConst, esUnsigned);
    }
}