import { useEffect, useState } from 'react';
import type { NodoAstJson } from '../types/analisis';

// Señal que avisa a todos los nodos si deben abrirse o cerrarse de golpe
interface Senal {
  modo: 'expandir' | 'colapsar';
  id: number;
}

interface PropsNodo {
  nodo: NodoAstJson;
  nivel: number;
  senal: Senal;
  alSeleccionarLinea: (linea: number) => void;
}

// Subcomponente recursivo: dibuja un nodo y luego se llama a sí mismo para sus hijos
function FilaNodoAst({ nodo, nivel, senal, alSeleccionarLinea }: PropsNodo) {
  const hijos = nodo.hijos ?? [];
  const tieneHijos = hijos.length > 0;

  // Por defecto abrimos los primeros 3 niveles para que el árbol se vea claro al inicio
  const [abierto, setAbierto] = useState(nivel < 3);

  // Si el usuario pulsa "Expandir todo" o "Colapsar todo", obedecemos la señal
  useEffect(() => {
    if (senal.id > 0) {
      setAbierto(senal.modo === 'expandir');
    }
  }, [senal]);

  // Convierte el objeto { operador: "+" } en una lista [["operador", "+"]] para recorrerlo
  const atributos = Object.entries(nodo.atributos ?? {});

  return (
    <div>
      <div
        className="ast-fila d-flex align-items-center flex-wrap gap-2 py-1 px-2 rounded"
        role="button"
        onClick={() => alSeleccionarLinea(nodo.linea)}
        title={`Ir a línea ${nodo.linea}, columna ${nodo.columna}`}
      >
        {/* Botón flecha si tiene hijos, o puntito si es una hoja */}
        {tieneHijos ? (
          <button
            type="button"
            className="btn btn-sm btn-outline-secondary py-0 px-1 lh-1"
            style={{ width: 22, height: 22, fontSize: 10 }}
            onClick={(e) => {
              e.stopPropagation(); // Evita disparar también el clic de toda la fila
              setAbierto(!abierto);
            }}
          >
            {abierto ? '▼' : '▶'}
          </button>
        ) : (
          <span className="text-secondary text-center" style={{ width: 22 }}>
            •
          </span>
        )}

        <span className="font-monospace small fw-bold text-primary">{nodo.tipoNodo}</span>
        <span className="small fw-semibold text-dark">{nodo.etiqueta}</span>

        {atributos.map(([clave, valor]) => (
          <span key={clave} className="badge text-bg-light border text-secondary font-monospace fw-normal">
            {clave}: <strong className="text-dark">{String(valor)}</strong>
          </span>
        ))}

        <span className="ms-auto font-monospace small text-secondary">
          L{nodo.linea}:C{nodo.columna}
        </span>
      </div>

      {/* Si tiene hijos y está abierto, los dibuja con sangría y rayita vertical (.ast-hijos) */}
      {tieneHijos && abierto && (
        <div className="ast-hijos">
          {hijos.map((hijo, i) => (
            <FilaNodoAst
              key={`${hijo.tipoNodo}-${hijo.linea}-${i}`}
              nodo={hijo}
              nivel={nivel + 1}
              senal={senal}
              alSeleccionarLinea={alSeleccionarLinea}
            />
          ))}
        </div>
      )}
    </div>
  );
}

interface Props {
  ast: NodoAstJson | null;
  alSeleccionarLinea: (linea: number) => void;
}

export function VisorArbolAst({ ast, alSeleccionarLinea }: Props) {
  const [senal, setSenal] = useState<Senal>({ modo: 'expandir', id: 0 });

  if (!ast) {
    return (
      <div className="text-center text-secondary py-4 small">
        No se generó un árbol AST para este análisis.
      </div>
    );
  }

  return (
    <div className="d-flex flex-column gap-2 h-100">
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2">
        <small className="text-secondary">
          Haz clic en cualquier nodo para resaltar su línea en el editor.
        </small>
        <div className="d-flex gap-1">
          <button
            type="button"
            className="btn btn-sm btn-outline-secondary"
            onClick={() => setSenal((s) => ({ modo: 'expandir', id: s.id + 1 }))}
          >
            Expandir todo
          </button>
          <button
            type="button"
            className="btn btn-sm btn-outline-secondary"
            onClick={() => setSenal((s) => ({ modo: 'colapsar', id: s.id + 1 }))}
          >
            Colapsar todo
          </button>
        </div>
      </div>

      <div className="border rounded p-2 overflow-auto bg-light flex-grow-1" style={{ maxHeight: 340 }}>
        <FilaNodoAst
          nodo={ast}
          nivel={0}
          senal={senal}
          alSeleccionarLinea={alSeleccionarLinea}
        />
      </div>
    </div>
  );
}