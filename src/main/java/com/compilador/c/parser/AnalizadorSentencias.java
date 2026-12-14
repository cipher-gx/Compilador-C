package com.compilador.c.parser;

import com.compilador.c.model.TipoToken;
import com.compilador.c.model.Token;
import com.compilador.c.parser.ast.*;
import com.compilador.c.parser.core.AnalizadorTipos;
import com.compilador.c.parser.core.EspecificacionTipo;
import com.compilador.c.parser.core.FlujoTokens;
import java.util.ArrayList;
import java.util.List;

public class AnalizadorSentencias {

    private final FlujoTokens flujo;
    private final AnalizadorTipos analizadorTipos;
    private final AnalizadorExpresiones analizadorExpresiones;

    public AnalizadorSentencias(
            FlujoTokens flujo,
            AnalizadorTipos analizadorTipos,
            AnalizadorExpresiones analizadorExpresiones
    ) {
        this.flujo = flujo;
        this.analizadorTipos = analizadorTipos;
        this.analizadorExpresiones = analizadorExpresiones;
    }

    /**
     * Punto de entrada principal: analiza todas las declaraciones globales
     * del archivo hasta FIN_ARCHIVO y construye la raíz UnidadTraduccion.
     */
    public ResultadoSintactico analizarPrograma() {
        Token inicio = flujo.verActual();
        List<NodoDeclaracion> declaraciones = new ArrayList<>();

        while (!flujo.esFin()) {
            Token antes = flujo.verActual();
            analizarDeclaracionGlobal(declaraciones);

            // Red de seguridad: evita cualquier bucle infinito ante errores severos
            if (!flujo.esFin() && flujo.verActual() == antes) {
                flujo.sincronizar();
            }
        }

        UnidadTraduccion raiz = new UnidadTraduccion(declaraciones, inicio.linea(), inicio.columna());
        return new ResultadoSintactico(raiz, List.copyOf(flujo.obtenerDiagnosticos()));
    }

    private void analizarDeclaracionGlobal(List<NodoDeclaracion> declaraciones) {
        if (flujo.coincide(TipoToken.PUNTO_Y_COMA)) {
            return;
        }

        // Declaración de struct: struct Nombre { ... };
        if (flujo.esTipo(TipoToken.PR_STRUCT)
                && flujo.verAdelante(1).tipo() == TipoToken.IDENTIFICADOR
                && flujo.verAdelante(2).tipo() == TipoToken.LLAVE_IZQ) {
            declaraciones.add(analizarDeclaracionStruct());
            return;
        }

        // Soporte tolerante para typedef simple (ej. typedef int entero;)
        if (flujo.coincide(TipoToken.PR_TYPEDEF)) {
            while (!flujo.esFin() && !flujo.esTipo(TipoToken.PUNTO_Y_COMA)) {
                flujo.avanzar();
            }
            flujo.esperar(TipoToken.PUNTO_Y_COMA, "Se esperaba ';' al final de typedef");
            return;
        }

        // Función, prototipo o variable global
        if (analizadorTipos.iniciaTipo(flujo)) {
            Token inicio = flujo.verActual();
            EspecificacionTipo tipo = analizadorTipos.analizarTipo(flujo);

            if (!flujo.esTipo(TipoToken.IDENTIFICADOR)) {
                Token err = flujo.esperar(TipoToken.IDENTIFICADOR, "Se esperaba un identificador en la declaración");
                declaraciones.add(new SentenciaError("Se esperaba un identificador en la declaración", err.linea(), err.columna()));
                flujo.sincronizar();
                return;
            }
            Token nombre = flujo.avanzar();

            if (flujo.esTipo(TipoToken.PAREN_IZQ)) {
                declaraciones.add(analizarFuncion(tipo, nombre, inicio));
            } else {
                declaraciones.addAll(analizarRestoDeclaracionVariable(tipo, nombre, inicio));
            }
            return;
        }

        Token inesperado = flujo.verActual();
        String msg = "Se esperaba una declaración global, se encontró '" + inesperado.lexema() + "'";
        flujo.reportarError(inesperado, msg);
        declaraciones.add(new SentenciaError(msg, inesperado.linea(), inesperado.columna()));
        flujo.sincronizar();
    }

