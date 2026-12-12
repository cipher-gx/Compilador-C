# Guía del Proyecto en Equipo (5 Personas): Analizador de Código C

Esta guía está pensada para que cada integrante lea primero la sección **"Cómo funciona todo"** (2 minutos) y luego vaya directo a **su ficha individual** para saber exactamente en qué consiste su parte, qué recibe, qué debe regresar y cómo probarla sin depender de los demás.

---

## 1. ¿Cómo funciona todo el proyecto? (En 2 minutos)

Nuestro programa recibe un código en lenguaje **C**, lo analiza en **3 pasos** en el Backend (Java) y muestra el resultado de forma visual en el Frontend (React).

Imagina que el usuario escribe este código C:

```c
int main() {
    int x = 5 + 2;
    return y;
}
```

Así pasa por las manos de los 5 integrantes:

```mermaid
flowchart LR
    U["Frontend React (Integrante 5)"] -->|"1. Envia el texto C"| API["Servidor Spring Boot (Integrante 1)"]
    API --> LEX["2. Lexico con JFlex (Integrante 1)"]
    LEX -->|"Lista de fichas (Tokens)"| P2["3a. Sintactico Estructura (Integrante 2)"]
    P2 <-->|"3b. Pide analizar operaciones"| P3["3b. Sintactico Expresiones (Integrante 3)"]
    P2 -->|"Arbol del programa (AST)"| SEM["4. Semantico y Simbolos (Integrante 4)"]
    SEM -->|"Resultados + Errores en JSON"| API
    API -->|"5. Muestra todo bonito"| U
```

Qué hace cada paso con ese ejemplo:
1. **Análisis Léxico (Integrante 1 — JFlex):** Lee el texto carácter por carácter y lo corta en "fichas" llamadas **tokens**: `[int]`, `[main]`, `[(]`, `[)]`, `[{]`, `[int]`, `[x]`, `[=]`, `[5]`, `[+]`, `[2]`, `[;]`, `[return]`, `[y]`, `[;]`, `[}]`. Si ve un símbolo ilegal como `@`, reporta un **error léxico**.
2. **Análisis Sintáctico (Integrantes 2 y 3 — Java):** Revisa que las fichas estén en el orden correcto de C y arma un **árbol (AST)** que representa la estructura del código:
   - **Integrante 2** arma el "esqueleto": funciones (`main`), declaraciones (`int x = ...;`), bloques `{ }`, `if`, `while`, `for`, `return`.
   - **Integrante 3** arma las "operaciones/fórmulas" que van adentro: `5 + 2`, `a * b + c`, `x == 10`, llamadas como `printf("hola")`.
   - Si falta un `;` o un `)`, reportan un **error sintáctico**.
3. **Análisis Semántico (Integrante 4 — Java):** Recorre el árbol y revisa que el código **tenga sentido lógico**. Anota en la **Tabla de Símbolos** que existe la función `main` y la variable `x` (`int`). Al llegar a `return y;`, busca `y` en su tabla, ve que nunca se declaró y reporta un **error semántico**: *"Variable 'y' no declarada"*.
4. **Interfaz Gráfica (Integrante 5 — React + TypeScript):** Muestra el editor para escribir o subir archivos `.c`, envía el código al servidor Java y dibuja los resultados: tabla de tokens, árbol AST desplegable, tabla de símbolos y lista de errores.

### Mini-glosario rápido (6 palabras clave)
- **Token:** Una "ficha" del código con categoría y posición. Ej.: `PR_INT` para `int`, `IDENTIFICADOR` para `x`, `LITERAL_ENTERO` para `5`.
- **Lexema:** El texto exacto que escribió el usuario para ese token (ej. `"main"`, `"5"`, `"=="`).
- **AST (Árbol de Sintaxis Abstracta):** Un árbol de objetos que representa la estructura del código (una función contiene sentencias; una suma tiene hijo izquierdo y derecho).
- **Tabla de Símbolos:** Una lista/directorio de todas las variables, parámetros, funciones y structs declarados, indicando su tipo (`int`, `float`, etc.) y dónde existen.
- **Ámbito (Scope):** El bloque `{ ... }` donde vive una variable (ej. `global` o dentro de `main`). Dos variables con el mismo nombre no pueden repetirse en el mismo ámbito.
- **Diagnóstico (`Diagnostico`):** Un error o advertencia con fase (`LEXICO`, `SINTACTICO`, `SEMANTICO`), mensaje, línea y columna.

---

## 2. Reparto General y Stack del Equipo

- **Backend:** **Java 25** + Maven + Spring Boot + JFlex (solo para Léxico).
- **Importante sobre Spring Boot:** Solo el paquete `api/` usa Spring Boot. **Los integrantes 2, 3 y 4 programan en Java normal (Java puro)**, sin anotaciones ni configuración de Spring.
- **Frontend:** React + TypeScript + Vite (árbol AST colapsable), ubicado en `frontend/` dentro del mismo repositorio y **empaquetado dentro del mismo `.jar` de Spring Boot** (al final todo corre con un solo `java -jar` en `http://localhost:8080`).
- **Convención de nombres:** Las carpetas/paquetes se mantienen con nombres estándar (`model/`, `api/`, `lexer/`, `parser/`, `semantic/`, `frontend/`), mientras que las clases, campos, métodos y JSON van en **español sin acentos ni ñ** (ej. `linea`, `codigoFuente`, `SINTACTICO`), y todos los mensajes visibles al usuario van en español normal con acentos.

| Integrante | Tu rol en una frase | Qué te llega | Qué debes entregar | Carpetas que tocas |
| :--- | :--- | :--- | :--- | :--- |
| **Integrante 1** | Cortar el texto en tokens (JFlex) y levantar el servidor Spring Boot | Texto crudo en C (`String`) | `ResultadoLexico` + API HTTP (`RespuestaAnalisis` en JSON) + empaquetado `.jar` | `pom.xml`, `src/main/jflex/`, `api/`, `lexer/`, `test-cases/` |
| **Integrante 2** | Validar estructura del programa (funciones, variables, `if`, `while`, `for`) | `FlujoTokens` (lista de tokens) | `ResultadoSintactico` (el árbol `UnidadTraduccion` + errores sintácticos) | `parser/core/`, `parser/ast/` (sentencias/decl.), `AnalizadorSentencias.java` |
| **Integrante 3** | Validar operaciones y fórmulas (`a + b * c`, `f(x)`, `arr[i]`) | `FlujoTokens` + `AnalizadorTipos` | `NodoExpresion` (nodos de expresión para meter al árbol) | `parser/ast/` (expresiones), `AnalizadorExpresiones.java` |
| **Integrante 4** | Revisar lógica/tipos y armar la Tabla de Símbolos | Árbol `UnidadTraduccion` + `#include` detectados | `ResultadoSemantico` (Tabla de Símbolos + errores semánticos) | `semantic/` |
| **Integrante 5** | Página web para subir/escribir C y mostrar los resultados | `RespuestaAnalisis` (JSON del servidor) | Interfaz completa en React + TypeScript | `frontend/` |

---

## 3. Contratos Compartidos (Lo que conecta el trabajo de todos)

> [!IMPORTANT]
> **Paso 0 antes de programar:** El Integrante 1 sube a `main` las clases del paquete `model/` y un archivo `respuesta-ejemplo.json`. **Nadie cambia los nombres de estos campos sin avisar al equipo**, así cuando juntemos las 5 partes todo compila y se conecta sin errores.

