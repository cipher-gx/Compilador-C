package com.compilador.c.parser.core;

import java.util.ArrayList;
import java.util.List;

import com.compilador.c.model.Diagnostico;
import com.compilador.c.model.Fase;
import com.compilador.c.model.Severidad;
import com.compilador.c.model.TipoToken;
import com.compilador.c.model.Token;

public class FlujoTokensLista implements FlujoTokens {

    private final List<Token> tokens;
    private final List<Diagnostico> diagnosticos = new ArrayList<>();
    private int actual = 0;

    public FlujoTokensLista(List<Token> tokens) {
        this.tokens = new ArrayList<>();
        if (tokens != null) {
            this.tokens.addAll(tokens);
        }
        if (this.tokens.isEmpty() || this.tokens.getLast().tipo() != TipoToken.FIN_ARCHIVO) {
            int linea = this.tokens.isEmpty() ? 1 : this.tokens.getLast().linea();
            int columna = this.tokens.isEmpty() ? 1 : this.tokens.getLast().columna();
            this.tokens.add(new Token(this.tokens.size(), TipoToken.FIN_ARCHIVO, "", linea, columna));
        }
    }

    @Override
    public Token verActual() {
        return verAdelante(0);
    }

    @Override
    public Token verAdelante(int desplazamiento) {
        int indice = actual + desplazamiento;
        if (indice < 0) {
            indice = 0;
        }
        if (indice >= tokens.size()) {
            return tokens.getLast();
        }
        return tokens.get(indice);
    }

    @Override
    public boolean esFin() {
        return verActual().tipo() == TipoToken.FIN_ARCHIVO;
    }

    @Override
    public Token avanzar() {
        Token token = verActual();
        if (!esFin()) {
            actual++;
        }
        return token;
    }

    @Override
    public boolean esTipo(TipoToken tipo) {
        return verActual().tipo() == tipo;
    }

    @Override
    public boolean coincide(TipoToken... tipos) {
        for (TipoToken tipo : tipos) {
            if (esTipo(tipo)) {
                avanzar();
                return true;
            }
        }
        return false;
    }

    @Override
    public Token esperar(TipoToken tipo, String mensaje) {
        if (esTipo(tipo)) {
            return avanzar();
        }
        Token actualToken = verActual();
        reportarError(actualToken, mensaje);
        return actualToken;
    }

    @Override
    public void reportarError(Token en, String mensaje) {
        Token ref = (en != null) ? en : verActual();
        diagnosticos.add(new Diagnostico(
                Fase.SINTACTICO,
                Severidad.ERROR,
                mensaje,
                ref.linea(),
                ref.columna(),
                ref.lexema()
        ));
    }

    @Override
    public void sincronizar() {
        if (esFin()) {
            return;
        }
        if (avanzar().tipo() == TipoToken.PUNTO_Y_COMA) {
            return;
        }

        while (!esFin()) {
            switch (verActual().tipo()) {
                case LLAVE_DER,
                     PR_IF, PR_WHILE, PR_DO, PR_FOR, PR_SWITCH,
                     PR_RETURN, PR_BREAK, PR_CONTINUE, PR_STRUCT,
                     PR_INT, PR_FLOAT, PR_DOUBLE, PR_CHAR, PR_VOID,
                     PR_SHORT, PR_LONG, PR_UNSIGNED, PR_SIGNED,
                     PR_CONST, PR_TYPEDEF -> {
                    return;
                }
                default -> {
                    if (avanzar().tipo() == TipoToken.PUNTO_Y_COMA) {
                        return;
                    }
                }
            }
        }
    }

    @Override
    public List<Diagnostico> obtenerDiagnosticos() {
        return diagnosticos;
    }
}