package com.compilador.c;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import com.compilador.c.lexer.ResultadoLexico;
import com.compilador.c.lexer.ServicioLexico;
import com.compilador.c.model.Fase;
import com.compilador.c.model.TipoToken;

class ServicioLexicoTest {

    private final ServicioLexico servicio = new ServicioLexico();

    @Test
    void analizarCodigoCValido() {
        String codigo = """
                #include <stdio.h>
                int main() {
                    int x = 10;
                    float y = 3.14;
                    // comentario de una linea
                    if (x >= 10 && x != 0) {
                        return 0;
                    }
                }
                """;

        ResultadoLexico res = servicio.analizar(codigo);

        // Imprime los tokens en consola para que los veas con tus ojos
        res.tokens().forEach(System.out::println);

        assertTrue(res.diagnosticos().isEmpty(), "No debería haber errores");
        assertEquals(1, res.directivas().size());
        assertTrue(res.cabecerasIncluidas().contains("stdio.h"));
        assertEquals(TipoToken.PR_INT, res.tokens().getFirst().tipo());
        assertEquals(2, res.tokens().getFirst().linea());
        assertEquals(TipoToken.FIN_ARCHIVO, res.tokens().getLast().tipo());
    }

    @Test
    void detectarCaracterIlegalYSeguirAnalizando() {
        ResultadoLexico res = servicio.analizar("int x = @ 5;");

        assertEquals(1, res.diagnosticos().size());
        assertEquals(Fase.LEXICO, res.diagnosticos().getFirst().fase());
        assertEquals("@", res.diagnosticos().getFirst().lexema());
        // Aunque hubo '@', los demás tokens sí deben salir (int, x, =, 5, ;, FIN_ARCHIVO = 6)
        assertEquals(6, res.tokens().size());
    }

    @Test
    void detectarComentarioMultilineaSinCerrar() {
        String codigo = "int x = 1;\n/* comentario abierto\nlinea 3";
        ResultadoLexico res = servicio.analizar(codigo);

        assertEquals(1, res.diagnosticos().size());
        assertEquals(Fase.LEXICO, res.diagnosticos().getFirst().fase());
        assertEquals(2, res.diagnosticos().getFirst().linea());
        assertEquals(TipoToken.FIN_ARCHIVO, res.tokens().getLast().tipo());
    }

    @Test
    void detectarCadenaSinCerrar() {
        String codigo = "char *s = \"hola\nint y = 2;";
        ResultadoLexico res = servicio.analizar(codigo);

        assertEquals(1, res.diagnosticos().size());
        assertEquals(Fase.LEXICO, res.diagnosticos().getFirst().fase());
        assertEquals(1, res.diagnosticos().getFirst().linea());
    }
}