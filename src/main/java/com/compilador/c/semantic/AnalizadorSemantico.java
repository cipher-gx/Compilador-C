package com.compilador.c.semantic;

import com.compilador.c.model.Diagnostico;
import com.compilador.c.model.Fase;
import com.compilador.c.model.Severidad;
import com.compilador.c.parser.ast.*;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Realiza el analisis semantico del AST de un programa C.
 *
 * Registra estructuras, funciones, variables y parametros.
 * Tambien administra los ambitos y revisa algunas reglas
 * relacionadas con las sentencias del lenguaje.
 */
public final class AnalizadorSemantico {

    private TablaSimbolos tablaSimbolos;
    private List<Diagnostico> diagnosticos;

    private Set<String> funcionesDefinidas;
    private int contadorAmbitos;
    private int nivelCiclo;
    private int nivelSwitch;

    private String tipoRetornoActual;

    /**
     * Analiza el AST y devuelve la tabla de simbolos
     * junto con los diagnosticos semanticos.
     */
    public ResultadoSemantico analizar(
            UnidadTraduccion raizAst,
            Set<String> cabecerasIncluidas
    ) {
        Objects.requireNonNull(raizAst, "El AST no puede ser null");

        // Reiniciar el estado para permitir reutilizar el analizador.
        tablaSimbolos = new TablaSimbolos();
        diagnosticos = new java.util.ArrayList<>();
        funcionesDefinidas = new HashSet<>();

        contadorAmbitos = 0;
        nivelCiclo = 0;
        nivelSwitch = 0;
        tipoRetornoActual = null;

        // Registrar las funciones de biblioteca correspondientes.
        tablaSimbolos.precargarFunciones(cabecerasIncluidas);

        // Primera pasada: registrar declaraciones globales.
        registrarDeclaracionesGlobales(raizAst);

        // Segunda pasada: analizar los cuerpos de las funciones.
        analizarFunciones(raizAst);

        return new ResultadoSemantico(
                tablaSimbolos.getEntradasSimbolo(),
                diagnosticos
        );
    }

    // ---------------------------------------------------------
    // PRIMERA PASADA: DECLARACIONES GLOBALES
    // ---------------------------------------------------------

    private void registrarDeclaracionesGlobales(
            UnidadTraduccion raizAst
    ) {
        for (NodoDeclaracion declaracion : raizAst.declaraciones()) {

            if (declaracion instanceof DeclaracionStruct estructura) {
                registrarStruct(estructura);

            } else if (declaracion instanceof DeclaracionFuncion funcion) {
                registrarFuncion(funcion);

            } else if (declaracion instanceof DeclaracionVariable variable) {
                registrarVariable(variable);
            }
        }
    }

    private void registrarStruct(DeclaracionStruct estructura) {
        InfoSimbolo simbolo = InfoSimbolo.struct(
                estructura.nombre(),
                tablaSimbolos.getRutaAmbitoActual(),
                estructura.linea(),
                estructura.columna()
        );

        if (!tablaSimbolos.declarar(simbolo)) {
            reportarError(
                    "Redeclaracion de struct '" + estructura.nombre() + "'",
                    estructura.linea(),
                    estructura.columna(),
                    estructura.nombre()
            );
        }
    }

    private void registrarFuncion(DeclaracionFuncion funcion) {

        List<String> parametros = funcion.parametros()
                .stream()
                .map(this::obtenerTipoParametro)
                .toList();

        InfoSimbolo existente = tablaSimbolos
                .buscarEnAmbitoActual(funcion.nombre())
                .orElse(null);

        // La funcion todavia no existe.
        if (existente == null) {

            InfoSimbolo simbolo = InfoSimbolo.funcion(
                    funcion.nombre(),
                    funcion.tipoRetorno().formateado(),
                    tablaSimbolos.getRutaAmbitoActual(),
                    parametros,
                    funcion.linea(),
                    funcion.columna(),
                    false
            );

            tablaSimbolos.declarar(simbolo);

            if (!funcion.esPrototipo()) {
                funcionesDefinidas.add(funcion.nombre());
            }

            return;
        }

        // No se puede declarar una funcion con el nombre
        // de otro simbolo global.
        if (!"FUNCION".equals(existente.categoria())) {
            reportarError(
                    "Redeclaracion de '" + funcion.nombre() + "'",
                    funcion.linea(),
                    funcion.columna(),
                    funcion.nombre()
            );
            return;
        }

        // Comprobar que el prototipo y la definicion coincidan.
        boolean mismoRetorno = existente.tipoDato()
                .equals(funcion.tipoRetorno().formateado());

        boolean mismosParametros = existente.parametros()
                .equals(parametros);

        if (!mismoRetorno || !mismosParametros) {
            reportarError(
                    "Declaracion incompatible de la funcion '"
                            + funcion.nombre() + "'",
                    funcion.linea(),
                    funcion.columna(),
                    funcion.nombre()
            );
            return;
        }

        // Se permite un prototipo y una definicion,
        // pero no dos definiciones de la misma funcion.
        if (!funcion.esPrototipo()) {
            if (!funcionesDefinidas.add(funcion.nombre())) {
                reportarError(
                        "Definicion duplicada de la funcion '"
                                + funcion.nombre() + "'",
                        funcion.linea(),
                        funcion.columna(),
                        funcion.nombre()
                );
            }
        }
    }