### A. Clases compartidas en `src/main/java/com/compilador/c/model/` (Java puro)

Estas son las "cajitas de datos" que todos usan para pasarse información:

```java
// Fases y gravedad de un problema
public enum Fase { LEXICO, SINTACTICO, SEMANTICO }
public enum Severidad { ERROR, ADVERTENCIA }

// Un error o advertencia (todas las fases regresan esto)
public record Diagnostico(
    Fase fase,
    Severidad severidad,
    String mensaje,
    int linea,
    int columna,
    String lexema
) {}

// Una ficha (token) generada por JFlex
public record Token(
    int indice,
    TipoToken tipo,
    String lexema,
    int linea,
    int columna
) {}

// Una directiva como #include <stdio.h> o #define MAX 10
public record Directiva(
    String tipo,           // "INCLUDE" | "DEFINE" | "OTRA"
    String textoOriginal,
    int linea
) {}

// Nodo genérico del AST listo para enviarse a React y dibujarse como árbol colapsable
public record NodoAstJson(
    String tipoNodo,                 // Ej: "DeclaracionFuncion", "SentenciaIf", "ExpresionBinaria"
    String etiqueta,                 // Texto amigable: Ej: "main() -> int", "Suma (+)"
    int linea,
    int columna,
    Map<String, Object> atributos,   // Datos extra: Ej: {"operador": "+", "tipoRetorno": "int"}
    List<NodoAstJson> hijos          // Sub-nodos hijos
) {}

// Fila de la Tabla de Símbolos
public enum CategoriaSimbolo { FUNCION, VARIABLE, PARAMETRO, STRUCT, ARREGLO }

public record EntradaSimbolo(
    String nombre,
    CategoriaSimbolo categoria,
    String tipoDato,           // Ej: "int", "float*", "int[10]", "struct Alumno"
    String ambito,             // Ej: "global", "main", "main > for#1"
    List<String> parametros,   // Solo en FUNCION (ej. ["int", "float"]); lista vacía en el resto
    int linea,
    int columna,
    boolean inicializada
) {}

// Contadores para la barra superior en React
public record ResumenAnalisis(
    int totalTokens,
    int erroresLexicos,
    int erroresSintacticos,
    int erroresSemanticos,
    int advertencias,
    long tiempoMs
) {}

// Lo que React envía al Backend
public record SolicitudAnalisis(String codigoFuente) {}

// Lo que el Backend regresa a React (Spring Boot lo convierte a JSON automáticamente)
public record RespuestaAnalisis(
    boolean exito,                  // true si hubo 0 errores (léxicos + sintácticos + semánticos)
    ResumenAnalisis resumen,
    List<Directiva> directivas,
    List<Token> tokens,
    NodoAstJson ast,
    List<EntradaSimbolo> tablaSimbolos,
    List<Diagnostico> diagnosticos
) {}
```

### B. Lista cerrada de `TipoToken` (los nombres exactos de todas las fichas)
- **Palabras reservadas de tipos (`PR_`):** `PR_INT`, `PR_FLOAT`, `PR_DOUBLE`, `PR_CHAR`, `PR_VOID`, `PR_SHORT`, `PR_LONG`, `PR_UNSIGNED`, `PR_SIGNED`, `PR_CONST`, `PR_STRUCT`, `PR_TYPEDEF`.
- **Palabras reservadas de control (`PR_`):** `PR_IF`, `PR_ELSE`, `PR_WHILE`, `PR_DO`, `PR_FOR`, `PR_SWITCH`, `PR_CASE`, `PR_DEFAULT`, `PR_BREAK`, `PR_CONTINUE`, `PR_RETURN`, `PR_SIZEOF`.
- **Nombres y valores:** `IDENTIFICADOR`, `LITERAL_ENTERO`, `LITERAL_FLOTANTE`, `LITERAL_CARACTER`, `LITERAL_CADENA`.
- **Aritméticos e incremento:** `SUMA` (`+`), `RESTA` (`-`), `ASTERISCO` (`*`), `DIVISION` (`/`), `MODULO` (`%`), `INCREMENTO` (`++`), `DECREMENTO` (`--`).
- **Asignación:** `ASIGNACION` (`=`), `SUMA_ASIGNACION` (`+=`), `RESTA_ASIGNACION` (`-=`), `MULT_ASIGNACION` (`*=`), `DIV_ASIGNACION` (`/=`), `MOD_ASIGNACION` (`%=`).
- **Comparación y lógicos:** `IGUAL` (`==`), `DIFERENTE` (`!=`), `MENOR` (`<`), `MENOR_IGUAL` (`<=`), `MAYOR` (`>`), `MAYOR_IGUAL` (`>=`), `Y_LOGICO` (`&&`), `O_LOGICO` (`||`), `NEGACION` (`!`).
- **Otros operadores:** `AMPERSAND` (`&`), `BARRA` (`|`), `CIRCUNFLEJO` (`^`), `TILDE` (`~`), `DESP_IZQ` (`<<`), `DESP_DER` (`>>`), `PUNTO` (`.`), `FLECHA` (`->`), `INTERROGACION` (`?`), `DOS_PUNTOS` (`:`).
- **Signos y fin de archivo:** `PAREN_IZQ` (`(`), `PAREN_DER` (`)`), `LLAVE_IZQ` (`{`), `LLAVE_DER` (`}`), `CORCHETE_IZQ` (`[`), `CORCHETE_DER` (`]`), `PUNTO_Y_COMA` (`;`), `COMA` (`,`), `FIN_ARCHIVO`.

### C. Contratos exactos entre módulos Java

```java
// 1. Lo que regresa Integrante 1 (Léxico) al Pipeline
public record ResultadoLexico(
    List<Token> tokens,                // Sin espacios ni comentarios; SIEMPRE acaba en TipoToken.FIN_ARCHIVO
    List<Directiva> directivas,        // #include y #define detectados
    Set<String> cabecerasIncluidas,    // Ej: ["stdio.h", "math.h"] para Integrante 4
    List<Diagnostico> diagnosticos     // Solo Fase.LEXICO
) {}

// 2. Herramienta que crea Integrante 2 para leer tokens (la usan Integrantes 2 y 3)
public interface FlujoTokens {
    Token verActual();                                   // Mira el token actual sin avanzar (nunca null)
    Token verAdelante(int desplazamiento);               // Mira 1 o 2 tokens adelante sin avanzar
    Token avanzar();                                     // Toma el token actual y avanza al siguiente
    boolean esTipo(TipoToken tipo);                      // Revisa si el token actual es de ese tipo
    boolean coincide(TipoToken... tipos);                // Si coincide con alguno, avanza y regresa true
    Token esperar(TipoToken tipo, String mensaje);       // Si no coincide, guarda error SINTACTICO sin tronar
    void reportarError(Token en, String mensaje);        // Guarda un Diagnostico(SINTACTICO, ERROR)
    void sincronizar();                                  // Si hubo error, salta hasta ';', '}' o nueva sentencia
    boolean esFin();                                     // true si ya llegó a FIN_ARCHIVO
    List<Diagnostico> obtenerDiagnosticos();
}

// 3. Ayudante de tipos que crea Integrante 2 (lo usan Integrantes 2 y 3)
public record EspecificacionTipo(String tipoBase, int nivelPuntero, boolean esConst, boolean esUnsigned) {
    public String formateado() { /* Ej: "int", "const char*", "struct Alumno" */ }
}

public interface AnalizadorTipos {
    boolean iniciaTipo(FlujoTokens flujo);               // true si el token actual inicia un tipo (int, float, struct...)
    EspecificacionTipo analizarTipo(FlujoTokens flujo);  // Lee el tipo completo y sus '*'
}

// 4. Base de todos los nodos del árbol AST (compartida por Integrantes 2, 3 y 4)
public interface NodoAst {
    int linea();
    int columna();
    NodoAstJson aNodoJson();                             // Convierte este nodo al formato que entiende React
}
public interface NodoDeclaracion extends NodoAst {}      // Funciones, variables, structs
public interface NodoSentencia extends NodoAst {}        // if, while, for, return, bloques
public interface NodoExpresion extends NodoAst {}        // Sumas, llamadas, números, variables

// 5. Lo que expone Integrante 3 (Expresiones) para que lo llame Integrante 2
public interface AnalizadorExpresiones {
    NodoExpresion analizarExpresion();                   // Lee cualquier expresión completa (ej. en if, =, return)
    NodoExpresion analizarExpresionAsignacion();         // Lee 1 argumento en llamadas f(a, b) sin comerse la coma ','
}

// 6. Lo que regresa Integrante 2 (Sintáctico completo) al Pipeline y a Integrante 4
public record ResultadoSintactico(
    UnidadTraduccion raizAst,                            // Raíz del árbol con todas las declaraciones/funciones
    List<Diagnostico> diagnosticos                       // Solo Fase.SINTACTICO
) {}

// 7. Lo que regresa Integrante 4 (Semántico) al Pipeline
public record ResultadoSemantico(
    List<EntradaSimbolo> tablaSimbolos,                  // Todas las variables/funciones encontradas
    List<Diagnostico> diagnosticos                       // Solo Fase.SEMANTICO
) {}
```

