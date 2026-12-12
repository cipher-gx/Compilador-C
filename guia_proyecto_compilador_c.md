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
- **Token:** Una "ficha" del código con categoría y posición. Ej.: `KW_INT` para `int`, `IDENTIFIER` para `x`, `INT_LITERAL` para `5`.
- **Lexema:** El texto exacto que escribió el usuario para ese token (ej. `"main"`, `"5"`, `"=="`).
- **AST (Árbol de Sintaxis Abstracta):** Un árbol de objetos que representa la estructura del código (una función contiene sentencias; una suma tiene hijo izquierdo y derecho).
- **Tabla de Símbolos:** Una lista/directorio de todas las variables, parámetros, funciones y structs declarados, indicando su tipo (`int`, `float`, etc.) y dónde existen.
- **Ámbito (Scope):** El bloque `{ ... }` donde vive una variable (ej. `global` o dentro de `main`). Dos variables con el mismo nombre no pueden repetirse en el mismo ámbito.
- **Diagnóstico (Diagnostic):** Un error o advertencia con fase (`LEXICAL`, `SYNTAX`, `SEMANTIC`), mensaje, línea y columna.

---

## 2. Reparto General y Stack del Equipo

- **Backend:** Java + Maven + Spring Boot + JFlex (solo para Léxico).
- **Importante sobre Spring Boot:** Solo el paquete `api/` usa Spring Boot. **Los integrantes 2, 3 y 4 programan en Java normal (Java puro)**, sin anotaciones ni configuración de Spring.
- **Frontend:** React + TypeScript + Vite (árbol AST colapsable).

| Integrante | Tu rol en una frase | Qué te llega | Qué debes entregar | Carpetas que tocas |
| :--- | :--- | :--- | :--- | :--- |
| **Integrante 1** | Cortar el texto en tokens (JFlex) y levantar el servidor Spring Boot | Texto crudo en C (`String`) | `LexResult` + API HTTP (`AnalysisResponse` en JSON) | `backend/pom.xml`, `jflex/`, `api/`, `lexer/`, `test-cases/` |
| **Integrante 2** | Validar estructura del programa (funciones, variables, `if`, `while`, `for`) | `TokenStream` (lista de tokens) | `ParseResult` (el árbol `TranslationUnit` + errores sintácticos) | `parser/core/`, `parser/ast/` (sentencias/decl.), `StatementParser.java` |
| **Integrante 3** | Validar operaciones y fórmulas (`a + b * c`, `f(x)`, `arr[i]`) | `TokenStream` + `TypeParser` | `ExprNode` (nodos de expresión para meter al árbol) | `parser/ast/` (expresiones), `ExpressionParser.java` |
| **Integrante 4** | Revisar lógica/tipos y armar la Tabla de Símbolos | Árbol `TranslationUnit` + `#include` detectados | `SemanticResult` (Tabla de Símbolos + errores semánticos) | `semantic/` |
| **Integrante 5** | Página web para subir/escribir C y mostrar los resultados | `AnalysisResponse` (JSON del servidor) | Interfaz completa en React + TypeScript | `frontend/` |

---

## 3. Contratos Compartidos (Lo que conecta el trabajo de todos)

> [!IMPORTANT]
> **Paso 0 antes de programar:** El Integrante 1 sube a `main` las clases del paquete `model/` y un archivo `mock-response.json`. **Nadie cambia los nombres de estos campos sin avisar al equipo**, así cuando juntemos las 5 partes todo compila y se conecta sin errores.

### A. Clases compartidas en `backend/.../model/` (Java puro)

Estas son las "cajitas de datos" que todos usan para pasarse información:

```java
// Fases y gravedad de un problema
public enum Phase { LEXICAL, SYNTAX, SEMANTIC }
public enum Severity { ERROR, WARNING }

// Un error o advertencia (todas las fases regresan esto)
public record Diagnostic(
    Phase phase,
    Severity severity,
    String message,
    int line,
    int column,
    String lexeme
) {}

// Una ficha (token) generada por JFlex
public record Token(
    int index,
    TokenType type,
    String lexeme,
    int line,
    int column
) {}

// Una directiva como #include <stdio.h> o #define MAX 10
public record Directive(
    String type,   // "INCLUDE" | "DEFINE" | "OTHER"
    String raw,
    int line
) {}

// Nodo genérico del AST listo para enviarse a React y dibujarse como árbol colapsable
public record AstJsonNode(
    String nodeType,                 // Ej: "FunctionDecl", "IfStmt", "BinaryExpr"
    String label,                    // Texto amigable: Ej: "main() -> int", "Suma (+)"
    int line,
    int column,
    Map<String, Object> attributes,  // Datos extra: Ej: {"operator": "+", "returnType": "int"}
    List<AstJsonNode> children       // Sub-nodos hijos
) {}

// Fila de la Tabla de Símbolos
public enum SymbolKind { FUNCTION, VARIABLE, PARAM, STRUCT, ARRAY }

public record SymbolEntry(
    String name,
    SymbolKind kind,
    String dataType,       // Ej: "int", "float*", "int[10]", "struct Alumno"
    String scope,          // Ej: "global", "main", "main > for#1"
    List<String> params,   // Solo en FUNCTION (ej. ["int", "float"]); lista vacía en el resto
    int line,
    int column,
    boolean initialized
) {}

// Contadores para la barra superior en React
public record AnalysisSummary(
    int tokenCount,
    int lexicalErrors,
    int syntaxErrors,
    int semanticErrors,
    int warnings,
    long elapsedMs
) {}

// Lo que React envía al Backend
public record AnalysisRequest(String sourceCode) {}

// Lo que el Backend regresa a React (Spring Boot lo convierte a JSON automáticamente)
public record AnalysisResponse(
    boolean success,                  // true si hubo 0 errores (léxicos + sintácticos + semánticos)
    AnalysisSummary summary,
    List<Directive> directives,
    List<Token> tokens,
    AstJsonNode ast,
    List<SymbolEntry> symbolTable,
    List<Diagnostic> diagnostics
) {}
```

