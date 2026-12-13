package com.compilador.c.api;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;

import com.compilador.c.lexer.ResultadoLexico;
import com.compilador.c.lexer.ServicioLexico;
import com.compilador.c.model.Diagnostico;
import com.compilador.c.model.EntradaSimbolo;
import com.compilador.c.model.NodoAstJson;
import com.compilador.c.model.RespuestaAnalisis;
import com.compilador.c.model.ResumenAnalisis;
import com.compilador.c.model.Severidad;

@Service
public class ServicioPipelineCompilador {

    private final ServicioLexico servicioLexico = new ServicioLexico();

    public RespuestaAnalisis analizar(String codigoFuente) {
        long inicioNs = System.nanoTime();

        // 1. Fase Léxica
        ResultadoLexico lexico = servicioLexico.analizar(codigoFuente);

        // 2. Fase Sintáctica (Integrantes 2 y 3)
        NodoAstJson ast = null;

        // 3. Fase Semántica (Integrante 4)
        List<EntradaSimbolo> tablaSimbolos = List.of();

        // Unir y ordenar todos los diagnósticos por línea y columna
        List<Diagnostico> diagnosticos = new ArrayList<>(lexico.diagnosticos());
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
}