package com.compilador.c.api;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;

import com.compilador.c.lexer.ResultadoLexico;
import com.compilador.c.lexer.ServicioLexico;
import com.compilador.c.model.Diagnostico;
import com.compilador.c.model.Directiva;
import com.compilador.c.model.EntradaSimbolo;
import com.compilador.c.model.NodoAstJson;
import com.compilador.c.model.RespuestaAnalisis;
import com.compilador.c.model.ResumenAnalisis;
import com.compilador.c.model.Severidad;
import com.compilador.c.parser.AnalizadorExpresiones;
import com.compilador.c.parser.AnalizadorSentencias;
import com.compilador.c.parser.ResultadoSintactico;
import com.compilador.c.parser.core.AnalizadorTipos;
import com.compilador.c.parser.core.AnalizadorTiposC;
import com.compilador.c.parser.core.FlujoTokens;
import com.compilador.c.parser.core.FlujoTokensLista;
import com.compilador.c.semantic.AnalizadorSemantico;
import com.compilador.c.semantic.ResultadoSemantico;

@Service
public class ServicioPipelineCompilador {

    private static final Pattern PATRON_CABECERA = Pattern.compile("[<\"]([^>\"]+)[>\"]");

    private final ServicioLexico servicioLexico = new ServicioLexico();

    public RespuestaAnalisis analizar(String codigoFuente) {
        long inicioNs = System.nanoTime();

        // 1. Fase Léxica
        ResultadoLexico lexico = servicioLexico.analizar(codigoFuente);

        // 2. Fase Sintáctica (Integrantes 2 y 3)
        FlujoTokens flujo = new FlujoTokensLista(lexico.tokens());
        AnalizadorTipos analizadorTipos = new AnalizadorTiposC();
        AnalizadorExpresiones analizadorExpresiones = new AnalizadorExpresiones(flujo, analizadorTipos);
        AnalizadorSentencias analizadorSentencias = new AnalizadorSentencias(
                flujo,
                analizadorTipos,
                analizadorExpresiones
        );
        ResultadoSintactico sintactico = analizadorSentencias.analizarPrograma();

        NodoAstJson ast = (sintactico.raizAst() != null)
                ? sintactico.raizAst().aNodoJson()
                : null;

        // 3. Fase Semántica (Integrante 4)
        Set<String> cabecerasIncluidas = extraerCabecerasIncluidas(lexico.directivas());
        List<EntradaSimbolo> tablaSimbolos = List.of();
        List<Diagnostico> diagnosticosSemanticos = List.of();

        if (sintactico.raizAst() != null) {
            AnalizadorSemantico analizadorSemantico = new AnalizadorSemantico();
            ResultadoSemantico semantico = analizadorSemantico.analizar(
                    sintactico.raizAst(),
                    cabecerasIncluidas
            );
            tablaSimbolos = semantico.tablaSimbolos();
            diagnosticosSemanticos = semantico.diagnosticos();
        }

        // Unir y ordenar todos los diagnósticos por línea y columna
        List<Diagnostico> diagnosticos = new ArrayList<>();
        diagnosticos.addAll(lexico.diagnosticos());
        diagnosticos.addAll(sintactico.diagnosticos());
        diagnosticos.addAll(diagnosticosSemanticos);
        diagnosticos.sort(
                Comparator.comparingInt(Diagnostico::linea)
                        .thenComparingInt(Diagnostico::columna));

        int erroresLexicos = 0;
        int erroresSintacticos = 0;
        int erroresSemanticos = 0;
        int advertencias = 0;

        for (Diagnostico d : diagnosticos) {
            if (d.severidad() == Severidad.ADVERTENCIA) {
                advertencias++;
            } else {
                switch (d.fase()) {
                    case LEXICO -> erroresLexicos++;
                    case SINTACTICO -> erroresSintacticos++;
                    case SEMANTICO -> erroresSemanticos++;
                }
            }
        }

        long tiempoMs = (System.nanoTime() - inicioNs) / 1_000_000L;
        int totalTokens = Math.max(0, lexico.tokens().size() - 1);
        boolean exito = (erroresLexicos + erroresSintacticos + erroresSemanticos) == 0;

        ResumenAnalisis resumen = new ResumenAnalisis(
                totalTokens,
                erroresLexicos,
                erroresSintacticos,
                erroresSemanticos,
                advertencias,
                tiempoMs
        );

        return new RespuestaAnalisis(
                exito,
                resumen,
                lexico.directivas(),
                lexico.tokens(),
                ast,
                tablaSimbolos,
                diagnosticos
        );
    }

    private Set<String> extraerCabecerasIncluidas(List<Directiva> directivas) {
        Set<String> cabeceras = new LinkedHashSet<>();
        if (directivas == null) {
            return cabeceras;
        }

        for (Directiva directiva : directivas) {
            if (directiva == null || directiva.textoOriginal() == null) {
                continue;
            }
            if ("INCLUDE".equalsIgnoreCase(directiva.tipo())
                    || directiva.textoOriginal().trim().startsWith("#include")) {
                Matcher matcher = PATRON_CABECERA.matcher(directiva.textoOriginal());
                if (matcher.find()) {
                    cabeceras.add(matcher.group(1).trim());
                }
            }
        }
        return cabeceras;
    }
}