### B. Lista cerrada de `TokenType` (los nombres exactos de todas las fichas)
- **Palabras de tipos:** `KW_INT`, `KW_FLOAT`, `KW_DOUBLE`, `KW_CHAR`, `KW_VOID`, `KW_SHORT`, `KW_LONG`, `KW_UNSIGNED`, `KW_SIGNED`, `KW_CONST`, `KW_STRUCT`, `KW_TYPEDEF`.
- **Palabras de control:** `KW_IF`, `KW_ELSE`, `KW_WHILE`, `KW_DO`, `KW_FOR`, `KW_SWITCH`, `KW_CASE`, `KW_DEFAULT`, `KW_BREAK`, `KW_CONTINUE`, `KW_RETURN`, `KW_SIZEOF`.
- **Nombres y valores:** `IDENTIFIER`, `INT_LITERAL`, `FLOAT_LITERAL`, `CHAR_LITERAL`, `STRING_LITERAL`.
- **Aritméticos e incremento:** `PLUS` (`+`), `MINUS` (`-`), `STAR` (`*`), `SLASH` (`/`), `PERCENT` (`%`), `PLUS_PLUS` (`++`), `MINUS_MINUS` (`--`).
- **Asignación:** `ASSIGN` (`=`), `PLUS_ASSIGN` (`+=`), `MINUS_ASSIGN` (`-=`), `STAR_ASSIGN` (`*=`), `SLASH_ASSIGN` (`/=`), `PERCENT_ASSIGN` (`%=`).
- **Comparación y lógicos:** `EQ` (`==`), `NEQ` (`!=`), `LT` (`<`), `LTE` (`<=`), `GT` (`>`), `GTE` (`>=`), `AND_AND` (`&&`), `OR_OR` (`||`), `BANG` (`!`).
- **Otros operadores:** `AMP` (`&`), `PIPE` (`|`), `CARET` (`^`), `TILDE` (`~`), `SHL` (`<<`), `SHR` (`>>`), `DOT` (`.`), `ARROW` (`->`), `QUESTION` (`?`), `COLON` (`:`).
- **Signos y fin de archivo:** `LPAREN` (`(`), `RPAREN` (`)`), `LBRACE` (`{`), `RBRACE` (`}`), `LBRACKET` (`[`), `RBRACKET` (`]`), `SEMICOLON` (`;`), `COMMA` (`,`), `EOF`.

### C. Contratos exactos entre módulos Java

```java
// 1. Lo que regresa Integrante 1 (Léxico) al Pipeline
public record LexResult(
    List<Token> tokens,             // Sin espacios ni comentarios; SIEMPRE acaba en TokenType.EOF
    List<Directive> directives,     // #include y #define detectados
    Set<String> includedHeaders,    // Ej: ["stdio.h", "math.h"] para Integrante 4
    List<Diagnostic> diagnostics    // Solo Phase.LEXICAL
) {}

// 2. Herramienta que crea Integrante 2 para leer tokens (la usan Integrantes 2 y 3)
public interface TokenStream {
    Token peek();                                   // Mira el token actual sin avanzar (nunca null)
    Token peek(int offset);                         // Mira 1 o 2 tokens adelante sin avanzar
    Token advance();                                // Toma el token actual y avanza al siguiente
    boolean check(TokenType type);                  // Revisa si el token actual es de ese tipo
    boolean match(TokenType... types);              // Si coincide con alguno, avanza y regresa true
    Token expect(TokenType type, String message);   // Si no coincide, guarda error SYNTAX sin tronar
    void reportError(Token at, String message);     // Guarda un Diagnostic(SYNTAX, ERROR)
    void synchronize();                             // Si hubo error, salta hasta ';', '}' o nueva sentencia
    boolean isAtEnd();                              // true si ya llegó a EOF
    List<Diagnostic> getDiagnostics();
}

// 3. Ayudante de tipos que crea Integrante 2 (lo usan Integrantes 2 y 3)
public record TypeSpec(String baseType, int pointerDepth, boolean isConst, boolean isUnsigned) {
    public String formatted() { /* Ej: "int", "const char*", "struct Alumno" */ }
}

public interface TypeParser {
    boolean isTypeStart(TokenStream stream);        // true si el token actual inicia un tipo (int, float, struct...)
    TypeSpec parseType(TokenStream stream);         // Lee el tipo completo y sus '*'
}

// 4. Base de todos los nodos del árbol AST (compartida por Integrantes 2, 3 y 4)
public interface AstNode {
    int line();
    int column();
    AstJsonNode toJsonNode();                       // Convierte este nodo al formato que entiende React
}
public interface DeclNode extends AstNode {}        // Funciones, variables, structs
public interface StmtNode extends AstNode {}        // if, while, for, return, bloques
public interface ExprNode extends AstNode {}        // Sumas, llamadas, números, variables

// 5. Lo que expone Integrante 3 (Expresiones) para que lo llame Integrante 2
public interface ExpressionParser {
    ExprNode parseExpression();            // Lee cualquier expresión completa (ej. en if, =, return)
    ExprNode parseAssignmentExpression();  // Lee 1 argumento en llamadas f(a, b) sin comerse la coma ','
}

// 6. Lo que regresa Integrante 2 (Sintáctico completo) al Pipeline y a Integrante 4
public record ParseResult(
    TranslationUnit astRoot,               // Raíz del árbol con todas las declaraciones/funciones
    List<Diagnostic> diagnostics           // Solo Phase.SYNTAX
) {}

// 7. Lo que regresa Integrante 4 (Semántico) al Pipeline
public record SemanticResult(
    List<SymbolEntry> symbolTable,         // Todas las variables/funciones encontradas
    List<Diagnostic> diagnostics           // Solo Phase.SEMANTIC
) {}
```