### D. Ejemplo exacto del JSON que viaja entre Spring Boot (Integrante 1) y React (Integrante 5)

- **`GET http://localhost:8080/api/salud`** regresa: `{ "estado": "ACTIVO", "servicio": "analizador-c" }`
- **`POST http://localhost:8080/api/analizar`** recibe `{ "codigoFuente": "..." }` y regresa siempre **HTTP 200** con esta estructura (incluso si el código C tiene errores):

```json
{
  "exito": false,
  "resumen": {
    "totalTokens": 16,
    "erroresLexicos": 0,
    "erroresSintacticos": 0,
    "erroresSemanticos": 1,
    "advertencias": 0,
    "tiempoMs": 8
  },
  "directivas": [
    { "tipo": "INCLUDE", "textoOriginal": "#include <stdio.h>", "linea": 1 }
  ],
  "tokens": [
    { "indice": 0, "tipo": "PR_INT", "lexema": "int", "linea": 2, "columna": 1 }
  ],
  "ast": {
    "tipoNodo": "UnidadTraduccion",
    "etiqueta": "Programa",
    "linea": 1,
    "columna": 1,
    "atributos": { "cantidadDeclaraciones": 1 },
    "hijos": [
      {
        "tipoNodo": "DeclaracionFuncion",
        "etiqueta": "main() -> int",
        "linea": 2,
        "columna": 1,
        "atributos": { "nombre": "main", "tipoRetorno": "int", "esPrototipo": false },
        "hijos": []
      }
    ]
  },
  "tablaSimbolos": [
    {
      "nombre": "main",
      "categoria": "FUNCION",
      "tipoDato": "int",
      "ambito": "global",
      "parametros": [],
      "linea": 2,
      "columna": 5,
      "inicializada": true
    }
  ],
  "diagnosticos": [
    {
      "fase": "SEMANTICO",
      "severidad": "ERROR",
      "mensaje": "Variable 'y' no declarada",
      "linea": 4,
      "columna": 12,
      "lexema": "y"
    }
  ]
}
```

---

## 4. Fichas Individuales: Qué Debe Hacer Cada Integrante

---

### Integrante 1 — Análisis Léxico (JFlex) + Servidor Spring Boot

#### ¿En qué consiste tu parte?
Tienes dos trabajos clave:
1. **Preparar el proyecto base** (Maven + Spring Boot + paquete `model/`) y exponer la API HTTP que conecta el Frontend con el Backend.
2. **Programar el analizador léxico con JFlex:** darle reglas para cortar cualquier código C en una lista limpia de `Token`, guardando en qué línea y columna está cada uno, y avisando si hay símbolos ilegales o texto sin cerrar.

**Ejemplo visual de tu módulo léxico:**
- **Entrada:** `int x = 5; // hola`
- **Salida (`ResultadoLexico`):**
  - `tokens`: `[PR_INT("int", L1:C1), IDENTIFICADOR("x", L1:C5), ASIGNACION("=", L1:C7), LITERAL_ENTERO("5", L1:C9), PUNTO_Y_COMA(";", L1:C10), FIN_ARCHIVO("", L1:C19)]`
  - `diagnosticos`: `[]` *(el comentario `// hola` se ignora automáticamente)*.

#### Qué recibes y qué regresas
- `ServicioLexico.analizar(String codigoFuente)` -> regresa `ResultadoLexico`.
- `ServicioPipelineCompilador.analizar(String codigoFuente)` -> llama a `Léxico -> Sintáctico -> Semántico` y regresa `RespuestaAnalisis`.
- `ControladorAnalizador` (`api/`) -> expone `GET /api/salud` y `POST /api/analizar` con CORS habilitado para `http://localhost:5173`.

#### Paso a paso de qué hacer
1. **Configurar el proyecto Maven en la raíz (`pom.xml` — Java 25):**
   - Usar `spring-boot-starter-webmvc`, mantener `spring-boot-starter-test` (JUnit 5) y agregar `jflex-maven-plugin` apuntando a `src/main/jflex/AnalizadorLexicoC.flex`.
   - Configurar el empaquetado del Frontend en el mismo `.jar` (Spring Boot sirve automáticamente lo que esté en `src/main/resources/static/`): en `frontend/vite.config.ts` usar `build.outDir: '../src/main/resources/static'` (y agregar `src/main/resources/static/` y `frontend/node_modules/` al `.gitignore`).
   - Crear todas las clases de `model/` (Sección 3.A y 3.B) y crear `respuesta-ejemplo.json` para que Integrante 5 pueda empezar en React.
2. **Escribir las reglas en `AnalizadorLexicoC.flex` (en este orden exacto para evitar bugs):**
   - Activar `%line`, `%column` y `%unicode` (sumar `+1` a `yyline` y `yycolumn` porque JFlex empieza en 0 y los editores en 1).
   - **Espacios y comentarios:** Ignorar espacios/saltos de línea y `//...`. Para `/* ... */` usar un estado exclusivo `%xstate COMENTARIO`; si llega al fin de archivo sin encontrar `*/`, reportar error `LEXICO` *"Comentario multilínea sin cerrar"*.
   - **Directivas `#include` y `#define`:** Reconocer líneas que empiezan con `#include` (guardar en `directivas` y extraer el nombre como `"stdio.h"` en `cabecerasIncluidas`) y `#define` (guardar en `directivas`). No eliminar saltos de línea para que los números de línea no se desfasen.
   - **Palabras reservadas (`int`, `if`, `while`, etc.) ANTES de `IDENTIFICADOR`:** Si pones `IDENTIFICADOR` primero, JFlex nunca detectaría palabras clave.
   - **Operadores de 2 caracteres ANTES de los de 1 carácter:** Poner `==`, `!=`, `<=`, `>=`, `&&`, `||`, `++`, `--`, `+=`, `-=`, `*=`, `/=`, `%=`, `->`, `<<`, `>>` antes que `=`, `!`, `<`, `>`, `&`, `|`, `+`, `-`, `*`, `/`, `%`.
   - **Números y texto:**
     - `LITERAL_FLOTANTE` (con punto o exponente) antes de `LITERAL_ENTERO`.
     - `LITERAL_CADENA` con escapes (`\"`, `\n`) y regla de error si faltan comillas de cierre antes del salto de línea.
     - `LITERAL_CARACTER` (`'a'`, `'\n'`).
   - **Al final de todo, regla para errores (`[^]`):** Cualquier carácter no reconocido (ej. `@`, `\$`) registra un `Diagnostico(LEXICO, ERROR, ...)` y sigue leyendo sin detenerse.