    private String obtenerTipoParametro(DeclaracionParametro parametro) {
        String tipo = parametro.tipo().formateado();

        if (parametro.esArreglo()) {
            tipo += "[]";
        }

        return tipo;
    }

    // ---------------------------------------------------------
    // SEGUNDA PASADA: CUERPOS DE FUNCIONES
    // ---------------------------------------------------------

    private void analizarFunciones(UnidadTraduccion raizAst) {

        for (NodoDeclaracion declaracion : raizAst.declaraciones()) {

            if (declaracion instanceof DeclaracionFuncion funcion
                    && !funcion.esPrototipo()) {

                analizarFuncion(funcion);
            }
        }
    }

    private void analizarFuncion(DeclaracionFuncion funcion) {

        tablaSimbolos.entrarAmbito(funcion.nombre());

        String tipoAnterior = tipoRetornoActual;
        tipoRetornoActual = funcion.tipoRetorno().formateado();

        try {
            // Registrar los parametros en el ambito de la funcion.
            for (DeclaracionParametro parametro : funcion.parametros()) {
                registrarParametro(parametro);
            }

            // El bloque exterior utiliza el ambito de la funcion.
            analizarSentencias(funcion.cuerpo().sentencias());

        } finally {
            tipoRetornoActual = tipoAnterior;
            tablaSimbolos.salirAmbito();
        }
    }

    private void registrarParametro(DeclaracionParametro parametro) {

        String nombre = parametro.nombre();

        // Los parametros sin nombre no se registran.
        if (nombre == null || nombre.isBlank()) {
            return;
        }

        String tipo = obtenerTipoParametro(parametro);

        InfoSimbolo simbolo = InfoSimbolo.parametro(
                nombre,
                tipo,
                tablaSimbolos.getRutaAmbitoActual(),
                parametro.linea(),
                parametro.columna(),
                parametro.tipo().esConst()
        );

        if (!tablaSimbolos.declarar(simbolo)) {
            reportarError(
                    "Redeclaracion del parametro '" + nombre + "'",
                    parametro.linea(),
                    parametro.columna(),
                    nombre
            );
        }
    }

    // ---------------------------------------------------------
    // RECORRIDO DE EXPRESIONES
    // ---------------------------------------------------------

    /**
     * Recorre una expresion del AST y comprueba que sus identificadores
     * existan en la tabla de simbolos.
     */
    private void analizarExpresion(NodoExpresion expresion) {

        if (expresion == null || expresion instanceof ExpresionError) {
            return;
        }

        // Identificador de variable.
        if (expresion instanceof ExpresionIdentificador identificador) {

            if (tablaSimbolos.buscar(identificador.nombre()).isEmpty()) {
                reportarError(
                        "Identificador '" + identificador.nombre() + "' no declarado",
                        identificador.linea(),
                        identificador.columna(),
                        identificador.nombre()
                );
            }

            return;
        }

        // Los literales no necesitan buscarse en la tabla.
        if (expresion instanceof ExpresionLiteral) {
            return;
        }

        // Listas de inicializacion de arreglos y estructuras.
        if (expresion instanceof ExpresionListaInicializacion lista) {

            for (NodoExpresion elemento : lista.elementos()) {
                analizarExpresion(elemento);
            }

            return;
        }

        // Expresiones binarias: izquierda y derecha.
        if (expresion instanceof ExpresionBinaria binaria) {
            analizarExpresion(binaria.izquierda());
            analizarExpresion(binaria.derecha());

            validarOperacionBinaria(binaria);
            return;
        }

        // Expresiones unarias.
        if (expresion instanceof ExpresionUnaria unaria) {
            analizarExpresion(unaria.operando());
            validarOperacionUnaria(unaria);
            return;
        }

        // Asignaciones.
        if (expresion instanceof ExpresionAsignacion asignacion) {
            analizarExpresion(asignacion.destino());
            analizarExpresion(asignacion.valor());

            validarAsignacion(asignacion);
            return;
        }

        // Llamadas a funciones.
        if (expresion instanceof ExpresionLlamada llamada) {
            analizarFuncionLlamada(llamada);

            for (NodoExpresion argumento : llamada.argumentos()) {
                analizarExpresion(argumento);
            }
        }
    }