### D. Ejemplo exacto del JSON que viaja entre Spring Boot (Integrante 1) y React (Integrante 5)

- **`GET http://localhost:8080/api/health`** regresa: `{ "status": "UP", "service": "c-analyzer" }`
- **`POST http://localhost:8080/api/analyze`** recibe `{ "sourceCode": "..." }` y regresa siempre **HTTP 200** con esta estructura (incluso si el código C tiene errores):

```json
{
  "success": false,
  "summary": {
    "tokenCount": 16,
    "lexicalErrors": 0,
    "syntaxErrors": 0,
    "semanticErrors": 1,
    "warnings": 0,
    "elapsedMs": 8
  },
  "directives": [
    { "type": "INCLUDE", "raw": "#include <stdio.h>", "line": 1 }
  ],
  "tokens": [
    { "index": 0, "type": "KW_INT", "lexeme": "int", "line": 2, "column": 1 }
  ],
  "ast": {
    "nodeType": "TranslationUnit",
    "label": "Program",
    "line": 1,
    "column": 1,
    "attributes": { "declarationCount": 1 },
    "children": [
      {
        "nodeType": "FunctionDecl",
        "label": "main() -> int",
        "line": 2,
        "column": 1,
        "attributes": { "name": "main", "returnType": "int", "isPrototype": false },
        "children": []
      }
    ]
  },
  "symbolTable": [
    {
      "name": "main",
      "kind": "FUNCTION",
      "dataType": "int",
      "scope": "global",
      "params": [],
      "line": 2,
      "column": 5,
      "initialized": true
    }
  ],
  "diagnostics": [
    {
      "phase": "SEMANTIC",
      "severity": "ERROR",
      "message": "Variable 'y' no declarada",
      "line": 4,
      "column": 12,
      "lexeme": "y"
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
- **Salida (`LexResult`):**
  - `tokens`: `[KW_INT("int", L1:C1), IDENTIFIER("x", L1:C5), ASSIGN("=", L1:C7), INT_LITERAL("5", L1:C9), SEMICOLON(";", L1:C10), EOF("", L1:C19)]`
  - `diagnostics`: `[]` *(el comentario `// hola` se ignora automáticamente)*.

#### Qué recibes y qué regresas
- `LexerService.tokenize(String sourceCode)` -> regresa `LexResult`.
- `CompilerPipelineService.analyze(String sourceCode)` -> llama a `Lexer -> Parser -> Semantic` y regresa `AnalysisResponse`.
- `AnalyzerController` (`api/`) -> expone `GET /api/health` y `POST /api/analyze` con CORS habilitado para `http://localhost:5173`.

#### Paso a paso de qué hacer
1. **Crear el esqueleto del proyecto Maven (`backend/pom.xml`):**
   - Agregar `spring-boot-starter-web`, `spring-boot-starter-test` (JUnit 5) y `jflex-maven-plugin` apuntando a `src/main/jflex/CLexer.flex`.
   - Crear todas las clases de `model/` (Sección 3.A y 3.B) y crear `mock-response.json` para que Integrante 5 pueda empezar en React.
2. **Escribir las reglas en `CLexer.flex` (en este orden exacto para evitar bugs):**
   - Activar `%line`, `%column` y `%unicode` (sumar `+1` a `yyline` y `yycolumn` porque JFlex empieza en 0 y los editores en 1).
   - **Espacios y comentarios:** Ignorar espacios/saltos de línea y `//...`. Para `/* ... */` usar un estado `%state COMMENT`; si llega al fin de archivo sin encontrar `*/`, reportar error `LEXICAL` *"Comentario multilínea sin cerrar"*.
   - **Directivas `#include` y `#define`:** Reconocer líneas que empiezan con `#include` (guardar en `directives` y extraer el nombre como `"stdio.h"` en `includedHeaders`) y `#define` (guardar en `directives`). No eliminar saltos de línea para que los números de línea no se desfasen.
   - **Palabras reservadas (`int`, `if`, `while`, etc.) ANTES de `IDENTIFIER`:** Si pones `IDENTIFIER` primero, JFlex nunca detectaría palabras clave.
   - **Operadores de 2 caracteres ANTES de los de 1 carácter:** Poner `==`, `!=`, `<=`, `>=`, `&&`, `||`, `++`, `--`, `+=`, `-=`, `*=`, `/=`, `%=`, `->`, `<<`, `>>` antes que `=`, `!`, `<`, `>`, `&`, `|`, `+`, `-`, `*`, `/`, `%`.
   - **Números y texto:**
     - `FLOAT_LITERAL` (con punto o exponente) antes de `INT_LITERAL`.
     - `STRING_LITERAL` con escapes (`\"`, `\n`) y regla de error si faltan comillas de cierre antes del salto de línea.
     - `CHAR_LITERAL` (`'a'`, `'\n'`).
   - **Al final de todo, regla para errores (`[^]`):** Cualquier carácter no reconocido (ej. `@`, `\$`) registra un `Diagnostic(LEXICAL, ERROR, ...)` y sigue leyendo sin detenerse.
3. **Crear `LexerService` (Java puro):** Ejecuta el lexer de JFlex en bucle, arma `List<Token>` terminando siempre en `EOF`, y regresa `LexResult`.
4. **Crear `CompilerPipelineService` (Java puro):** Une tu `LexerService`, el `StatementParser` (Integrante 2 + 3) y el `SemanticAnalyzer` (Integrante 4), junta y ordena todos los errores por línea/columna, mide el tiempo y construye `AnalysisResponse`.
5. **Crear `api/AnalyzerController` y `api/GlobalExceptionHandler` (Spring Boot):** Exponer `/api/health` y `/api/analyze`, habilitar CORS para Vite y atrapar cualquier error inesperado para responder siempre JSON válido.
6. **Crear carpeta `test-cases/`:** Juntar 15+ archivos `.c` de prueba (válidos y con errores) para probar todo el sistema al integrar.