    private DeclaracionStruct analizarDeclaracionStruct() {
        Token inicio = flujo.esperar(TipoToken.PR_STRUCT, "Se esperaba 'struct'");
        Token nombre = flujo.esperar(TipoToken.IDENTIFICADOR, "Se esperaba el nombre del struct");
        flujo.esperar(TipoToken.LLAVE_IZQ, "Se esperaba '{' en la declaración de struct");

        List<DeclaracionVariable> campos = new ArrayList<>();
        while (!flujo.esTipo(TipoToken.LLAVE_DER) && !flujo.esFin()) {
            Token antes = flujo.verActual();
            if (flujo.coincide(TipoToken.PUNTO_Y_COMA)) {
                continue;
            }
            if (analizadorTipos.iniciaTipo(flujo)) {
                campos.addAll(analizarDeclaracionVariableLocal());
            } else {
                flujo.reportarError(flujo.verActual(), "Se esperaba la declaración de un campo dentro del struct");
                flujo.sincronizar();
            }
            if (!flujo.esFin() && flujo.verActual() == antes) {
                flujo.avanzar();
            }
        }

        flujo.esperar(TipoToken.LLAVE_DER, "Se esperaba '}' al cerrar el struct");
        flujo.esperar(TipoToken.PUNTO_Y_COMA, "Se esperaba ';' después de la declaración de struct");
        return new DeclaracionStruct(nombre.lexema(), campos, inicio.linea(), inicio.columna());
    }

    private DeclaracionFuncion analizarFuncion(EspecificacionTipo tipoRetorno, Token nombre, Token inicio) {
        flujo.esperar(TipoToken.PAREN_IZQ, "Se esperaba '(' en la declaración de función");
        List<DeclaracionParametro> parametros = new ArrayList<>();

        // Caso especial en C: int main(void) -> 0 parámetros
        if (flujo.esTipo(TipoToken.PR_VOID) && flujo.verAdelante(1).tipo() == TipoToken.PAREN_DER) {
            flujo.avanzar();
        } else if (!flujo.esTipo(TipoToken.PAREN_DER)) {
            do {
                Token inicioParam = flujo.verActual();
                if (!analizadorTipos.iniciaTipo(flujo)) {
                    flujo.reportarError(inicioParam, "Se esperaba un tipo de dato en el parámetro");
                    break;
                }
                EspecificacionTipo tipoParam = analizadorTipos.analizarTipo(flujo);
                String nombreParam = "";
                if (flujo.esTipo(TipoToken.IDENTIFICADOR)) {
                    nombreParam = flujo.avanzar().lexema();
                }

                boolean esArreglo = false;
                while (flujo.coincide(TipoToken.CORCHETE_IZQ)) {
                    esArreglo = true;
                    if (!flujo.esTipo(TipoToken.CORCHETE_DER)) {
                        analizadorExpresiones.analizarExpresion();
                    }
                    flujo.esperar(TipoToken.CORCHETE_DER, "Se esperaba ']' en el parámetro arreglo");
                }

                parametros.add(new DeclaracionParametro(
                        tipoParam,
                        nombreParam,
                        esArreglo,
                        inicioParam.linea(),
                        inicioParam.columna()
                ));
            } while (flujo.coincide(TipoToken.COMA));
        }

        flujo.esperar(TipoToken.PAREN_DER, "Se esperaba ')' después de los parámetros");

        // Prototipo de función: int suma(int a, int b);
        if (flujo.coincide(TipoToken.PUNTO_Y_COMA)) {
            return new DeclaracionFuncion(tipoRetorno, nombre.lexema(), parametros, null, inicio.linea(), inicio.columna());
        }

        // Definición de función con cuerpo: int suma(int a, int b) { ... }
        if (flujo.esTipo(TipoToken.LLAVE_IZQ)) {
            SentenciaBloque cuerpo = analizarBloque();
            return new DeclaracionFuncion(tipoRetorno, nombre.lexema(), parametros, cuerpo, inicio.linea(), inicio.columna());
        }

        flujo.reportarError(flujo.verActual(), "Se esperaba '{' o ';' después de la cabecera de la función '" + nombre.lexema() + "'");
        return new DeclaracionFuncion(tipoRetorno, nombre.lexema(), parametros, null, inicio.linea(), inicio.columna());
    }