    /**
     * Comprueba que el identificador utilizado como funcion
     * exista, corresponda a una funcion y reciba argumentos validos.
     */
    private void analizarFuncionLlamada(ExpresionLlamada llamada) {

        NodoExpresion callee = llamada.callee();

        if (callee instanceof ExpresionIdentificador identificador) {

            InfoSimbolo funcion = tablaSimbolos
                    .buscar(identificador.nombre())
                    .orElse(null);

            if (funcion == null) {
                reportarError(
                        "Funcion '" + identificador.nombre() + "' no declarada",
                        identificador.linea(),
                        identificador.columna(),
                        identificador.nombre()
                );
                return;
            }

            if (!"FUNCION".equals(funcion.categoria())) {
                reportarError(
                        "El identificador '" + identificador.nombre()
                                + "' no corresponde a una funcion",
                        identificador.linea(),
                        identificador.columna(),
                        identificador.nombre()
                );
                return;
            }

            validarArgumentosFuncion(llamada, funcion);

        } else {
            analizarExpresion(callee);
        }
    }

    /**
     * Comprueba la cantidad y los tipos de los argumentos.
     */
    private void validarArgumentosFuncion(
            ExpresionLlamada llamada,
            InfoSimbolo funcion
    ) {

        List<String> parametros = funcion.parametros();
        List<NodoExpresion> argumentos = llamada.argumentos();

        // Las funciones no variadicas deben recibir exactamente
        // la cantidad de argumentos declarados.
        if (!funcion.variadica()
                && argumentos.size() != parametros.size()) {

            reportarError(
                    "Cantidad de argumentos incorrecta en llamada a '"
                            + funcion.nombre()
                            + "': se esperaban " + parametros.size()
                            + " y se recibieron " + argumentos.size(),
                    llamada.linea(),
                    llamada.columna(),
                    funcion.nombre()
            );
        }

        // Comprobar los argumentos que tienen un parametro asociado.
        int cantidadAValidar = Math.min(
                argumentos.size(),
                parametros.size()
        );

        for (int i = 0; i < cantidadAValidar; i++) {

            String tipoEsperado = normalizarTipo(parametros.get(i));
            String tipoRecibido = inferirTipo(argumentos.get(i));

            // Evitar errores secundarios cuando un identificador
            // no fue declarado o una expresion contiene un error.
            if ("DESCONOCIDO".equals(tipoRecibido)) {
                continue;
            }

            if (!tiposCompatibles(tipoEsperado, tipoRecibido)) {

                reportarError(
                        "Tipo incompatible en el argumento " + (i + 1)
                                + " de la funcion '" + funcion.nombre()
                                + "': se esperaba " + tipoEsperado
                                + " pero se recibio " + tipoRecibido,
                        llamada.linea(),
                        llamada.columna(),
                        funcion.nombre()
                );
            }
        }
    }

    // ---------------------------------------------------------
    // RECORRIDO DE SENTENCIAS
    // ---------------------------------------------------------

    private void analizarSentencias(List<NodoSentencia> sentencias) {

        for (NodoSentencia sentencia : sentencias) {
            analizarSentencia(sentencia);
        }
    }

