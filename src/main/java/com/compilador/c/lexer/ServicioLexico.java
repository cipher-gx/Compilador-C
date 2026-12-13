package com.compilador.c.lexer;

import java.io.IOException;
import java.io.StringReader;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;

import com.compilador.c.model.TipoToken;
import com.compilador.c.model.Token;

public class ServicioLexico {

    public ResultadoLexico analizar(String codigoFuente) {
        String entrada = (codigoFuente == null) ? "" : codigoFuente;
        AnalizadorLexicoC lexer = new AnalizadorLexicoC(new StringReader(entrada));
        List<Token> tokens = new ArrayList<>();

        try {
            while (true) {
                Token token = lexer.yylex();
                if (token == null) {
                    break;
                }
                tokens.add(token);
                if (token.tipo() == TipoToken.FIN_ARCHIVO) {
                    break;
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Error leyendo el código fuente", e);
        }

        return new ResultadoLexico(tokens, lexer.getDirectiva(), lexer.getCabecerasIncluidas(), lexer.getDiagnostico());
    }
}