3. **Crear `ServicioLexico` (Java puro):** Ejecuta el lexer de JFlex en bucle (`yylex()`), arma `List<Token>` terminando siempre en `FIN_ARCHIVO`, y regresa `ResultadoLexico`.
4. **Crear `ServicioPipelineCompilador` (Java puro):** Une tu `ServicioLexico`, el `AnalizadorSentencias` (Integrante 2 + 3) y el `AnalizadorSemantico` (Integrante 4), junta y ordena todos los errores por línea/columna, mide el tiempo y construye `RespuestaAnalisis`.
5. **Crear `api/ControladorAnalizador` y `api/ManejadorExcepcionesGlobal` (Spring Boot):** Exponer `/api/salud` y `/api/analizar`, habilitar CORS para Vite y atrapar cualquier error inesperado para responder siempre JSON válido.
6. **Crear carpeta `test-cases/`:** Juntar 15+ archivos `.c` de prueba (válidos y con errores) para probar todo el sistema al integrar.

#### Errores típicos que debes evitar
- **No meter tokens inválidos en `tokens`:** Si aparece `@`, solo guárdalo en `diagnosticos`; no se lo mandes al Sintáctico o le vas a provocar errores falsos.
- **No olvidar el token `FIN_ARCHIVO` al final** de `ResultadoLexico.tokens()`.
- **No olvidar CORS** en Spring Boot (`http://localhost:5173`), o React bloqueará las peticiones.

#### ¿Cómo pruebas tu parte tú solo?
- Crea pruebas JUnit llamando a `servicioLexico.analizar("int x = 10;")` y revisa que salgan los tipos, líneas y columnas exactas, además de probar un comentario `/*` sin cerrar y una cadena `"hola` sin cerrar.
- Levanta Spring Boot y prueba `POST http://localhost:8080/api/analizar` con Postman/Thunder Client/`curl`.

---

### Integrante 2 — Análisis Sintáctico Parte A (Estructura, Declaraciones y Sentencias)

#### ¿En qué consiste tu parte?
Tú programas la "columna vertebral" del analizador sintáctico en **Java puro** usando **descenso recursivo** (básicamente: una función Java por cada estructura de C).
Mientras Integrante 3 se encarga de las fórmulas matemáticas/expresiones (`5 + 2`, `x > 0`), tú te encargas de **las piezas grandes del código**: funciones, declaración de variables, `if / else`, `while`, `for`, `switch`, `return`, `struct` y bloques `{ ... }`.

**Ejemplo visual de tu módulo:**
- **Entrada:** Tokens de `if (x > 0) { return 1; }`
- **Qué haces tú:**
  1. Ves `PR_IF` -> llamas a tu método `analizarIf()`.
  2. Exiges `(`.
  3. Le pides a Integrante 3 la condición llamando a `analizadorExpresiones.analizarExpresion()` (él te regresa el nodo `x > 0`).
  4. Exiges `)`.
  5. Llamas a tu `analizarSentencia()` para leer `{ return 1; }`.
  6. Regresas un nodo `SentenciaIf(condicion, ramaThen, ramaElse)` que sabe convertirse a `NodoAstJson`.

#### Qué recibes y qué regresas
- **Recibes:** `List<Token>` (envuelto en tu `FlujoTokens`) y una instancia de `AnalizadorExpresiones` (Integrante 3).
- **Regresas:** `ResultadoSintactico(UnidadTraduccion raizAst, List<Diagnostico> diagnosticos)`.

#### Paso a paso de qué hacer
1. **Crear las 2 utilidades base en `parser/core/` (compartidas con Integrante 3):**
   - `FlujoTokens`: guarda la lista de tokens y un índice `actual`. Implementa `verActual()`, `verAdelante(desplazamiento)`, `avanzar()`, `esTipo(...)`, `coincide(...)`, `esperar(...)`, `reportarError(...)` y `sincronizar()`.
   - `AnalizadorTipos`: detecta si el token actual inicia un tipo (`int`, `float`, `double`, `char`, `void`, `const`, `unsigned`, `long`, `short`, `struct Nombre`) y lee la `EspecificacionTipo` completa incluyendo punteros `*`.
2. **Crear los nodos del AST de estructura en `parser/ast/`:**
   - **Prioridad 1:** `UnidadTraduccion`, `DeclaracionFuncion`, `DeclaracionParametro`, `DeclaracionVariable`, `SentenciaBloque`, `SentenciaIf`, `SentenciaWhile`, `SentenciaFor`, `SentenciaReturn`, `SentenciaExpresion`, `SentenciaVacia`, `SentenciaError`.
   - **Prioridad 2:** `DeclaracionStruct`, `SentenciaDoWhile`, `SentenciaSwitch`, `ClausulaCase`, `SentenciaBreak`, `SentenciaContinue`.
   - Cada nodo debe implementar `aNodoJson()` devolviendo un `NodoAstJson` con una `etiqueta` clara (ej. `"If"`, `"While"`, `"Variable: int x"`) y sus hijos en `hijos`.
3. **Implementar `AnalizadorSentencias` (método por estructura):**
   - **`analizarPrograma()`:** En un `while (!flujo.esFin())`, lee declaraciones globales una tras otra:
     - Si empieza con `struct Nombre {` -> `analizarDeclaracionStruct()`.
     - Si empieza con tipo (`analizadorTipos.iniciaTipo(flujo)`): lee el tipo y el nombre `IDENTIFICADOR`, luego mira el siguiente token con `flujo.verActual()`:
       - Si es `(` -> **es una función**: lee parámetros `(int a, float b)`. Si después de `)` viene `{`, lee el bloque del cuerpo; si viene `;`, es un prototipo de función.
       - Si es `=`, `,`, `[` o `;` -> **es una variable** (soporta `int x = 5;`, `int a = 1, b = 2;`, `int arr[10];`).
     - Si no coincide con nada -> reporta error sintáctico y llama `flujo.sincronizar()` para no quedarse en un bucle infinito.
   - **`analizarSentencia()`:** Decide según `flujo.verActual().tipo()`:
     - `{` -> `analizarBloque()` (lee sentencias hasta `}`).
     - `PR_IF` -> `if ( expr ) stmt` + opcional `else stmt`.
     - `PR_WHILE` -> `while ( expr ) stmt`.
     - `PR_FOR` -> `for ( inicio ; condicion ; actualizacion ) stmt` (las 3 partes son opcionales; `inicio` puede ser declaración como `int i = 0;` o expresión como `i = 0;`).
     - `PR_RETURN` -> `return` + expresión opcional + `;`.
     - **Prioridad 2:** `PR_DO` (`do stmt while (expr);`), `PR_SWITCH` (`switch (expr) { case ...: default: }`), `PR_BREAK` (`break;`), `PR_CONTINUE` (`continue;`).
     - `;` -> `SentenciaVacia`.
     - Si `analizadorTipos.iniciaTipo(flujo)` -> declaración de variable local.
     - Cualquier otra cosa -> `SentenciaExpresion`: llama `analizadorExpresiones.analizarExpresion()` y exige `;`.