    private void analizarSentencia(NodoSentencia sentencia) {

        if (sentencia == null || sentencia instanceof SentenciaError) {
            return;
        }

        // Declaracion de variable local.
        if (sentencia instanceof DeclaracionVariable variable) {
            registrarVariable(variable);
            return;
        }

        // Sentencias que contienen expresiones.
        if (sentencia instanceof SentenciaExpresion sentenciaExpresion) {
            analizarExpresion(sentenciaExpresion.expresion());
            return;
        }

        // Bloque independiente.
        if (sentencia instanceof SentenciaBloque bloque) {
            procesarEnAmbito(
                    "bloque#" + (++contadorAmbitos),
                    () -> analizarSentencias(bloque.sentencias())
            );
            return;
        }

        // IF / ELSE.
        if (sentencia instanceof SentenciaIf sentenciaIf) {

            int numero = ++contadorAmbitos;
            analizarExpresion(sentenciaIf.condicion());
            validarCondicion(
                    sentenciaIf.condicion(),
                    "if",
                    sentenciaIf.linea(),
                    sentenciaIf.columna()
            );
            analizarRama(
                    "if#" + numero,
                    sentenciaIf.ramaThen()
            );

            analizarRama(
                    "else#" + numero,
                    sentenciaIf.ramaElse()
            );

            return;
        }

        // WHILE.
        if (sentencia instanceof SentenciaWhile sentenciaWhile) {
            analizarExpresion(sentenciaWhile.condicion());
            validarCondicion(
                    sentenciaWhile.condicion(),
                    "while",
                    sentenciaWhile.linea(),
                    sentenciaWhile.columna()
            );
            analizarCuerpoConAmbito(
                    "while#" + (++contadorAmbitos),
                    sentenciaWhile.cuerpo(),
                    true
            );

            return;
        }

        // DO / WHILE.
        if (sentencia instanceof SentenciaDoWhile sentenciaDo) {

            analizarCuerpoConAmbito(
                    "doWhile#" + (++contadorAmbitos),
                    sentenciaDo.cuerpo(),
                    true
            );
            analizarExpresion(sentenciaDo.condicion());
            validarCondicion(
                    sentenciaDo.condicion(),
                    "do-while",
                    sentenciaDo.linea(),
                    sentenciaDo.columna()
            );

            return;
        }

        // FOR.
        if (sentencia instanceof SentenciaFor sentenciaFor) {

            procesarEnAmbito(
                    "for#" + (++contadorAmbitos),
                    () -> {

                        if (sentenciaFor.inicializacion() != null) {
                            analizarSentencia(sentenciaFor.inicializacion());
                        }

                        analizarExpresion(sentenciaFor.condicion());
                        analizarExpresion(sentenciaFor.actualizacion());

                        validarCondicion(
                                sentenciaFor.condicion(),
                                "for",
                                sentenciaFor.linea(),
                                sentenciaFor.columna()
                        );

                        analizarCuerpoConAmbito(
                                "forBody#" + contadorAmbitos,
                                sentenciaFor.cuerpo(),
                                true
                        );
                    }
            );

            return;
        }

        // SWITCH.
        if (sentencia instanceof SentenciaSwitch sentenciaSwitch) {

            procesarEnAmbito(
                    "switch#" + (++contadorAmbitos),
                    () -> {

                        nivelSwitch++;

                        try {
                            analizarExpresion(sentenciaSwitch.expresion());

                            for (ClausulaCase caso : sentenciaSwitch.casos()) {

                                analizarExpresion(caso.valor());
                                analizarSentencias(caso.sentencias());
                            }

                        } finally {
                            nivelSwitch--;
                        }
                    }
            );

            return;
        }

        // BREAK.
        if (sentencia instanceof SentenciaBreak sentenciaBreak) {

            if (nivelCiclo == 0 && nivelSwitch == 0) {
                reportarError(
                        "'break' fuera de un ciclo o switch",
                        sentenciaBreak.linea(),
                        sentenciaBreak.columna(),
                        "break"
                );
            }

            return;
        }

        // CONTINUE.
        if (sentencia instanceof SentenciaContinue sentenciaContinue) {

            if (nivelCiclo == 0) {
                reportarError(
                        "'continue' fuera de un ciclo",
                        sentenciaContinue.linea(),
                        sentenciaContinue.columna(),
                        "continue"
                );
            }

            return;
        }

        // RETURN.
        if (sentencia instanceof SentenciaReturn sentenciaReturn) {
            analizarReturn(sentenciaReturn);
        }
    }

    // ---------------------------------------------------------
    // CONTROL DE AMBITOS
    // ---------------------------------------------------------

    private void analizarRama(
            String nombreAmbito,
            NodoSentencia sentencia
    ) {
        if (sentencia == null) {
            return;
        }

        procesarEnAmbito(
                nombreAmbito,
                () -> analizarCuerpoEnAmbitoActual(sentencia)
        );
    }

    private void analizarCuerpoConAmbito(
            String nombreAmbito,
            NodoSentencia cuerpo,
            boolean esCiclo
    ) {
        if (cuerpo == null) {
            return;
        }

        procesarEnAmbito(nombreAmbito, () -> {

            if (esCiclo) {
                nivelCiclo++;
            }

            try {
                analizarCuerpoEnAmbitoActual(cuerpo);
            } finally {
                if (esCiclo) {
                    nivelCiclo--;
                }
            }
        });
    }

    /**
     * Analiza el cuerpo dentro del ambito actual.
     * No abre otro ambito cuando el cuerpo es un bloque,
     * porque el ambito ya fue creado por la estructura de control.
     */
    private void analizarCuerpoEnAmbitoActual(NodoSentencia cuerpo) {

        if (cuerpo == null) {
            return;
        }

        if (cuerpo instanceof SentenciaBloque bloque) {
            analizarSentencias(bloque.sentencias());
        } else {
            analizarSentencia(cuerpo);
        }
    }

    private void procesarEnAmbito(String nombre, Runnable accion) {

        tablaSimbolos.entrarAmbito(nombre);

        try {
            accion.run();
        } finally {
            tablaSimbolos.salirAmbito();
        }
    }

    // ---------------------------------------------------------
    // VARIABLES Y RETORNOS
    // ---------------------------------------------------------

