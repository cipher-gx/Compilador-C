package com.compilador.c.parser.core;

import java.util.List;

import com.compilador.c.model.Diagnostico;
import com.compilador.c.model.TipoToken;
import com.compilador.c.model.Token;

public interface FlujoTokens {
    Token verActual();
    Token verAdelante(int desplazamiento);
    Token avanzar();
    boolean esTipo(TipoToken tipo);
    boolean coincide(TipoToken... tipos);
    Token esperar(TipoToken tipo, String mensaje);
    void reportarError(Token en, String mensaje);
    void sincronizar();
    boolean esFin();
    List<Diagnostico> obtenerDiagnosticos();
}