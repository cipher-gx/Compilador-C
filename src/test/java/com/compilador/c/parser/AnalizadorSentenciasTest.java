package com.compilador.c.parser;

import com.compilador.c.lexer.ResultadoLexico;
import com.compilador.c.lexer.ServicioLexico;
import com.compilador.c.model.Fase;
import com.compilador.c.model.NodoAstJson;
import com.compilador.c.parser.ast.*;
import com.compilador.c.parser.core.AnalizadorTiposC;
import com.compilador.c.parser.core.FlujoTokens;
import com.compilador.c.parser.core.FlujoTokensLista;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AnalizadorSentenciasTest {

    private final ServicioLexico servicioLexico = new ServicioLexico();

    private ResultadoSintactico parsear(String codigoC) {
        ResultadoLexico lexico = servicioLexico.analizar(codigoC);
        FlujoTokens flujo = new FlujoTokensLista(lexico.tokens());

        AnalizadorTiposC analizadorTipos = new AnalizadorTiposC();

        AnalizadorExpresiones analizadorExpresiones =
                new AnalizadorExpresiones(flujo, analizadorTipos);

        AnalizadorSentencias parser = new AnalizadorSentencias(
                flujo,
                analizadorTipos,
                analizadorExpresiones
        );

        return parser.analizarPrograma();
    }

    @Test
    void analizarFuncionMainConVariablesYReturn() {
        String codigo = """
                int global = 10;
                int suma(int a, int b);

                int main(void) {
                    int x = 5, y = 2;
                    int arr[10];
                    return x;
                }
                """;

        ResultadoSintactico res = parsear(codigo);

        assertTrue(res.diagnosticos().isEmpty(), "No debería haber errores: " + res.diagnosticos());
        assertEquals(3, res.raizAst().declaraciones().size());

        DeclaracionVariable global = assertInstanceOf(DeclaracionVariable.class, res.raizAst().declaraciones().get(0));
        assertEquals("global", global.nombre());
        assertEquals("int", global.tipo().formateado());

        DeclaracionFuncion proto = assertInstanceOf(DeclaracionFuncion.class, res.raizAst().declaraciones().get(1));
        assertTrue(proto.esPrototipo());
        assertEquals(2, proto.parametros().size());

        DeclaracionFuncion mainFn = assertInstanceOf(DeclaracionFuncion.class, res.raizAst().declaraciones().get(2));
        assertFalse(mainFn.esPrototipo());
        assertEquals(0, mainFn.parametros().size());
        assertEquals(4, mainFn.cuerpo().sentencias().size()); // x, y, arr, return

        DeclaracionVariable arr = assertInstanceOf(DeclaracionVariable.class, mainFn.cuerpo().sentencias().get(2));
        assertTrue(arr.esArreglo());
        assertEquals(1, arr.dimensionesArreglo().size());

        // Verificar que la exportación a JSON funciona sin errores
        NodoAstJson json = res.raizAst().aNodoJson();
        assertEquals("UnidadTraduccion", json.tipoNodo());
        assertEquals(3, json.hijos().size());
    }

    @Test
    void analizarEstructurasDeControlNivel1YNivel2() {
        String codigo = """
                struct Punto {
                    int x;
                    int y;
                };

                void probar(int n) {
                    if (n) {
                        while (n) {
                            break;
                        }
                    } else {
                        for (int i = 0; i; i) {
                            continue;
                        }
                    }

                    do {
                        n;
                    } while (n);

                    switch (n) {
                        case 1:
                            break;
                        default:
                            return;
                    }
                }
                """;

        ResultadoSintactico res = parsear(codigo);

        assertTrue(res.diagnosticos().isEmpty(), "No debería haber errores: " + res.diagnosticos());
        assertEquals(2, res.raizAst().declaraciones().size());

        DeclaracionStruct st = assertInstanceOf(DeclaracionStruct.class, res.raizAst().declaraciones().get(0));
        assertEquals("Punto", st.nombre());
        assertEquals(2, st.campos().size());

        DeclaracionFuncion fn = assertInstanceOf(DeclaracionFuncion.class, res.raizAst().declaraciones().get(1));
        assertEquals(3, fn.cuerpo().sentencias().size());
        assertInstanceOf(SentenciaIf.class, fn.cuerpo().sentencias().get(0));
        assertInstanceOf(SentenciaDoWhile.class, fn.cuerpo().sentencias().get(1));

        SentenciaSwitch sw = assertInstanceOf(SentenciaSwitch.class, fn.cuerpo().sentencias().get(2));
        assertEquals(2, sw.casos().size());
        assertFalse(sw.casos().get(0).esDefault());
        assertTrue(sw.casos().get(1).esDefault());
    }

    @Test
    void recuperarErrorCuandoFaltaPuntoYComaYSeguirAnalizando() {
        String codigo = """
                int main() {
                    int x = 5
                    int y = 10;
                    return y;
                }
                """;

        ResultadoSintactico res = parsear(codigo);

        assertEquals(1, res.diagnosticos().size());
        assertEquals(Fase.SINTACTICO, res.diagnosticos().getFirst().fase());

        // A pesar del ';' faltante en 'int x = 5', también leyó 'int y = 10;' y 'return y;'
        DeclaracionFuncion mainFn = assertInstanceOf(DeclaracionFuncion.class, res.raizAst().declaraciones().getFirst());
        assertEquals(3, mainFn.cuerpo().sentencias().size());
    }

    @Test
    void conservaElementosDeListaDeInicializacionEnAst() {
        String codigo = """
                int main(void) {
                    int numeros[3] = {1, 2, 3};
                    return 0;
                }
                """;

        ResultadoSintactico resultado = parsear(codigo);

        assertTrue(
                resultado.diagnosticos().isEmpty(),
                "No debería haber errores: " + resultado.diagnosticos()
        );

        DeclaracionFuncion funcion = assertInstanceOf(
                DeclaracionFuncion.class,
                resultado.raizAst().declaraciones().getFirst()
        );
        DeclaracionVariable arreglo = assertInstanceOf(
                DeclaracionVariable.class,
                funcion.cuerpo().sentencias().getFirst()
        );
        ExpresionListaInicializacion lista = assertInstanceOf(
                ExpresionListaInicializacion.class,
                arreglo.inicializador()
        );

        assertEquals(3, lista.elementos().size());
        assertEquals("1", assertInstanceOf(ExpresionLiteral.class, lista.elementos().get(0)).valor());
        assertEquals("2", assertInstanceOf(ExpresionLiteral.class, lista.elementos().get(1)).valor());
        assertEquals("3", assertInstanceOf(ExpresionLiteral.class, lista.elementos().get(2)).valor());

        NodoAstJson json = lista.aNodoJson();
        assertEquals("ExpresionListaInicializacion", json.tipoNodo());
        assertEquals(3, json.hijos().size());
        assertEquals(3, json.atributos().get("cantidadElementos"));
    }
}