4. **Recuperación de errores (`sincronizar()`):** Si falta un `;` o hay basura en una línea, salta tokens hasta encontrar `;`, `}` o una palabra de nueva sentencia (`if`, `while`, `for`, `return`, `int`, etc.) para seguir analizando el resto del archivo.

#### Errores típicos que debes evitar
- **Bucle infinito:** En cualquier `while (!flujo.esFin())`, asegúrate de avanzar al menos 1 token cuando hay un error (eso lo resuelve `sincronizar()`).
- **No analizar tú las operaciones:** Nunca intentes parsear `x + 1` o `a < b` a mano dentro de `analizarIf` o `analizarDeclaracionVariable`; llama siempre a `analizadorExpresiones.analizarExpresion()`.
- **En `for (int i = 0; ...)`:** Si `inicio` es una declaración `int i = 0;`, recuerda que `analizarDeclaracionVariable` ya consume el `;`, no pidas otro `;` extra.

#### ¿Cómo pruebas tu parte tú solo?
- Mientras Integrante 3 termina, créate en tus tests una clase chiquita falsa `AnalizadorExpresionesFalso` que solo lee 1 token (`IDENTIFICADOR` o `LITERAL_ENTERO`).
- Escribe tests JUnit armando listas de `Token` en memoria para probar: una función `main`, un `if/else`, un `for`, un `;` faltante (verificando que reporte el error y siga leyendo la siguiente línea).

---

### Integrante 3 — Análisis Sintáctico Parte B (Expresiones y Precedencia)

#### ¿En qué consiste tu parte?
Tú programas en **Java puro** el analizador de **expresiones** (`AnalizadorExpresiones`) usando **descenso recursivo tradicional** (una cadena de métodos ordenados por prioridad de operadores).
En C, una expresión es cualquier cosa que produce un valor: `5`, `x`, `a + b * c`, `x = y + 1`, `arr[i]`, `suma(2, 3)`, `x > 0 && y < 10`.

**¿Por qué van en cadena los métodos?**
Para respetar la jerarquía de operaciones (que `1 + 2 * 3` se agrupe como `1 + (2 * 3)` y NO como `(1 + 2) * 3`).
La regla es súper mecánica: **los operadores de MENOR prioridad se evalúan primero y llaman a los de MAYOR prioridad**, así los de mayor prioridad quedan más abajo en el árbol (se ejecutan primero).

**Ejemplo visual de tu módulo:**
- **Entrada:** Tokens de `1 + 2 * 3`
- **Salida (`NodoExpresion`):**
  ```text
  ExpresionBinaria("+")
   ├── ExpresionLiteral("1")
   └── ExpresionBinaria("*")
        ├── ExpresionLiteral("2")
        └── ExpresionLiteral("3")
  ```

#### Qué recibes y qué regresas
- **Recibes:** `FlujoTokens` y `AnalizadorTipos` (hechos por Integrante 2).
- **Expones dos métodos:**
  - `NodoExpresion analizarExpresion()`
  - `NodoExpresion analizarExpresionAsignacion()` (igual, pero sin comerse comas `,` para las listas de argumentos como `suma(a, b)`).

#### Paso a paso de qué hacer
1. **Crear los nodos de expresión en `parser/ast/`:**
   - **Prioridad 1:** `ExpresionBinaria`, `ExpresionUnaria`, `ExpresionAsignacion`, `ExpresionLlamada`, `ExpresionIdentificador`, `ExpresionLiteral`, `ExpresionError`.
   - **Prioridad 2:** `ExpresionTernaria`, `ExpresionIndice`, `ExpresionMiembro` (`.` y `->`), `ExpresionCast`, `ExpresionSizeof`.
   - Implementar `aNodoJson()` en cada clase para que React muestre el árbol limpio (ej. `ExpresionBinaria` con `etiqueta = "Op (+)"` y sus 2 hijos).
2. **Programar la cadena de métodos en `AnalizadorExpresiones` (en este orden exacto, de menor a mayor prioridad):**
   - **Truco clave (patrón repetible):**
     - Si el operador agrupa de **izquierda a derecha** (casi todos: `+ - * / == && ||`): usas un **bucle `while`**:
       ```text
       izquierda = siguienteNivel()
       while (flujo.coincide(OPERADORES_DE_ESTE_NIVEL)) {
           op = operadorConsumido
           derecha = siguienteNivel()
           izquierda = new ExpresionBinaria(op, izquierda, derecha)
       }
       return izquierda
       ```
     - Si el operador agrupa de **derecha a izquierda** (`=`, `+=`, `?:`, unarios `-x`, `!x`): haces una **llamada recursiva** al mismo método.
   - **Lista exacta de métodos (empieza implementando los de Prioridad 1 y luego intercalas los de Prioridad 2):**
     1. `analizarExpresion()` -> llama a `analizarExpresionAsignacion()`.
     2. `analizarExpresionAsignacion()` -> llama a `analizarTernaria()`; si sigue `=` (Prioridad 2: `+= -= *= /= %=`), llama recursivamente a `analizarExpresionAsignacion()` -> `ExpresionAsignacion`.
     3. `analizarTernaria()` *(Prioridad 2)* -> llama a `analizarOLogico()`; si sigue `?`, lee `analizarExpresion()`, exige `:`, lee `analizarTernaria()` -> `ExpresionTernaria`.
     4. `analizarOLogico()` -> bucle `while` con `||`, llamando a `analizarYLogico()`.
     5. `analizarYLogico()` -> bucle `while` con `&&`, llamando a `analizarOBits()` (o directo a `analizarIgualdad()` en Prioridad 1).
     6. `analizarOBits()` (`|`) -> `analizarXorBits()` (`^`) -> `analizarYBits()` (`&`) *(Nivel 3 — solo 1 bucle `while` cada uno)*.
     7. `analizarIgualdad()` -> bucle `while` con `==`, `!=`, llamando a `analizarRelacional()`.
     8. `analizarRelacional()` -> bucle `while` con `<`, `<=`, `>`, `>=`, llamando a `analizarDesplazamiento()` (o directo a `analizarAditiva()` en Prioridad 1).
     9. `analizarDesplazamiento()` (`<<`, `>>`) *(Nivel 3)* -> llama a `analizarAditiva()`.
     10. `analizarAditiva()` -> bucle `while` con `+`, `-`, llamando a `analizarMultiplicativa()`.
     11. `analizarMultiplicativa()` -> bucle `while` con `*`, `/`, `%`, llamando a `analizarUnaria()`.
     12. `analizarUnaria()`:
         - Si hay `+`, `-`, `!`, `~`, `*`, `&`, `++`, `--` -> consume y llama recursivamente `analizarUnaria()` -> `ExpresionUnaria`.
         - *(Prioridad 2)* Si hay `sizeof` -> lee `sizeof(tipo)` o `sizeof(expr)` -> `ExpresionSizeof`.
         - *(Prioridad 2)* **Cast `(float)x` vs. paréntesis `(x + 1)`:** Si `verActual()` es `(` **y** `verAdelante(1)` inicia un tipo (`analizadorTipos.iniciaTipo`), lee `(`, `EspecificacionTipo`, `)`, `analizarUnaria()` -> `ExpresionCast`. Si no, pasa a `analizarPostfija()`.
     13. `analizarPostfija()`:
         - Lee `expr = analizarPrimaria()`.
         - Luego un `while` mientras el siguiente token sea:
           - `(` -> llamada a función: lee argumentos con `analizarExpresionAsignacion()` separados por `,` hasta `)` -> `ExpresionLlamada`.
           - `[` *(Prioridad 2)* -> acceso a arreglo: lee índice con `analizarExpresion()`, exige `]` -> `ExpresionIndice`.
           - `.` o `->` *(Prioridad 2)* -> acceso a miembro de struct: exige `IDENTIFICADOR` -> `ExpresionMiembro`.
           - `++` o `--` *(Prioridad 2)* -> `ExpresionUnaria` postfija.
     14. `analizarPrimaria()`:
         - Si es número, carácter o cadena -> `ExpresionLiteral`.
         - Si es `IDENTIFICADOR` -> `ExpresionIdentificador`.
         - Si es `(` -> lee `analizarExpresion()`, exige `)`, regresa esa expresión.
         - Si no es ninguno de los anteriores -> reporta error con `flujo.reportarError(...)` y regresa `new ExpresionError(...)`.