    private void registrarVariable(DeclaracionVariable variable) {

        String tipo = variable.tipo().formateado();

        if (variable.esArreglo()) {
            int dimensiones = variable.dimensionesArreglo().size();
            tipo += "[]".repeat(dimensiones);
        }

        boolean inicializada = variable.inicializador() != null;
        boolean constante = variable.tipo().esConst();

        InfoSimbolo simbolo;

        if (variable.esArreglo()) {
            simbolo = InfoSimbolo.arreglo(
                    variable.nombre(),
                    tipo,
                    tablaSimbolos.getRutaAmbitoActual(),
                    variable.linea(),
                    variable.columna(),
                    inicializada,
                    constante
            );
        } else {
            simbolo = InfoSimbolo.variable(
                    variable.nombre(),
                    tipo,
                    tablaSimbolos.getRutaAmbitoActual(),
                    variable.linea(),
                    variable.columna(),
                    inicializada,
                    constante
            );
        }

        if (!tablaSimbolos.declarar(simbolo)) {
            reportarError(
                    "Redeclaracion de la variable '"
                            + variable.nombre() + "'",
                    variable.linea(),
                    variable.columna(),
                    variable.nombre()
            );
        }

        // Analizar dimensiones e inicializador de la variable.
        if (variable.dimensionesArreglo() != null) {
            for (NodoExpresion dimension : variable.dimensionesArreglo()) {
                analizarExpresion(dimension);
            }
        }
        analizarExpresion(variable.inicializador());
        validarInicializador(variable);
    }

    // ---------------------------------------------------------
    // INFERENCIA DE TIPOS DE EXPRESIONES
    // ---------------------------------------------------------

    private String inferirTipo(NodoExpresion expresion) {

        if (expresion == null || expresion instanceof ExpresionError) {
            return "DESCONOCIDO";
        }

        // Literales.
        if (expresion instanceof ExpresionLiteral literal) {
            return switch (literal.tipoLiteral()) {
                case "ENTERO" -> "int";
                case "FLOTANTE" -> "float";
                case "CARACTER" -> "char";
                case "CADENA" -> "char*";
                default -> "DESCONOCIDO";
            };
        }

        // Identificadores.
        if (expresion instanceof ExpresionIdentificador identificador) {
            InfoSimbolo simbolo = tablaSimbolos
                    .buscar(identificador.nombre())
                    .orElse(null);

            if (simbolo == null || "FUNCION".equals(simbolo.categoria())) {
                return "DESCONOCIDO";
            }

            return normalizarTipo(simbolo.tipoDato());
        }

        // Operaciones binarias.
        if (expresion instanceof ExpresionBinaria binaria) {

            String izquierda = inferirTipo(binaria.izquierda());
            String derecha = inferirTipo(binaria.derecha());

            if ("DESCONOCIDO".equals(izquierda)
                    || "DESCONOCIDO".equals(derecha)) {
                return "DESCONOCIDO";
            }

            String operador = binaria.operador();

            // Comparaciones y operaciones logicas devuelven int.
            if (List.of(
                    "<", "<=", ">", ">=",
                    "==", "!=", "&&", "||"
            ).contains(operador)) {
                return "int";
            }

            // Operaciones aritmeticas.
            if (List.of("+", "-", "*", "/").contains(operador)) {
                return tipoNumericoComun(izquierda, derecha);
            }

            if ("%".equals(operador)) {
                if (esEntero(izquierda) && esEntero(derecha)) {
                    return "int";
                }
                return "DESCONOCIDO";
            }

            return "DESCONOCIDO";
        }

        // Operaciones unarias.
        if (expresion instanceof ExpresionUnaria unaria) {

            String tipo = inferirTipo(unaria.operando());

            if ("DESCONOCIDO".equals(tipo)) {
                return tipo;
            }

            return switch (unaria.operador()) {
                case "!" -> "int";
                case "+", "-" ->
                        esNumerico(tipo) ? promoverChar(tipo) : "DESCONOCIDO";

                case "++", "--" ->
                        (esNumerico(tipo) || esPuntero(tipo))
                                ? tipo
                                : "DESCONOCIDO";
                case "&" -> tipo + "*";
                case "*" -> tipo.endsWith("*")
                        ? tipo.substring(0, tipo.length() - 1)
                        : "DESCONOCIDO";
                default -> "DESCONOCIDO";
            };
        }

        // Una asignacion produce el tipo de su destino.
        if (expresion instanceof ExpresionAsignacion asignacion) {
            return inferirTipo(asignacion.destino());
        }

        // Una llamada produce el tipo de retorno de la funcion.
        if (expresion instanceof ExpresionLlamada llamada
                && llamada.callee() instanceof ExpresionIdentificador identificador) {

            InfoSimbolo funcion = tablaSimbolos
                    .buscar(identificador.nombre())
                    .orElse(null);

            if (funcion != null && "FUNCION".equals(funcion.categoria())) {
                return normalizarTipo(funcion.tipoDato());
            }
        }

        return "DESCONOCIDO";
    }

    // ---------------------------------------------------------
    // VALIDACION DE INICIALIZADORES
    // ---------------------------------------------------------

    private void validarInicializador(DeclaracionVariable variable) {
        if (variable.inicializador() == null) {
            return;
        }

        // Los arreglos tienen reglas propias de inicializacion.
        if (variable.esArreglo()) {
            validarInicializadorArreglo(variable);
            return;
        }

        String tipoEsperado = normalizarTipo(
                variable.tipo().formateado()
        );

        String tipoRecibido = inferirTipo(
                variable.inicializador()
        );

        if ("DESCONOCIDO".equals(tipoRecibido)) {
            return;
        }

        if (!tiposCompatibles(tipoEsperado, tipoRecibido)) {
            reportarError(
                    "Inicializacion incompatible para la variable '"
                            + variable.nombre()
                            + "': se esperaba " + tipoEsperado
                            + " pero se recibio " + tipoRecibido,
                    variable.linea(),
                    variable.columna(),
                    variable.nombre()
            );
        }
    }