#### Errores típicos que debes evitar
- **No meter tokens inválidos en `tokens`:** Si aparece `@`, solo guárdalo en `diagnostics`; no se lo mandes al Parser o le vas a provocar errores falsos.
- **No olvidar el token `EOF` al final** de `LexResult.tokens()`.
- **No olvidar CORS** en Spring Boot (`http://localhost:5173`), o React bloqueará las peticiones.

#### ¿Cómo pruebas tu parte tú solo?
- Crea pruebas JUnit llamando a `lexerService.tokenize("int x = 10;")` y revisa que salgan los tipos, líneas y columnas exactas, además de probar un comentario `/*` sin cerrar y una cadena `"hola` sin cerrar.
- Levanta Spring Boot y prueba `POST http://localhost:8080/api/analyze` con Postman/Thunder Client/`curl`.

---

### Integrante 2 — Análisis Sintáctico Parte A (Estructura, Declaraciones y Sentencias)

#### ¿En qué consiste tu parte?
Tú programas la "columna vertebral" del analizador sintáctico en **Java puro** usando **descenso recursivo** (básicamente: una función Java por cada estructura de C).
Mientras Integrante 3 se encarga de las fórmulas matemáticas/expresiones (`5 + 2`, `x > 0`), tú te encargas de **las piezas grandes del código**: funciones, declaración de variables, `if / else`, `while`, `for`, `switch`, `return`, `struct` y bloques `{ ... }`.

**Ejemplo visual de tu módulo:**
- **Entrada:** Tokens de `if (x > 0) { return 1; }`
- **Qué haces tú:**
  1. Ves `KW_IF` -> llamas a tu método `parseIf()`.
  2. Exiges `(`.
  3. Le pides a Integrante 3 la condición llamando a `exprParser.parseExpression()` (él te regresa el nodo `x > 0`).
  4. Exiges `)`.
  5. Llamas a tu `parseStatement()` para leer `{ return 1; }`.
  6. Regresas un nodo `IfStmt(condicion, ramaThen, ramaElse)` que sabe convertirse a `AstJsonNode`.

#### Qué recibes y qué regresas
- **Recibes:** `List<Token>` (envuelto en tu `TokenStream`) y una instancia de `ExpressionParser` (Integrante 3).
- **Regresas:** `ParseResult(TranslationUnit astRoot, List<Diagnostic> diagnostics)`.

#### Paso a paso de qué hacer
1. **Crear las 2 utilidades base en `parser/core/` (compartidas con Integrante 3):**
   - `TokenStream`: guarda la lista de tokens y un índice `current`. Implementa `peek()`, `peek(offset)`, `advance()`, `check(...)`, `match(...)`, `expect(...)`, `reportError(...)` y `synchronize()`.
   - `TypeParser`: detecta si el token actual inicia un tipo (`int`, `float`, `double`, `char`, `void`, `const`, `unsigned`, `long`, `short`, `struct Nombre`) y lee el `TypeSpec` completo incluyendo punteros `*`.
2. **Crear los nodos del AST de estructura en `parser/ast/`:**
   - **Prioridad 1:** `TranslationUnit`, `FunctionDecl`, `ParamDecl`, `VarDecl`, `BlockStmt`, `IfStmt`, `WhileStmt`, `ForStmt`, `ReturnStmt`, `ExprStmt`, `EmptyStmt`, `ErrorStmt`.
   - **Prioridad 2:** `StructDecl`, `DoWhileStmt`, `SwitchStmt`, `CaseClause`, `BreakStmt`, `ContinueStmt`.
   - Cada nodo debe implementar `toJsonNode()` devolviendo un `AstJsonNode` con un `label` claro (ej. `"If"`, `"While"`, `"VarDecl: int x"`) y sus hijos en `children`.
3. **Implementar `StatementParser` (método por estructura):**
   - **`parseProgram()`:** En un `while (!stream.isAtEnd())`, lee declaraciones globales una tras otra:
     - Si empieza con `struct Nombre {` -> `parseStructDecl()`.
     - Si empieza con tipo (`typeParser.isTypeStart(stream)`): lee el tipo y el nombre `IDENTIFIER`, luego mira el siguiente token con `stream.peek()`:
       - Si es `(` -> **es una función**: lee parámetros `(int a, float b)`. Si después de `)` viene `{`, lee el bloque del cuerpo; si viene `;`, es un prototipo de función.
       - Si es `=`, `,`, `[` o `;` -> **es una variable** (soporta `int x = 5;`, `int a = 1, b = 2;`, `int arr[10];`).
     - Si no coincide con nada -> reporta error sintáctico y llama `stream.synchronize()` para no quedarse en un bucle infinito.
   - **`parseStatement()`:** Decide según `stream.peek().type()`:
     - `{` -> `parseBlock()` (lee sentencias hasta `}`).
     - `KW_IF` -> `if ( expr ) stmt` + opcional `else stmt`.
     - `KW_WHILE` -> `while ( expr ) stmt`.
     - `KW_FOR` -> `for ( init ; cond ; update ) stmt` (las 3 partes son opcionales; `init` puede ser declaración como `int i = 0;` o expresión como `i = 0;`).
     - `KW_RETURN` -> `return` + expresión opcional + `;`.
     - **Prioridad 2:** `KW_DO` (`do stmt while (expr);`), `KW_SWITCH` (`switch (expr) { case ...: default: }`), `KW_BREAK` (`break;`), `KW_CONTINUE` (`continue;`).
     - `;` -> `EmptyStmt`.
     - Si `typeParser.isTypeStart(stream)` -> declaración de variable local.
     - Cualquier otra cosa -> `ExprStmt`: llama `exprParser.parseExpression()` y exige `;`.
