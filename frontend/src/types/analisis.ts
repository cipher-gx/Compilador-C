export type Fase = 'LEXICO' | 'SINTACTICO' | 'SEMANTICO';
export type Severidad = 'ERROR' | 'ADVERTENCIA';
export type CategoriaSimbolo = 'FUNCION' | 'VARIABLE' | 'PARAMETRO' | 'STRUCT' | 'ARREGLO';

export interface Diagnostico {
  fase: Fase;
  severidad: Severidad;
  mensaje: string;
  linea: number;
  columna: number;
  lexema: string;
}

export interface Token {
  indice: number;
  tipo: string;
  lexema: string;
  linea: number;
  columna: number;
}

export interface Directiva {
  tipo: string;
  textoOriginal: string;
  linea: number;
}

export interface NodoAstJson {
  tipoNodo: string;
  etiqueta: string;
  linea: number;
  columna: number;
  atributos: Record<string, unknown>;
  hijos: NodoAstJson[];
}

export interface EntradaSimbolo {
  nombre: string;
  categoria: CategoriaSimbolo;
  tipoDato: string;
  ambito: string;
  parametros: string[];
  linea: number;
  columna: number;
  inicializada: boolean;
}

export interface ResumenAnalisis {
  totalTokens: number;
  erroresLexicos: number;
  erroresSintacticos: number;
  erroresSemanticos: number;
  advertencias: number;
  tiempoMs: number;
}

export interface RespuestaAnalisis {
  exito: boolean;
  resumen: ResumenAnalisis;
  directivas: Directiva[];
  tokens: Token[];
  ast: NodoAstJson | null; // null mientras el Sintáctico no regrese árbol
  tablaSimbolos: EntradaSimbolo[];
  diagnosticos: Diagnostico[];
}