    private void validarInicializadorArreglo(DeclaracionVariable variable) {
        String tipoEsperado = normalizarTipo(
                variable.tipo().formateado()
        );

        NodoExpresion inicializador = variable.inicializador();

        // Inicializacion mediante una lista: {1, 2, 3}.
        if (inicializador instanceof ExpresionListaInicializacion lista) {

            for (NodoExpresion elemento : lista.elementos()) {

                String tipoRecibido = inferirTipo(elemento);

                // Evitar errores secundarios.
                if ("DESCONOCIDO".equals(tipoRecibido)) {
                    continue;
                }

                if (!tiposCompatibles(tipoEsperado, tipoRecibido)) {
                    reportarError(
                            "Inicializacion incompatible para el arreglo '"
                                    + variable.nombre()
                                    + "': se esperaba " + tipoEsperado
                                    + " pero se recibio " + tipoRecibido,
                            elemento.linea(),
                            elemento.columna(),
                            variable.nombre()
                    );
                }
            }

            return;
        }

        // C permite inicializar arreglos de char con cadenas literales.
        if (inicializador instanceof ExpresionLiteral literal
                && "char".equals(tipoEsperado)
                && "CADENA".equals(literal.tipoLiteral())) {
            return;
        }

        String tipoRecibido = inferirTipo(inicializador);

        if ("DESCONOCIDO".equals(tipoRecibido)) {
            return;
        }

        reportarError(
                "El arreglo '" + variable.nombre()
                        + "' requiere una lista de inicializacion"
                        + " compatible o una cadena literal si es de tipo char",
                variable.linea(),
                variable.columna(),
                variable.nombre()
        );
    }

    // ---------------------------------------------------------
    // VALIDACION DE CONDICIONES
    // ---------------------------------------------------------

    private void validarCondicion(
            NodoExpresion condicion,
            String estructura,
            int linea,
            int columna
    ) {

        if (condicion == null) {
            return;
        }

        String tipo = inferirTipo(condicion);

        // Evitar diagnosticos secundarios.
        if ("DESCONOCIDO".equals(tipo)) {
            return;
        }

        if (!esEscalar(tipo)) {
            reportarError(
                    "La condicion de '" + estructura
                            + "' debe tener un tipo escalar, pero se recibio "
                            + tipo,
                    linea,
                    columna,
                    estructura
            );
        }
    }

    // ---------------------------------------------------------
    // VALIDACION DE OPERACIONES BINARIAS
    // ---------------------------------------------------------

    private void validarOperacionBinaria(ExpresionBinaria binaria) {
        String izquierda = inferirTipo(binaria.izquierda());
        String derecha = inferirTipo(binaria.derecha());

        if ("DESCONOCIDO".equals(izquierda)
                || "DESCONOCIDO".equals(derecha)) {
            return;
        }

        String operador = binaria.operador();

        // Modulo: solamente tipos enteros.
        if ("%".equals(operador)) {
            if (!esEntero(izquierda) || !esEntero(derecha)) {
                reportarError(
                        "El operador '%' requiere operandos enteros",
                        binaria.linea(),
                        binaria.columna(),
                        operador
                );
            }
            return;
        }

        // Operaciones aritmeticas.
        if (List.of("+", "-", "*", "/").contains(operador)) {
            if (!esNumerico(izquierda) || !esNumerico(derecha)) {
                reportarError(
                        "El operador '" + operador
                                + "' requiere operandos numericos",
                        binaria.linea(),
                        binaria.columna(),
                        operador
                );
            }
            return;
        }

        // Comparaciones relacionales.
        if (List.of("<", "<=", ">", ">=").contains(operador)) {
            if (!esNumerico(izquierda) || !esNumerico(derecha)) {
                reportarError(
                        "El operador '" + operador
                                + "' requiere operandos numericos",
                        binaria.linea(),
                        binaria.columna(),
                        operador
                );
            }
            return;
        }

        // Comparaciones de igualdad.
        if (List.of("==", "!=").contains(operador)) {
            if (!tiposCompatibles(izquierda, derecha)) {
                reportarError(
                        "No se pueden comparar tipos incompatibles: "
                                + izquierda + " y " + derecha,
                        binaria.linea(),
                        binaria.columna(),
                        operador
                );
            }
            return;
        }

        // Operaciones logicas: requieren valores escalares.
        if (List.of("&&", "||").contains(operador)) {
            if (!esEscalar(izquierda) || !esEscalar(derecha)) {
                reportarError(
                        "El operador '" + operador
                                + "' requiere operandos escalares",
                        binaria.linea(),
                        binaria.columna(),
                        operador
                );
            }
        }
    }