4. **Recuperación de errores (`synchronize()`):** Si falta un `;` o hay basura en una línea, salta tokens hasta encontrar `;`, `}` o una palabra de nueva sentencia (`if`, `while`, `for`, `return`, `int`, etc.) para seguir analizando el resto del archivo.

#### Errores típicos que debes evitar
- **Bucle infinito:** En cualquier `while (!stream.isAtEnd())`, asegúrate de avanzar al menos 1 token cuando hay un error (eso lo resuelve `synchronize()`).
- **No analizar tú las operaciones:** Nunca intentes parsear `x + 1` o `a < b` a mano dentro de `parseIf` o `parseVarDecl`; llama siempre a `exprParser.parseExpression()`.
- **En `for (int i = 0; ...)`:** Si `init` es una declaración `int i = 0;`, recuerda que `parseVarDecl` ya consume el `;`, no pidas otro `;` extra.

#### ¿Cómo pruebas tu parte tú solo?
- Mientras Integrante 3 termina, créate en tus tests una clase chiquita falsa `FakeExpressionParser` que solo lee 1 token (`IDENTIFIER` o `INT_LITERAL`).
- Escribe tests JUnit armando listas de `Token` en memoria para probar: una función `main`, un `if/else`, un `for`, un `;` faltante (verificando que reporte el error y siga leyendo la siguiente línea).

---

### Integrante 3 — Análisis Sintáctico Parte B (Expresiones y Precedencia)

#### ¿En qué consiste tu parte?
Tú programas en **Java puro** el analizador de **expresiones** (`ExpressionParser`) usando **descenso recursivo tradicional** (una cadena de métodos ordenados por prioridad de operadores).
En C, una expresión es cualquier cosa que produce un valor: `5`, `x`, `a + b * c`, `x = y + 1`, `arr[i]`, `suma(2, 3)`, `x > 0 && y < 10`.

**¿Por qué van en cadena los métodos?**
Para respetar la jerarquía de operaciones (que `1 + 2 * 3` se agrupe como `1 + (2 * 3)` y NO como `(1 + 2) * 3`).
La regla es súper mecánica: **los operadores de MENOR prioridad se evalúan primero y llaman a los de MAYOR prioridad**, así los de mayor prioridad quedan más abajo en el árbol (se ejecutan primero).

**Ejemplo visual de tu módulo:**
- **Entrada:** Tokens de `1 + 2 * 3`
- **Salida (`ExprNode`):**
  ```text
  BinaryExpr("+")
   ├── LiteralExpr("1")
   └── BinaryExpr("*")
        ├── LiteralExpr("2")
        └── LiteralExpr("3")
  ```

#### Qué recibes y qué regresas
- **Recibes:** `TokenStream` y `TypeParser` (hechos por Integrante 2).
- **Expones dos métodos:**
  - `ExprNode parseExpression()`
  - `ExprNode parseAssignmentExpression()` (igual, pero sin comerse comas `,` para las listas de argumentos como `suma(a, b)`).

#### Paso a paso de qué hacer
1. **Crear los nodos de expresión en `parser/ast/`:**
   - **Prioridad 1:** `BinaryExpr`, `UnaryExpr`, `AssignExpr`, `CallExpr`, `IdentifierExpr`, `LiteralExpr`, `ErrorExpr`.
   - **Prioridad 2:** `TernaryExpr`, `IndexExpr`, `MemberExpr` (`.` y `->`), `CastExpr`, `SizeofExpr`.
   - Implementar `toJsonNode()` en cada clase para que React muestre el árbol limpio (ej. `BinaryExpr` con `label = "Op (+)"` y sus 2 hijos).