#### Errores típicos que debes evitar
- **NUNCA regreses `null`:** Si la expresión viene rota (ej. `x = 5 + ;`), reporta el error y regresa `new ExpresionError(...)`. Si regresas `null`, harás que fallen Integrante 2 y 4 con `NullPointerException`.
- **No comerte el `;` ni el `)` final de un `if`:** Tu módulo termina exactamente donde acaba la expresión; el `;` o `)` lo consume Integrante 2.
- **No olvides que `-`, `*` y `&` pueden ser unarios (`-5`, `*p`, `&x`) o binarios (`a - b`, `a * b`, `a & b`):** Al tenerlos en `analizarUnaria()` y también en los niveles binarios, ambos funcionan automáticamente.

#### ¿Cómo pruebas tu parte tú solo?
- Crea pruebas JUnit armando listas de `Token` directamente (sin necesitar a JFlex ni a Integrante 2) y verifica:
  - `1 + 2 * 3` -> la raíz debe ser `+` y su hijo derecho `*`.
  - `10 - 3 - 2` -> la raíz debe ser `-` con `2` a la derecha (no `10 - (3 - 2)`).
  - `a = b = 5` -> la raíz debe ser `=` con `a` a la izquierda y `(b = 5)` a la derecha.
  - `foo(a + 1, b)` -> `ExpresionLlamada` con 2 argumentos.
  - `5 + ;` -> 1 error sintáctico y regresa `ExpresionError` sin lanzar excepciones.

---

### Integrante 4 — Análisis Semántico y Tabla de Símbolos

#### ¿En qué consiste tu parte?
Cuando el Sintáctico termina, ya sabemos que el código C "está bien escrito en gramática", pero todavía puede tener errores de **sentido lógico** (por ejemplo: usar una variable que nunca declaraste, sumar un número con `void`, llamar a una función con 5 argumentos cuando solo recibe 2, o poner `break;` fuera de un ciclo).

Tú recorres en **Java puro** el árbol AST que te entrega el Sintáctico, vas llenando la **Tabla de Símbolos** conforme entras y sales de cada bloque `{ ... }`, y revisas las reglas de tipos y uso válido.

**Ejemplo visual de tu módulo:**
- **Entrada:** AST de:
  ```c
  int main() {
      int a = 10;
      b = a + 1;
      return 0;
  }
  ```
- **Salida (`ResultadoSemantico`):**
  - `tablaSimbolos`: `[main (FUNCION, int, global), a (VARIABLE, int, main)]`
  - `diagnosticos`: `[Diagnostico(SEMANTICO, ERROR, "Variable 'b' no declarada", L3:C5, "b")]`

#### Qué recibes y qué regresas
- **Recibes:** `UnidadTraduccion raizAst` (el árbol de Integrantes 2 y 3) y `Set<String> cabecerasIncluidas` (los `#include` que encontró Integrante 1, ej. `"stdio.h"`).
- **Regresas:** `ResultadoSemantico(List<EntradaSimbolo> tablaSimbolos, List<Diagnostico> diagnosticos)`.

#### Paso a paso de qué hacer
1. **Crear `Ambito` y `TablaSimbolos` (`semantic/`):**
   - Cada `Ambito` tiene un nombre (`"global"`, `"main"`, `"main > if#1"`), una referencia `padre` al ámbito que lo contiene, y un `Map<String, InfoSimbolo>` de lo declarado ahí.
   - `entrarAmbito(nombre)` crea un ámbito hijo y lo vuelve el actual; `salirAmbito()` regresa al `padre`.
   - `declarar(simbolo)`:
     - Si el nombre ya existe **en el ámbito actual** -> regresa `false` (tú reportas error *"Redeclaración de '...'"*).
     - Si no existe en el actual (aunque exista en el padre) -> lo guarda ahí **y además lo agrega a una lista histórica** `todosLosSimbolos` para exportarla al Frontend al final.
   - `buscar(nombre)`: busca en el ámbito actual; si no está, sube a `padre` hasta llegar a `global`.
2. **Precargar funciones comunes de C (muy importante para que `printf`/`scanf` no marquen error):**
   - Al iniciar el análisis, registra en `global` funciones predefinidas según `cabecerasIncluidas` (y precarga `printf`/`scanf` siempre o cuando exista `stdio.h`):
     - `stdio.h`: `printf`, `scanf` (marcarlas como `variadica = true` para que acepten cualquier cantidad de argumentos), `puts`, `getchar`, `putchar`.
     - `stdlib.h`: `malloc`, `free`, `exit`, `atoi`, `abs`.
     - `string.h`: `strlen`, `strcpy`, `strcmp`, `strcat`.
     - `math.h`: `sqrt`, `pow`, `sin`, `cos`, `fabs`.
3. **Recorrer el AST en 2 pasadas sobre el nivel global:**
   - **Pasada 1:** Registra primero todos los `DeclaracionStruct`, prototipos y cabeceras de `DeclaracionFuncion` en `global`. Así, si `main()` llama a `suma()` y `suma()` está escrita más abajo, no marca error falso. (Si hay prototipo + definición con el mismo nombre, solo verifica que coincidan en retorno y parámetros).
   - **Pasada 2:** Recorre el cuerpo de cada función: abre un ámbito con el nombre de la función, declara sus parámetros y analiza todas sus sentencias.