    // ---------------------------------------------------------
    // VALIDACION DE OPERACIONES UNARIAS
    // ---------------------------------------------------------

    private void validarOperacionUnaria(ExpresionUnaria unaria) {

        String tipo = inferirTipo(unaria.operando());

        if ("DESCONOCIDO".equals(tipo)) {
            return;
        }

        String operador = unaria.operador();

        switch (operador) {

            case "!":
                if (!esEscalar(tipo)) {
                    reportarError(
                            "El operador '!' requiere un operando escalar",
                            unaria.linea(),
                            unaria.columna(),
                            operador
                    );
                }
                break;

            case "+", "-":
                if (!esNumerico(tipo)) {
                    reportarError(
                            "El operador '" + operador
                                    + "' requiere un operando numerico",
                            unaria.linea(),
                            unaria.columna(),
                            operador
                    );
                }
                break;

            case "++", "--":

                if (!esLValue(unaria.operando())) {
                    reportarError(
                            "El operador '" + operador
                                    + "' requiere una expresion modificable",
                            unaria.linea(),
                            unaria.columna(),
                            operador
                    );
                    break;
                }

                if (!esNumerico(tipo) && !esPuntero(tipo)) {
                    reportarError(
                            "El operador '" + operador
                                    + "' requiere un operando numerico o puntero",
                            unaria.linea(),
                            unaria.columna(),
                            operador
                    );
                    break;
                }

                if (unaria.operando() instanceof ExpresionIdentificador id) {
                    InfoSimbolo simbolo = tablaSimbolos
                            .buscar(id.nombre())
                            .orElse(null);

                    if (simbolo != null && simbolo.constante()) {
                        reportarError(
                                "No se puede modificar la variable constante '"
                                        + id.nombre() + "'",
                                unaria.linea(),
                                unaria.columna(),
                                id.nombre()
                        );
                    }
                }
                break;

            case "&":
                if (!esLValue(unaria.operando())) {
                    reportarError(
                            "El operador '&' requiere una expresion modificable",
                            unaria.linea(),
                            unaria.columna(),
                            operador
                    );
                }
                break;

            case "*":
                if (!esPuntero(tipo)) {
                    reportarError(
                            "El operador '*' requiere un operando de tipo puntero",
                            unaria.linea(),
                            unaria.columna(),
                            operador
                    );
                }
                break;

            default:
                break;
        }
    }

    private boolean esPuntero(String tipo) {
        return normalizarTipo(tipo).endsWith("*");
    }

    private boolean esEscalar(String tipo) {
        return esNumerico(tipo) || esPuntero(tipo);
    }

    /**
     * Determina si una expresion representa un lvalue.
     */
    private boolean esLValue(NodoExpresion expresion) {

        if (expresion instanceof ExpresionIdentificador identificador) {

            InfoSimbolo simbolo = tablaSimbolos
                    .buscar(identificador.nombre())
                    .orElse(null);

            return simbolo != null
                    && !"FUNCION".equals(simbolo.categoria())
                    && !"STRUCT".equals(simbolo.categoria());
        }

        return expresion instanceof ExpresionUnaria unaria
                && "*".equals(unaria.operador());
    }

    // ---------------------------------------------------------
    // VALIDACION DE ASIGNACIONES
    // ---------------------------------------------------------

    private void validarAsignacion(ExpresionAsignacion asignacion) {

        NodoExpresion destino = asignacion.destino();

        // Por ahora se permiten variables, parametros y
        // desreferenciaciones de punteros como destinos.
        boolean esDestinoValido =
                destino instanceof ExpresionIdentificador
                || (destino instanceof ExpresionUnaria unaria
                    && "*".equals(unaria.operador()));

        if (!esDestinoValido) {
            reportarError(
                    "El destino de la asignacion no es modificable",
                    asignacion.linea(),
                    asignacion.columna(),
                    asignacion.operador()
            );
            return;
        }

        // Comprobaciones adicionales para identificadores.
        if (destino instanceof ExpresionIdentificador identificador) {

            InfoSimbolo simbolo = tablaSimbolos
                    .buscar(identificador.nombre())
                    .orElse(null);

            // El error de identificador no declarado ya fue reportado.
            if (simbolo == null) {
                return;
            }

            if ("FUNCION".equals(simbolo.categoria())
                    || "STRUCT".equals(simbolo.categoria())
                    || "ARREGLO".equals(simbolo.categoria())) {

                reportarError(
                        "No se puede asignar al identificador '"
                                + identificador.nombre() + "'",
                        asignacion.linea(),
                        asignacion.columna(),
                        identificador.nombre()
                );
                return;
            }

            if (simbolo.constante()) {
                reportarError(
                        "No se puede modificar la variable constante '"
                                + identificador.nombre() + "'",
                        asignacion.linea(),
                        asignacion.columna(),
                        identificador.nombre()
                );
                return;
            }
        }

        String tipoDestino = inferirTipo(destino);
        String tipoValor = inferirTipo(asignacion.valor());

        if ("DESCONOCIDO".equals(tipoDestino)
                || "DESCONOCIDO".equals(tipoValor)) {
            return;
        }

        String operador = asignacion.operador();

        // Asignacion simple.
        if ("=".equals(operador)) {

            if (!tiposCompatibles(tipoDestino, tipoValor)) {
                reportarError(
                        "Asignacion incompatible: no se puede asignar "
                                + tipoValor + " a " + tipoDestino,
                        asignacion.linea(),
                        asignacion.columna(),
                        operador
                );
            }

            return;
        }

        // Asignacion con modulo.
        if ("%=".equals(operador)) {

            if (!esEntero(tipoDestino) || !esEntero(tipoValor)) {
                reportarError(
                        "El operador '%=' requiere operandos enteros",
                        asignacion.linea(),
                        asignacion.columna(),
                        operador
                );
            }

            return;
        }

        // Resto de asignaciones compuestas.
        if (!esNumerico(tipoDestino) || !esNumerico(tipoValor)) {
            reportarError(
                    "El operador '" + operador
                            + "' requiere operandos numericos",
                    asignacion.linea(),
                    asignacion.columna(),
                    operador
            );
        }
    }