2. **Programar la cadena de métodos en `ExpressionParser` (en este orden exacto, de menor a mayor prioridad):**
   - **Truco clave (patrón repetible):**
     - Si el operador agrupa de **izquierda a derecha** (casi todos: `+ - * / == && ||`): usas un **bucle `while`**:
       ```text
       left = siguienteNivel()
       while (stream.match(OPERADORES_DE_ESTE_NIVEL)) {
           op = operadorConsumido
           right = siguienteNivel()
           left = new BinaryExpr(op, left, right)
       }
       return left
       ```
     - Si el operador agrupa de **derecha a izquierda** (`=`, `+=`, `?:`, unarios `-x`, `!x`): haces una **llamada recursiva** al mismo método.
   - **Lista exacta de métodos (empieza implementando los de Prioridad 1 y luego intercalas los de Prioridad 2):**
     1. `parseExpression()` -> llama a `parseAssignmentExpression()`.
     2. `parseAssignmentExpression()` -> llama a `parseTernary()`; si sigue `=` (Prioridad 2: `+= -= *= /= %=`), llama recursivamente a `parseAssignmentExpression()` -> `AssignExpr`.
     3. `parseTernary()` *(Prioridad 2)* -> llama a `parseLogicalOr()`; si sigue `?`, lee `parseExpression()`, exige `:`, lee `parseTernary()` -> `TernaryExpr`.
     4. `parseLogicalOr()` -> bucle `while` con `||`, llamando a `parseLogicalAnd()`.
     5. `parseLogicalAnd()` -> bucle `while` con `&&`, llamando a `parseBitwiseOr()` (o directo a `parseEquality()` en Prioridad 1).
     6. `parseBitwiseOr()` (`|`) -> `parseBitwiseXor()` (`^`) -> `parseBitwiseAnd()` (`&`) *(Nivel 3 — solo 1 bucle `while` cada uno)*.
     7. `parseEquality()` -> bucle `while` con `==`, `!=`, llamando a `parseRelational()`.
     8. `parseRelational()` -> bucle `while` con `<`, `<=`, `>`, `>=`, llamando a `parseShift()` (o directo a `parseAdditive()` en Prioridad 1).
     9. `parseShift()` (`<<`, `>>`) *(Nivel 3)* -> llama a `parseAdditive()`.
     10. `parseAdditive()` -> bucle `while` con `+`, `-`, llamando a `parseMultiplicative()`.
     11. `parseMultiplicative()` -> bucle `while` con `*`, `/`, `%`, llamando a `parseUnary()`.
     12. `parseUnary()`:
         - Si hay `+`, `-`, `!`, `~`, `*`, `&`, `++`, `--` -> consume y llama recursivamente `parseUnary()` -> `UnaryExpr`.
         - *(Prioridad 2)* Si hay `sizeof` -> lee `sizeof(tipo)` o `sizeof(expr)` -> `SizeofExpr`.
         - *(Prioridad 2)* **Cast `(float)x` vs. paréntesis `(x + 1)`:** Si `peek()` es `(` **y** `peek(1)` inicia un tipo (`typeParser.isTypeStart`), lee `(`, `TypeSpec`, `)`, `parseUnary()` -> `CastExpr`. Si no, pasa a `parsePostfix()`.
     13. `parsePostfix()`:
         - Lee `expr = parsePrimary()`.
         - Luego un `while` mientras el siguiente token sea:
           - `(` -> llamada a función: lee argumentos con `parseAssignmentExpression()` separados por `,` hasta `)` -> `CallExpr`.
           - `[` *(Prioridad 2)* -> acceso a arreglo: lee índice con `parseExpression()`, exige `]` -> `IndexExpr`.
           - `.` o `->` *(Prioridad 2)* -> acceso a miembro de struct: exige `IDENTIFIER` -> `MemberExpr`.
           - `++` o `--` *(Prioridad 2)* -> `UnaryExpr` postfijo.
     14. `parsePrimary()`:
         - Si es número, carácter o cadena -> `LiteralExpr`.
         - Si es `IDENTIFIER` -> `IdentifierExpr`.
         - Si es `(` -> lee `parseExpression()`, exige `)`, regresa esa expresión.
         - Si no es ninguno de los anteriores -> reporta error con `stream.reportError(...)` y regresa `new ErrorExpr(...)`.

#### Errores típicos que debes evitar
- **NUNCA regreses `null`:** Si la expresión viene rota (ej. `x = 5 + ;`), reporta el error y regresa `new ErrorExpr(...)`. Si regresas `null`, harás que fallen Integrante 2 y 4 con `NullPointerException`.
- **No comerte el `;` ni el `)` final de un `if`:** Tu módulo termina exactamente donde acaba la expresión; el `;` o `)` lo consume Integrante 2.
- **No olvides que `-`, `*` y `&` pueden ser unarios (`-5`, `*p`, `&x`) o binarios (`a - b`, `a * b`, `a & b`):** Al tenerlos en `parseUnary()` y también en los niveles binarios, ambos funcionan automáticamente.

#### ¿Cómo pruebas tu parte tú solo?
- Crea pruebas JUnit armando listas de `Token` directamente (sin necesitar a JFlex ni a Integrante 2) y verifica:
  - `1 + 2 * 3` -> la raíz debe ser `+` y su hijo derecho `*`.
  - `10 - 3 - 2` -> la raíz debe ser `-` con `2` a la derecha (no `10 - (3 - 2)`).
  - `a = b = 5` -> la raíz debe ser `=` con `a` a la izquierda y `(b = 5)` a la derecha.
  - `foo(a + 1, b)` -> `CallExpr` con 2 argumentos.
  - `5 + ;` -> 1 error sintáctico y regresa `ErrorExpr` sin lanzar excepciones.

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
- **Salida (`SemanticResult`):**
  - `symbolTable`: `[main (FUNCTION, int, global), a (VARIABLE, int, main)]`
  - `diagnostics`: `[Diagnostic(SEMANTIC, ERROR, "Variable 'b' no declarada", L3:C5, "b")]`

#### Qué recibes y qué regresas
- **Recibes:** `TranslationUnit astRoot` (el árbol de Integrantes 2 y 3) y `Set<String> includedHeaders` (los `#include` que encontró Integrante 1, ej. `"stdio.h"`).
- **Regresas:** `SemanticResult(List<SymbolEntry> symbolTable, List<Diagnostic> diagnostics)`.

#### Paso a paso de qué hacer
1. **Crear `Scope` y `SymbolTable` (`semantic/`):**
   - Cada `Scope` (ámbito) tiene un nombre (`"global"`, `"main"`, `"main > if#1"`), una referencia `parent` al ámbito que lo contiene, y un `Map<String, SymbolInfo>` de lo declarado ahí.
   - `enterScope(nombre)` crea un ámbito hijo y lo vuelve el actual; `exitScope()` regresa al `parent`.
   - `declare(simbolo)`:
     - Si el nombre ya existe **en el ámbito actual** -> regresa `false` (tú reportas error *"Redeclaración de '...'"*).
     - Si no existe en el actual (aunque exista en el padre) -> lo guarda ahí **y además lo agrega a una lista histórica** `allSymbols` para exportarla al Frontend al final.
   - `lookup(nombre)`: busca en el ámbito actual; si no está, sube a `parent` hasta llegar a `global`.
2. **Precargar funciones comunes de C (muy importante para que `printf`/`scanf` no marquen error):**
   - Al iniciar el análisis, registra en `global` funciones predefinidas según `includedHeaders` (y precarga `printf`/`scanf` siempre o cuando exista `stdio.h`):
     - `stdio.h`: `printf`, `scanf` (marcarlas como `variadic = true` para que acepten cualquier cantidad de argumentos), `puts`, `getchar`, `putchar`.
     - `stdlib.h`: `malloc`, `free`, `exit`, `atoi`, `abs`.
     - `string.h`: `strlen`, `strcpy`, `strcmp`, `strcat`.
     - `math.h`: `sqrt`, `pow`, `sin`, `cos`, `fabs`.