    private List<DeclaracionVariable> analizarDeclaracionVariableLocal() {
        Token inicio = flujo.verActual();
        EspecificacionTipo tipo = analizadorTipos.analizarTipo(flujo);
        Token nombre = flujo.esperar(TipoToken.IDENTIFICADOR, "Se esperaba el nombre de la variable");
        return analizarRestoDeclaracionVariable(tipo, nombre, inicio);
    }

    private List<DeclaracionVariable> analizarRestoDeclaracionVariable(
            EspecificacionTipo tipoBase,
            Token primerNombre,
            Token inicio
    ) {
        List<DeclaracionVariable> variables = new ArrayList<>();

        List<NodoExpresion> dimensiones = leerDimensionesArreglo();
        NodoExpresion inicializador = leerInicializadorOpcional();
        variables.add(new DeclaracionVariable(
                tipoBase,
                primerNombre.lexema(),
                dimensiones,
                inicializador,
                inicio.linea(),
                inicio.columna()
        ));

        // Declaraciones múltiples en la misma línea: int a = 1, b = 2, *p;
        while (flujo.coincide(TipoToken.COMA)) {
            int punteros = 0;
            while (flujo.coincide(TipoToken.ASTERISCO)) {
                punteros++;
            }
            EspecificacionTipo tipoSiguiente = new EspecificacionTipo(
                    tipoBase.tipoBase(),
                    punteros,
                    tipoBase.esConst(),
                    tipoBase.esUnsigned()
            );
            Token nombreSiguiente = flujo.esperar(TipoToken.IDENTIFICADOR, "Se esperaba un identificador después de ','");
            List<NodoExpresion> dimsSiguiente = leerDimensionesArreglo();
            NodoExpresion initSiguiente = leerInicializadorOpcional();
            variables.add(new DeclaracionVariable(
                    tipoSiguiente,
                    nombreSiguiente.lexema(),
                    dimsSiguiente,
                    initSiguiente,
                    nombreSiguiente.linea(),
                    nombreSiguiente.columna()
            ));
        }

        flujo.esperar(TipoToken.PUNTO_Y_COMA, "Se esperaba ';' al final de la declaración de variable");
        return variables;
    }

    private List<NodoExpresion> leerDimensionesArreglo() {
        List<NodoExpresion> dimensiones = new ArrayList<>();
        while (flujo.coincide(TipoToken.CORCHETE_IZQ)) {
            if (!flujo.esTipo(TipoToken.CORCHETE_DER)) {
                dimensiones.add(analizadorExpresiones.analizarExpresion());
            } else {
                // Soporta int arr[] = {1, 2};
                dimensiones.add(null);
            }
            flujo.esperar(TipoToken.CORCHETE_DER, "Se esperaba ']' en la declaración de arreglo");
        }
        return dimensiones;
    }

    private NodoExpresion leerInicializadorOpcional() {
        if (!flujo.coincide(TipoToken.ASIGNACION)) {
            return null;
        }
        // Soporte para lista de inicialización de arreglos/structs: = {1, 2, 3}
        Token inicioLista = flujo.verActual();
        if (flujo.coincide(TipoToken.LLAVE_IZQ)) {
            List<NodoExpresion> elementos = new ArrayList<>();
            if (!flujo.esTipo(TipoToken.LLAVE_DER)) {
                do {
                    elementos.add(analizadorExpresiones.analizarExpresionAsignacion());
                } while (flujo.coincide(TipoToken.COMA) && !flujo.esTipo(TipoToken.LLAVE_DER));
            }
            flujo.esperar(TipoToken.LLAVE_DER, "Se esperaba '}' al cerrar la lista de inicialización");
            return new ExpresionListaInicializacion(
                    elementos,
                    inicioLista.linea(),
                    inicioLista.columna()
            );
        }
        // Usa analizarExpresionAsignacion() para NO tragarse la coma de "int a = 1, b = 2;"
        return analizadorExpresiones.analizarExpresionAsignacion();
    }