    private String normalizarTipo(String tipo) {
        return tipo.replace("const ", "")
                .replace("unsigned ", "")
                .trim();
    }

    private boolean esNumerico(String tipo) {
        return List.of("char", "int", "float", "double")
                .contains(normalizarTipo(tipo));
    }

    private boolean esEntero(String tipo) {
        String normalizado = normalizarTipo(tipo);
        return "char".equals(normalizado) || "int".equals(normalizado);
    }

    private String promoverChar(String tipo) {
        return "char".equals(normalizarTipo(tipo)) ? "int" : normalizarTipo(tipo);
    }

    private String tipoNumericoComun(String izquierda, String derecha) {

        if (!esNumerico(izquierda) || !esNumerico(derecha)) {
            return "DESCONOCIDO";
        }

        izquierda = promoverChar(izquierda);
        derecha = promoverChar(derecha);

        if ("double".equals(izquierda) || "double".equals(derecha)) {
            return "double";
        }

        if ("float".equals(izquierda) || "float".equals(derecha)) {
            return "float";
        }

        return "int";
    }

    private boolean tiposCompatibles(String esperado, String recibido) {

        esperado = normalizarTipo(esperado);
        recibido = normalizarTipo(recibido);

        if (esperado.equals(recibido)) {
            return true;
        }

        // Permitir decaimiento de arreglo 1D a puntero (ej. char[] -> char* o void*).
        if (esperado.endsWith("*") && recibido.endsWith("[]")) {
            String baseEsperado = esperado.substring(0, esperado.length() - 1).trim();
            String baseRecibido = recibido.substring(0, recibido.length() - 2).trim();
            if (!baseRecibido.endsWith("[]")
                    && (baseEsperado.equals(baseRecibido) || "void".equals(baseEsperado))) {
                return true;
            }
        }

        // Se permiten conversiones entre tipos numericos basicos.
        return esNumerico(esperado) && esNumerico(recibido);
    }

    private void analizarReturn(SentenciaReturn sentencia) {

        analizarExpresion(sentencia.valor());

        if (tipoRetornoActual == null) {
            return;
        }

        boolean esVoid = "void".equals(tipoRetornoActual);
        boolean tieneValor = sentencia.valor() != null;

        if (esVoid && tieneValor) {

            reportarError(
                    "Una funcion void no debe regresar un valor",
                    sentencia.linea(),
                    sentencia.columna(),
                    "return"
            );

        } else if (!esVoid && !tieneValor) {

            reportarError(
                    "La funcion debe regresar un valor de tipo "
                            + tipoRetornoActual,
                    sentencia.linea(),
                    sentencia.columna(),
                    "return"
            );

        } else if (!esVoid) {

            String tipoRecibido = inferirTipo(sentencia.valor());

            if (!"DESCONOCIDO".equals(tipoRecibido)
                    && !tiposCompatibles(tipoRetornoActual, tipoRecibido)) {

                reportarError(
                        "Tipo de retorno incompatible: se esperaba "
                                + tipoRetornoActual
                                + " pero se recibio " + tipoRecibido,
                        sentencia.linea(),
                        sentencia.columna(),
                        "return"
                );
            }
        }
    }

    // ---------------------------------------------------------
    // DIAGNOSTICOS
    // ---------------------------------------------------------

    private void reportarError(
            String mensaje,
            int linea,
            int columna,
            String lexema
    ) {
        diagnosticos.add(new Diagnostico(
                Fase.SEMANTICO,
                Severidad.ERROR,
                mensaje,
                linea,
                columna,
                lexema
        ));
    }
}