3. **Recorrer el AST en 2 pasadas sobre el nivel global:**
   - **Pasada 1:** Registra primero todos los `StructDecl`, prototipos y cabeceras de `FunctionDecl` en `global`. Así, si `main()` llama a `suma()` y `suma()` está escrita más abajo, no marca error falso. (Si hay prototipo + definición con el mismo nombre, solo verifica que coincidan en retorno y parámetros).
   - **Pasada 2:** Recorre el cuerpo de cada función: abre un ámbito con el nombre de la función, declara sus parámetros y analiza todas sus sentencias.
4. **Reglas a verificar (en orden de prioridad):**
   - **Prioridad 1 (indispensables):**
     1. **Variable o función no declarada:** Al ver un `IdentifierExpr` o `CallExpr`, llamar `symbolTable.lookup(name)`. Si no existe -> `Diagnostic(SEMANTIC, ERROR, ...)`.
     2. **Redeclaración en el mismo bloque:** Al ver un `VarDecl` o `FunctionDecl` repetido en el mismo ámbito -> `ERROR`.
     3. **Tipos básicos en expresiones y asignaciones:** Crear un método `String inferType(ExprNode expr)` que regresa `"int"`, `"float"`, `"double"`, `"char"`, `"char*"`, `"void"` o `"UNKNOWN"`.
        - En `int`/`float`/`double`/`char` la aritmética es válida (si mezclas `int + float`, el resultado es `float`).
        - Prohibir operar con `void` o asignar un `struct`/cadena incompatible a un número.
     4. **Llamadas a función (`CallExpr`):** Verificar que el nombre sea una función; si no es `variadic`, revisar que el número de argumentos coincida con el número de parámetros.
     5. **Retornos (`ReturnStmt`):** Guardar el tipo de retorno de la función actual. Si es `void` y hay `return 5;` -> `ERROR`. Si es `int` y hay `return;` vacío o regresa un tipo incompatible -> `ERROR`.
   - **Prioridad 2 (para C más completo):**
     6. **Lado izquierdo válido en asignaciones (`lvalue`):** En `AssignExpr`, el lado izquierdo solo puede ser variable, arreglo `a[i]`, campo `s.x` o puntero `*p` (y no `const`). Prohibir cosas como `5 = x;` o `(a + b) = 3;`.
     7. **`break` y `continue` en su lugar:** Llevar dos contadores `loopDepth` y `switchDepth`. Si ves `break` con ambos en 0 -> `ERROR`. Si ves `continue` con `loopDepth == 0` -> `ERROR`.
     8. **Operador `%`:** Solo permitido entre enteros (`int`/`char`), no `float`.
     9. **Arreglos y structs:** En `a[i]`, verificar que `i` sea entero y `a` sea arreglo o puntero. En `s.campo` o `p->campo`, verificar que el campo exista en el `struct`.

#### Errores típicos que debes evitar
- **Errores en cascada:** Si una variable `x` no está declarada, reporta 1 error y regresa el tipo `"UNKNOWN"`. Cuando otra operación reciba `"UNKNOWN"`, **no** reportes otro error de tipos por culpa del mismo fallo.
- **Nodos de error del parser:** Si te topas con `ErrorExpr` o `ErrorStmt`, simplemente ignóralos sin reportar error semántico (el sintáctico ya avisó de ese problema).
- **Borrar símbolos al salir de un bloque:** Al hacer `exitScope()` los quitas de la búsqueda activa, pero **conservalos en la lista final `symbolTable`** para que el usuario los pueda ver en React.

#### ¿Cómo pruebas tu parte tú solo?
- En pruebas JUnit, construye a mano un pequeño `TranslationUnit` (con 1 función `main` y 2-3 sentencias) sin esperar a los demás, y comprueba que detecte: variable no declarada, variable repetida, `break` fuera de ciclo, `5 = x`, y argumentos faltantes en llamada.

---

### Integrante 5 — Frontend Completo (React + TypeScript + Vite)

#### ¿En qué consiste tu parte?
Tú construyes la aplicación web en **React + TypeScript + Vite** que verá el profesor en la demostración. No necesitas programar lógica de compiladores: solo envías el código C al servidor Java (`POST /api/analyze`) y muestras en pantalla de forma clara y organizada el JSON que te responde.

**Cómo se debe ver la pantalla (layout de 2 columnas):**
- **Arriba (Barra de herramientas + Resumen):**
  - Indicador de conexión al servidor Java (verde/rojo usando `GET /api/health`).
  - Botón **"Cargar archivo .c"** (fundamental para cargar en 2 segundos el archivo del profesor), menú desplegable de 3-4 ejemplos C precargados y botón grande **"Analizar"**.
  - Tarjetas resumen: Estado (`Sin errores` / `Con errores`), Total de Tokens, Errores Léxicos, Errores Sintácticos, Errores Semánticos y tiempo en `ms`.
- **Izquierda (Editor de código C):**
  - Caja de código con números de línea sincronizados al scroll.
  - Resaltado en rojo suave de las líneas que tengan error, y resaltado destacado cuando el usuario hace clic en un error, token o nodo del árbol.
- **Derecha (Pestañas de resultados + Consola de errores):**
  - **Pestaña 1 — Tokens (Léxico):** Lista de directivas (`#include`/`#define`) + tabla con buscador por texto y filtro por `TokenType` (columnas: `#`, `Tipo`, `Lexema`, `Línea`, `Columna`).
  - **Pestaña 2 — Árbol AST (Sintáctico):** **Árbol colapsable recursivo** con botones *"Expandir todo"* y *"Colapsar todo"*. Cada fila muestra flecha `▶ / ▼`, tipo de nodo, etiqueta legible, atributos y `Línea:Columna`.
  - **Pestaña 3 — Tabla de Símbolos (Semántico):** Tabla filtrable por `scope` y por categoría (`FUNCTION`, `VARIABLE`, `PARAM`, `STRUCT`, `ARRAY`).
  - **Consola de Diagnósticos (abajo o Pestaña 4):** Lista de errores y advertencias con filtros (`Todos`, `Léxicos`, `Sintácticos`, `Semánticos`). Al hacer clic en cualquier error, se resalta esa línea en el editor.