    public SentenciaBloque analizarBloque() {
        Token inicio = flujo.esperar(TipoToken.LLAVE_IZQ, "Se esperaba '{' para iniciar bloque");
        List<NodoSentencia> sentencias = new ArrayList<>();

        while (!flujo.esTipo(TipoToken.LLAVE_DER) && !flujo.esFin()) {
            Token antes = flujo.verActual();
            if (analizadorTipos.iniciaTipo(flujo)) {
                sentencias.addAll(analizarDeclaracionVariableLocal());
            } else {
                sentencias.add(analizarSentencia());
            }

            if (!flujo.esFin() && flujo.verActual() == antes) {
                flujo.sincronizar();
            }
        }

        flujo.esperar(TipoToken.LLAVE_DER, "Se esperaba '}' para cerrar bloque");
        return new SentenciaBloque(sentencias, inicio.linea(), inicio.columna());
    }

    public NodoSentencia analizarSentencia() {
        return switch (flujo.verActual().tipo()) {
            case LLAVE_IZQ -> analizarBloque();
            case PR_IF -> analizarIf();
            case PR_WHILE -> analizarWhile();
            case PR_DO -> analizarDoWhile();
            case PR_FOR -> analizarFor();
            case PR_SWITCH -> analizarSwitch();
            case PR_RETURN -> analizarReturn();
            case PR_BREAK -> analizarBreak();
            case PR_CONTINUE -> analizarContinue();
            case PUNTO_Y_COMA -> {
                Token t = flujo.avanzar();
                yield new SentenciaVacia(t.linea(), t.columna());
            }
            default -> {
                if (analizadorTipos.iniciaTipo(flujo)) {
                    Token inicio = flujo.verActual();
                    List<DeclaracionVariable> vars = analizarDeclaracionVariableLocal();
                    yield (vars.size() == 1)
                            ? vars.getFirst()
                            : new SentenciaBloque(new ArrayList<>(vars), inicio.linea(), inicio.columna());
                }
                yield analizarSentenciaExpresion();
            }
        };
    }

    private SentenciaIf analizarIf() {
        Token inicio = flujo.esperar(TipoToken.PR_IF, "Se esperaba 'if'");
        flujo.esperar(TipoToken.PAREN_IZQ, "Se esperaba '(' después de 'if'");
        NodoExpresion condicion = analizadorExpresiones.analizarExpresion();
        flujo.esperar(TipoToken.PAREN_DER, "Se esperaba ')' después de la condición de 'if'");

        NodoSentencia ramaThen = analizarSentencia();
        NodoSentencia ramaElse = null;
        if (flujo.coincide(TipoToken.PR_ELSE)) {
            ramaElse = analizarSentencia();
        }

        return new SentenciaIf(condicion, ramaThen, ramaElse, inicio.linea(), inicio.columna());
    }

    private SentenciaWhile analizarWhile() {
        Token inicio = flujo.esperar(TipoToken.PR_WHILE, "Se esperaba 'while'");
        flujo.esperar(TipoToken.PAREN_IZQ, "Se esperaba '(' después de 'while'");
        NodoExpresion condicion = analizadorExpresiones.analizarExpresion();
        flujo.esperar(TipoToken.PAREN_DER, "Se esperaba ')' después de la condición de 'while'");
        NodoSentencia cuerpo = analizarSentencia();

        return new SentenciaWhile(condicion, cuerpo, inicio.linea(), inicio.columna());
    }

