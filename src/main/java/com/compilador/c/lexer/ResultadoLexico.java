package com.compilador.c.lexer;

import java.util.List;
import java.util.Set;

import com.compilador.c.model.Diagnostico;
import com.compilador.c.model.Directiva;
import com.compilador.c.model.Token;

public record ResultadoLexico(
    List<Token> tokens,
    List<Directiva> directivas,
    Set<String> cabecerasIncluidas,
    List<Diagnostico> diagnosticos
) {}