#### Contratos que consumes (exactos del Backend)
- **`src/types/analysis.ts`:** Interfaces TypeScript exactas al JSON de la Sección 3.D (`AnalysisResponse`, `Token`, `AstJsonNode`, `SymbolEntry`, `Diagnostic`, `Directive`, `AnalysisSummary`).
- **`src/services/analyzerApi.ts`:**
  - `checkHealth(): Promise<boolean>`
  - `analyzeCode(sourceCode: string): Promise<AnalysisResponse>`
  - Usar `.env.development` con `VITE_API_URL=http://localhost:8080/api` y `VITE_USE_MOCK=true` al inicio (cambiando a `false` en cuanto Spring Boot esté listo).

#### Paso a paso de qué hacer
1. **Crear proyecto Vite:** `npm create vite@latest frontend -- --template react-ts` y configurar `src/types/analysis.ts` + `src/mocks/mock-response.json` + `src/services/analyzerApi.ts`.
2. **Armar `App.tsx` con el estado principal:** `sourceCode`, `result`, `activeTab`, `highlightedLine`, `isAnalyzing`, `serverOnline`, `connectionError`.
3. **Prioridad 1 (lo básico funcionando):**
   - `HeaderBar` (cargar `.c` con `<input type="file" accept=".c,.h,.txt" />` + `file.text()`, botón Analizar, ejemplos).
   - `SummaryBar` + `CodeEditorPanel` (con números de línea).
   - `TokensTable` + `DiagnosticsConsole`.
4. **Prioridad 2 (las vistas estrella):**
   - **`AstTreeViewer` (Árbol colapsable recursivo):**
     - Crea un subcomponente `AstNodeRow` que recibe `{ node: AstJsonNode, depth: number, expandSignal, onSelectLine }`.
     - Si `node.children.length > 0`, muestra botón `▶`/`▼` que alterna `isOpen` y renderiza `node.children.map(child => <AstNodeRow ... depth={depth + 1} />)` con sangría proporcional a `depth`.
     - Para *"Expandir todo / Colapsar todo"*, pasa desde `AstTreeViewer` un objeto `{ mode: 'expand' | 'collapse', tick: number }` y un `useEffect` en `AstNodeRow` que sincroniza `isOpen`.
   - `SymbolTableView` con filtros por ámbito y tipo.
   - Clic en filas de errores/tokens/nodos para resaltar `highlightedLine` en el editor.

#### Errores típicos que debes evitar
- **Asumir que `ast` o `tokens` nunca vienen vacíos:** Maneja bien el estado inicial (`result === null`) y listas vacías (ej. *"Sin errores encontrados"* en verde).
- **No manejar servidor apagado:** Si `fetch` falla porque Spring Boot no está corriendo, muestra un aviso claro arriba en vez de romper la página.

#### ¿Cómo pruebas tu parte tú solo?
- Trabaja primero con `VITE_USE_MOCK=true` usando un `mock-response.json` que tenga un AST de 4 niveles y errores de las 3 fases. Prueba subir un `.c` desde tu computadora, filtrar tokens, expandir/colapsar todo el árbol y hacer clic en los errores.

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
proyecto-compilador-c/
├── backend/
│   ├── pom.xml                    # Integrante 1 (Spring Boot Web + JFlex + JUnit 5)
│   └── src/
│       ├── main/
│       │   ├── jflex/             # Integrante 1 (CLexer.flex)
│       │   └── java/com/equipo/ccompiler/
│       │       ├── model/         # Compartido (NO modificar sin avisar al grupo)
│       │       ├── api/           # Integrante 1 (ÚNICO paquete con Spring Boot)
│       │       ├── lexer/         # Integrante 1 (LexerService, LexResult, CompilerPipelineService)
│       │       ├── parser/
│       │       │   ├── core/      # Integrante 2 (TokenStream, TypeParser, TypeSpec)
│       │       │   ├── ast/       # Integrantes 2 (stmts/decls) y 3 (exprs)
│       │       │   ├── StatementParser.java   # Integrante 2
│       │       │   └── ExpressionParser.java  # Integrante 3
│       │       └── semantic/      # Integrante 4 (Scope, SymbolTable, SemanticAnalyzer, SemanticResult)
│       └── test/java/             # Pruebas JUnit individuales (cada uno prueba su módulo)
├── frontend/                      # Integrante 5 (React + TypeScript + Vite)
│   └── src/
│       ├── types/                 # analysis.ts
│       ├── services/              # analyzerApi.ts
│       ├── mocks/                 # mock-response.json
│       └── components/            # HeaderBar, SummaryBar, CodeEditorPanel, TokensTable, AstTreeViewer, SymbolTableView, DiagnosticsConsole
└── test-cases/                    # Archivos .c de prueba (válidos y con errores)
```

### 3 reglas simples de Git
1. **Cada quien trabaja en su rama:** `feat/lexer-api`, `feat/parser-stmts`, `feat/parser-exprs`, `feat/semantic`, `feat/frontend`. Nadie sube código a medias directo a `main`.
2. **Integrar en `dev` en dos momentos clave:** al terminar el **Nivel 1** (para verificar que ya corre completo de Frontend a Backend) y al terminar el **Nivel 2**.
3. **Avisar antes de tocar `model/`:** Si alguien necesita agregar un campo o un `TokenType`, lo acuerda primero por chat con el equipo.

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