    private SentenciaDoWhile analizarDoWhile() {
        Token inicio = flujo.esperar(TipoToken.PR_DO, "Se esperaba 'do'");
        NodoSentencia cuerpo = analizarSentencia();
        flujo.esperar(TipoToken.PR_WHILE, "Se esperaba 'while' después del bloque de 'do'");
        flujo.esperar(TipoToken.PAREN_IZQ, "Se esperaba '(' después de 'while'");
        NodoExpresion condicion = analizadorExpresiones.analizarExpresion();
        flujo.esperar(TipoToken.PAREN_DER, "Se esperaba ')' después de la condición de 'do-while'");
        flujo.esperar(TipoToken.PUNTO_Y_COMA, "Se esperaba ';' al final de 'do-while'");

        return new SentenciaDoWhile(cuerpo, condicion, inicio.linea(), inicio.columna());
    }

    private SentenciaFor analizarFor() {
        Token inicio = flujo.esperar(TipoToken.PR_FOR, "Se esperaba 'for'");
        flujo.esperar(TipoToken.PAREN_IZQ, "Se esperaba '(' después de 'for'");

        // 1. Inicialización (opcional: vacía, declaración local o expresión)
        NodoSentencia inicializacion = null;
        if (flujo.coincide(TipoToken.PUNTO_Y_COMA)) {
            // Sin inicialización, ';' ya consumido
        } else if (analizadorTipos.iniciaTipo(flujo)) {
            Token tInit = flujo.verActual();
            List<DeclaracionVariable> vars = analizarDeclaracionVariableLocal();
            // OJO: analizarDeclaracionVariableLocal() ya consumió el ';'
            inicializacion = (vars.size() == 1)
                    ? vars.getFirst()
                    : new SentenciaBloque(new ArrayList<>(vars), tInit.linea(), tInit.columna());
        } else {
            Token tInit = flujo.verActual();
            NodoExpresion exprInit = analizadorExpresiones.analizarExpresion();
            flujo.esperar(TipoToken.PUNTO_Y_COMA, "Se esperaba ';' después de la inicialización de 'for'");
            inicializacion = new SentenciaExpresion(exprInit, tInit.linea(), tInit.columna());
        }

        // 2. Condición (opcional)
        NodoExpresion condicion = null;
        if (!flujo.esTipo(TipoToken.PUNTO_Y_COMA)) {
            condicion = analizadorExpresiones.analizarExpresion();
        }
        flujo.esperar(TipoToken.PUNTO_Y_COMA, "Se esperaba ';' después de la condición de 'for'");

        // 3. Actualización (opcional)
        NodoExpresion actualizacion = null;
        if (!flujo.esTipo(TipoToken.PAREN_DER)) {
            actualizacion = analizadorExpresiones.analizarExpresion();
        }
        flujo.esperar(TipoToken.PAREN_DER, "Se esperaba ')' al cerrar la cabecera de 'for'");

        // 4. Cuerpo
        NodoSentencia cuerpo = analizarSentencia();
        return new SentenciaFor(inicializacion, condicion, actualizacion, cuerpo, inicio.linea(), inicio.columna());
    }