4. **Reglas a verificar (en orden de prioridad):**
   - **Prioridad 1 (indispensables):**
     1. **Variable o función no declarada:** Al ver un `ExpresionIdentificador` o `ExpresionLlamada`, llamar `tablaSimbolos.buscar(nombre)`. Si no existe -> `Diagnostico(SEMANTICO, ERROR, ...)`.
     2. **Redeclaración en el mismo bloque:** Al ver un `DeclaracionVariable` o `DeclaracionFuncion` repetido en el mismo ámbito -> `ERROR`.
     3. **Tipos básicos en expresiones y asignaciones:** Crear un método `String inferirTipo(NodoExpresion expr)` que regresa `"int"`, `"float"`, `"double"`, `"char"`, `"char*"`, `"void"` o `"DESCONOCIDO"`.
        - En `int`/`float`/`double`/`char` la aritmética es válida (si mezclas `int + float`, el resultado es `float`).
        - Prohibir operar con `void` o asignar un `struct`/cadena incompatible a un número.
     4. **Llamadas a función (`ExpresionLlamada`):** Verificar que el nombre sea una función; si no es `variadica`, revisar que el número de argumentos coincida con el número de parámetros.
     5. **Retornos (`SentenciaReturn`):** Guardar el tipo de retorno de la función actual. Si es `void` y hay `return 5;` -> `ERROR`. Si es `int` y hay `return;` vacío o regresa un tipo incompatible -> `ERROR`.
   - **Prioridad 2 (para C más completo):**
     6. **Lado izquierdo válido en asignaciones (`lvalue`):** En `ExpresionAsignacion`, el lado izquierdo solo puede ser variable, arreglo `a[i]`, campo `s.x` o puntero `*p` (y no `const`). Prohibir cosas como `5 = x;` o `(a + b) = 3;`.
     7. **`break` y `continue` en su lugar:** Llevar dos contadores `nivelCiclo` y `nivelSwitch`. Si ves `break` con ambos en 0 -> `ERROR`. Si ves `continue` con `nivelCiclo == 0` -> `ERROR`.
     8. **Operador `%`:** Solo permitido entre enteros (`int`/`char`), no `float`.
     9. **Arreglos y structs:** En `a[i]`, verificar que `i` sea entero y `a` sea arreglo o puntero. En `s.campo` o `p->campo`, verificar que el campo exista en el `struct`.

#### Errores típicos que debes evitar
- **Errores en cascada:** Si una variable `x` no está declarada, reporta 1 error y regresa el tipo `"DESCONOCIDO"`. Cuando otra operación reciba `"DESCONOCIDO"`, **no** reportes otro error de tipos por culpa del mismo fallo.
- **Nodos de error del parser:** Si te topas con `ExpresionError` o `SentenciaError`, simplemente ignóralos sin reportar error semántico (el sintáctico ya avisó de ese problema).
- **Borrar símbolos al salir de un bloque:** Al hacer `salirAmbito()` los quitas de la búsqueda activa, pero **consérvalos en la lista final `tablaSimbolos`** para que el usuario los pueda ver en React.

#### ¿Cómo pruebas tu parte tú solo?
- En pruebas JUnit, construye a mano una pequeña `UnidadTraduccion` (con 1 función `main` y 2-3 sentencias) sin esperar a los demás, y comprueba que detecte: variable no declarada, variable repetida, `break` fuera de ciclo, `5 = x`, y argumentos faltantes en llamada.

---

### Integrante 5 — Frontend Completo (React + TypeScript + Vite)

#### ¿En qué consiste tu parte?
Tú construyes la aplicación web en **React + TypeScript + Vite** que verá el profesor en la demostración. No necesitas programar lógica de compiladores: solo envías el código C al servidor Java (`POST /api/analizar`) y muestras en pantalla de forma clara y organizada el JSON que te responde.

**Cómo se debe ver la pantalla (layout de 2 columnas):**
- **Arriba (Barra de herramientas + Resumen):**
  - Indicador de conexión al servidor Java (verde/rojo usando `GET /api/salud`).
  - Botón **"Cargar archivo .c"** (fundamental para cargar en 2 segundos el archivo del profesor), menú desplegable de 3-4 ejemplos C precargados y botón grande **"Analizar"**.
  - Tarjetas resumen: Estado (`Sin errores` / `Con errores`), Total de Tokens, Errores Léxicos, Errores Sintácticos, Errores Semánticos y tiempo en `ms`.
- **Izquierda (Editor de código C):**
  - Caja de código con números de línea sincronizados al scroll.
  - Resaltado en rojo suave de las líneas que tengan error, y resaltado destacado cuando el usuario hace clic en un error, token o nodo del árbol.
- **Derecha (Pestañas de resultados + Consola de errores):**
  - **Pestaña 1 — Tokens (Léxico):** Lista de directivas (`#include`/`#define`) + tabla con buscador por texto y filtro por `TipoToken` (columnas: `#`, `Tipo`, `Lexema`, `Línea`, `Columna`).
  - **Pestaña 2 — Árbol AST (Sintáctico):** **Árbol colapsable recursivo** con botones *"Expandir todo"* y *"Colapsar todo"*. Cada fila muestra flecha `▶ / ▼`, tipo de nodo, etiqueta legible, atributos y `Línea:Columna`.
  - **Pestaña 3 — Tabla de Símbolos (Semántico):** Tabla filtrable por `ambito` y por categoría (`FUNCION`, `VARIABLE`, `PARAMETRO`, `STRUCT`, `ARREGLO`).
  - **Consola de Diagnósticos (abajo o Pestaña 4):** Lista de errores y advertencias con filtros (`Todos`, `Léxicos`, `Sintácticos`, `Semánticos`). Al hacer clic en cualquier error, se resalta esa línea en el editor.

#### Contratos que consumes (exactos del Backend)
- **`src/types/analisis.ts`:** Interfaces TypeScript exactas al JSON de la Sección 3.D (`RespuestaAnalisis`, `Token`, `NodoAstJson`, `EntradaSimbolo`, `Diagnostico`, `Directiva`, `ResumenAnalisis`).
- **`src/services/apiAnalizador.ts`:**
  - `verificarSalud(): Promise<boolean>`
  - `analizarCodigo(codigoFuente: string): Promise<RespuestaAnalisis>`
  - Llamar siempre a rutas relativas **`/api/salud`** y **`/api/analizar`** (así funciona tanto en desarrollo usando `server.proxy` en `vite.config.ts` hacia `http://localhost:8080`, como empaquetado dentro del mismo `.jar` de Spring Boot en `http://localhost:8080`).
  - Usar `.env.development` con `VITE_USAR_MOCK=true` al inicio (cambiando a `false` en cuanto Spring Boot esté listo).

#### Paso a paso de qué hacer
1. **Crear proyecto Vite dentro de la raíz del repo (`frontend/`):** `npm create vite@latest frontend -- --template react-ts`, configurar en `frontend/vite.config.ts` el proxy de desarrollo (`server: { proxy: { '/api': 'http://localhost:8080' } }`) y la salida de compilación (`build: { outDir: '../src/main/resources/static', emptyOutDir: true }`), más `src/types/analisis.ts`, `src/mocks/respuesta-ejemplo.json` y `src/services/apiAnalizador.ts`.
2. **Armar `App.tsx` con el estado principal:** `codigoFuente`, `resultado`, `pestanaActiva`, `lineaResaltada`, `analizando`, `servidorActivo`, `errorConexion`.
3. **Prioridad 1 (lo básico funcionando):**
   - `BarraSuperior` (cargar `.c` con `<input type="file" accept=".c,.h,.txt" />` + `file.text()`, botón Analizar, ejemplos).
   - `BarraResumen` + `PanelEditorCodigo` (con números de línea).
   - `TablaTokens` + `ConsolaDiagnosticos`.
4. **Prioridad 2 (las vistas estrella):**
   - **`VisorArbolAst` (Árbol colapsable recursivo):**
     - Crea un subcomponente `FilaNodoAst` que recibe `{ nodo: NodoAstJson, profundidad: number, senalExpansion, alSeleccionarLinea }`.
     - Si `nodo.hijos.length > 0`, muestra botón `▶`/`▼` que alterna `abierto` y renderiza `nodo.hijos.map(hijo => <FilaNodoAst ... profundidad={profundidad + 1} />)` con sangría proporcional a `profundidad`.
     - Para *"Expandir todo / Colapsar todo"*, pasa desde `VisorArbolAst` un objeto `{ modo: 'expandir' | 'colapsar', contador: number }` y un `useEffect` en `FilaNodoAst` que sincroniza `abierto`.
   - `VistaTablaSimbolos` con filtros por ámbito y categoría.
   - Clic en filas de errores/tokens/nodos para resaltar `lineaResaltada` en el editor.

#### Errores típicos que debes evitar
- **Asumir que `ast` o `tokens` nunca vienen vacíos:** Maneja bien el estado inicial (`resultado === null`) y listas vacías (ej. *"Sin errores encontrados"* en verde).
- **No manejar servidor apagado:** Si `fetch` falla porque Spring Boot no está corriendo, muestra un aviso claro arriba en vez de romper la página.

#### ¿Cómo pruebas tu parte tú solo?
- Trabaja primero con `VITE_USAR_MOCK=true` usando un `respuesta-ejemplo.json` que tenga un AST de 4 niveles y errores de las 3 fases. Prueba subir un `.c` desde tu computadora, filtrar tokens, expandir/colapsar todo el árbol y hacer clic en los errores.

---

## 5. Alcance de Lenguaje C por Niveles (Qué hacer primero)

**Regla:** Todo el equipo completa primero el **Nivel 1** y lo integra de punta a punta antes de agregar cosas del Nivel 2.

| Nivel | Prioridad | Construcciones de C a soportar |
| :--- | :--- | :--- |
| **Nivel 1 (Indispensable)** | 1º | Comentarios (`//`, `/* */`), `#include` y `#define` simples, tipos `int`, `float`, `double`, `char`, `void`, declaraciones de variables con/sin inicialización, funciones con parámetros y `return`, bloques `{}`, `if / else if / else`, `while`, `for`, llamadas a función (`printf`/`scanf` precargados), operaciones aritméticas, relacionales, lógicas y asignación `=`. |
| **Nivel 2 (C estándar)** | 2º | `do-while`, `switch / case / default`, `break` y `continue`, declaraciones múltiples (`int a = 1, b = 2;`), prototipos de funciones, arreglos 1D/2D (`int a[10]`, `a[i]`), operadores compuestos (`+= -= *= /= %=`), `++`/`--` (prefijo y postfijo), operador ternario `?:`, punteros básicos (`int *p`, `&x`, `*p`), `struct` básico y acceso `.` / `->`, `const`/`unsigned`/`long`/`short`, casts `(tipo)expr`, `sizeof(...)`, escapes en char/string (`\n`, `\"`). |
| **Nivel 3 (Extras)** | 3º | Operadores bitwise (`& | ^ ~ << >>`), literales hexadecimales/científicos (`0xFF`, `1.5e-3`), `typedef` simple, inicializadores de arreglos `{1, 2, 3}`, operador coma en `for`, expansión simple de `#define` de constantes. |

---

## 6. Carpetas del Repositorio y Reglas de Git (Para no pisarnos archivos)

```text
Compilador-C/
├── pom.xml                        # Integrante 1 (Java 25 + Spring Boot Web + JFlex + JUnit 5)
├── mvnw / mvnw.cmd
├── src/
│   ├── main/
│   │   ├── jflex/                 # Integrante 1 (AnalizadorLexicoC.flex)
│   │   ├── resources/
│   │   │   ├── application.properties
│   │   │   └── static/            # Generado por Vite al compilar React -> entra al mismo .jar (ignorado en Git)
│   │   └── java/com/compilador/c/
│   │       ├── CApplication.java  # Punto de entrada Spring Boot
│   │       ├── model/             # Compartido (NO modificar sin avisar al grupo)
│   │       ├── api/               # Integrante 1 (ÚNICO paquete con Spring Boot)
│   │       ├── lexer/             # Integrante 1 (ServicioLexico, ResultadoLexico, ServicioPipelineCompilador)
│   │       ├── parser/
│   │       │   ├── core/          # Integrante 2 (FlujoTokens, AnalizadorTipos, EspecificacionTipo)
│   │       │   ├── ast/           # Integrantes 2 (sentencias/decl.) y 3 (expresiones)
│   │       │   ├── AnalizadorSentencias.java   # Integrante 2
│   │       │   └── AnalizadorExpresiones.java  # Integrante 3
│   │       └── semantic/          # Integrante 4 (Ambito, TablaSimbolos, AnalizadorSemantico, ResultadoSemantico)
│   └── test/java/com/compilador/c/ # Pruebas JUnit individuales (cada uno prueba su módulo)
├── frontend/                      # Integrante 5 (React + TypeScript + Vite)
│   ├── vite.config.ts             # Proxy /api -> localhost:8080 en dev + build hacia static/ para el .jar
│   └── src/
│       ├── types/                 # analisis.ts
│       ├── services/              # apiAnalizador.ts (usa rutas relativas /api/analizar y /api/salud)
│       ├── mocks/                 # respuesta-ejemplo.json
│       └── components/            # BarraSuperior, BarraResumen, PanelEditorCodigo, TablaTokens, VisorArbolAst, VistaTablaSimbolos, ConsolaDiagnosticos
└── test-cases/                    # Archivos .c de prueba (válidos y con errores)
```

> [!TIP]
> **Cómo se genera el `.jar` final único (Backend + Frontend juntos):**
> 1. En `frontend/`: correr `npm run build` (deja el HTML/JS/CSS compilado en `src/main/resources/static/`).
> 2. En la raíz del proyecto: correr `./mvnw clean package`.
> 3. Ejecutar `java -jar target/c-0.0.1-SNAPSHOT.jar` y abrir `http://localhost:8080` en el navegador.

### 3 reglas simples de Git
1. **Cada quien trabaja en su rama:** `feat/lexer-api`, `feat/parser-stmts`, `feat/parser-exprs`, `feat/semantic`, `feat/frontend`. Nadie sube código a medias directo a `main`.
2. **Integrar en `dev` en dos momentos clave:** al terminar el **Nivel 1** (para verificar que ya corre completo de Frontend a Backend) y al terminar el **Nivel 2**.
3. **Avisar antes de tocar `model/`:** Si alguien necesita agregar un campo o un `TipoToken`, lo acuerda primero por chat con el equipo.

---

## 7. Checklist de Pruebas Finales (Cuando todo esté integrado)

Antes de dar el proyecto por terminado, pasen estos archivos `.c` por la interfaz web y verifiquen que **nunca se caiga el servidor (`HTTP 500`)**:

- **Programas C válidos (deben terminar con `0` errores y mostrar tokens, AST y tabla de símbolos):**
  1. `Hola mundo` con `#include <stdio.h>` y `printf`.
  2. Factorial o Fibonacci recursivo (función llamándose a sí misma).
  3. Ordenamiento burbuja con arreglos, `for` anidados e `if`.
  4. Menú interactivo con `do-while` y `switch / case / default / break`.
  5. Programa con `struct`, punteros (`*`, `&`, `->`), `++`/`+=` y prototipo de función antes de `main`.
- **Programas C con errores intencionales (deben reportar la fase, línea y columna exactas):**
  - **Léxicos:** carácter ilegal (`@`, `\$`), texto sin cerrar (`"hola`), comentario `/*` sin cerrar.
  - **Sintácticos:** `;` faltante, `)` o `}` sin cerrar, `else` sin `if`, operación incompleta (`x = 5 + ;`) — comprobando que el analizador siga leyendo las líneas de abajo.
  - **Semánticos:** variable no declarada, variable repetida en el mismo bloque, `5 = x;`, llamada con argumentos de más o de menos, `return 1;` en función `void`, `break;` fuera de ciclo/`switch`.