    private SentenciaSwitch analizarSwitch() {
        Token inicio = flujo.esperar(TipoToken.PR_SWITCH, "Se esperaba 'switch'");
        flujo.esperar(TipoToken.PAREN_IZQ, "Se esperaba '(' después de 'switch'");
        NodoExpresion expresion = analizadorExpresiones.analizarExpresion();
        flujo.esperar(TipoToken.PAREN_DER, "Se esperaba ')' después de la expresión de 'switch'");
        flujo.esperar(TipoToken.LLAVE_IZQ, "Se esperaba '{' para iniciar el cuerpo de 'switch'");

        List<ClausulaCase> casos = new ArrayList<>();
        while (!flujo.esTipo(TipoToken.LLAVE_DER) && !flujo.esFin()) {
            Token tCaso = flujo.verActual();
            if (flujo.coincide(TipoToken.PR_CASE)) {
                NodoExpresion valor = analizadorExpresiones.analizarExpresion();
                flujo.esperar(TipoToken.DOS_PUNTOS, "Se esperaba ':' después del valor de 'case'");
                List<NodoSentencia> sentenciasCaso = leerSentenciasDeCaso();
                casos.add(new ClausulaCase(valor, sentenciasCaso, tCaso.linea(), tCaso.columna()));
            } else if (flujo.coincide(TipoToken.PR_DEFAULT)) {
                flujo.esperar(TipoToken.DOS_PUNTOS, "Se esperaba ':' después de 'default'");
                List<NodoSentencia> sentenciasDefault = leerSentenciasDeCaso();
                casos.add(new ClausulaCase(null, sentenciasDefault, tCaso.linea(), tCaso.columna()));
            } else {
                flujo.reportarError(tCaso, "Se esperaba 'case' o 'default' dentro de 'switch'");
                flujo.sincronizar();
            }
        }

        flujo.esperar(TipoToken.LLAVE_DER, "Se esperaba '}' para cerrar 'switch'");
        return new SentenciaSwitch(expresion, casos, inicio.linea(), inicio.columna());
    }

    private List<NodoSentencia> leerSentenciasDeCaso() {
        List<NodoSentencia> sentencias = new ArrayList<>();
        while (!flujo.esTipo(TipoToken.PR_CASE)
                && !flujo.esTipo(TipoToken.PR_DEFAULT)
                && !flujo.esTipo(TipoToken.LLAVE_DER)
                && !flujo.esFin()) {
            Token antes = flujo.verActual();
            if (analizadorTipos.iniciaTipo(flujo)) {
                sentencias.addAll(analizarDeclaracionVariableLocal());
            } else {
                sentencias.add(analizarSentencia());
            }
            if (!flujo.esFin() && flujo.verActual() == antes) {
                flujo.sincronizar();
            }
        }
        return sentencias;
    }

    private SentenciaReturn analizarReturn() {
        Token inicio = flujo.esperar(TipoToken.PR_RETURN, "Se esperaba 'return'");
        NodoExpresion valor = null;
        if (!flujo.esTipo(TipoToken.PUNTO_Y_COMA) && !flujo.esTipo(TipoToken.LLAVE_DER) && !flujo.esFin()) {
            valor = analizadorExpresiones.analizarExpresion();
        }
        flujo.esperar(TipoToken.PUNTO_Y_COMA, "Se esperaba ';' después de 'return'");
        return new SentenciaReturn(valor, inicio.linea(), inicio.columna());
    }

    private SentenciaBreak analizarBreak() {
        Token inicio = flujo.esperar(TipoToken.PR_BREAK, "Se esperaba 'break'");
        flujo.esperar(TipoToken.PUNTO_Y_COMA, "Se esperaba ';' después de 'break'");
        return new SentenciaBreak(inicio.linea(), inicio.columna());
    }

    private SentenciaContinue analizarContinue() {
        Token inicio = flujo.esperar(TipoToken.PR_CONTINUE, "Se esperaba 'continue'");
        flujo.esperar(TipoToken.PUNTO_Y_COMA, "Se esperaba ';' después de 'continue'");
        return new SentenciaContinue(inicio.linea(), inicio.columna());
    }

    private NodoSentencia analizarSentenciaExpresion() {
        Token inicio = flujo.verActual();
        NodoExpresion expr = analizadorExpresiones.analizarExpresion();

        // Si el analizador de expresiones no pudo consumir nada (token basura), sincronizamos
        if (flujo.verActual() == inicio) {
            flujo.sincronizar();
            return new SentenciaError("Sentencia inválida", inicio.linea(), inicio.columna());
        }

        flujo.esperar(TipoToken.PUNTO_Y_COMA, "Se esperaba ';' al final de la sentencia");
        return new SentenciaExpresion(expr, inicio.linea(), inicio.columna());
    }
}
