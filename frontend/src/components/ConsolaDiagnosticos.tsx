import { useState } from 'react';
import type { Diagnostico, Fase } from '../types/analisis';

interface Props {
  diagnosticos: Diagnostico[];
  yaAnalizado: boolean;
  alSeleccionarLinea: (linea: number) => void;
}

export function ConsolaDiagnosticos({
  diagnosticos,
  yaAnalizado,
  alSeleccionarLinea,
}: Props) {
  // Fase seleccionada en los botones de arriba ('TODOS' o una fase específica)
  const [filtro, setFiltro] = useState<'TODOS' | Fase>('TODOS');

  const filtrados =
    filtro === 'TODOS'
      ? diagnosticos
      : diagnosticos.filter((d) => d.fase === filtro);

  // Función auxiliar cortita para contar cuántos diagnósticos hay de cada fase
  const contar = (fase: Fase) => diagnosticos.filter((d) => d.fase === fase).length;

  const botones: { id: 'TODOS' | Fase; texto: string }[] = [
    { id: 'TODOS', texto: `Todos (${diagnosticos.length})` },
    { id: 'LEXICO', texto: `Léxicos (${contar('LEXICO')})` },
    { id: 'SINTACTICO', texto: `Sintácticos (${contar('SINTACTICO')})` },
    { id: 'SEMANTICO', texto: `Semánticos (${contar('SEMANTICO')})` },
  ];

  return (
    <section className="card shadow-sm">
      <div className="card-header bg-white d-flex flex-wrap justify-content-between align-items-center gap-2 py-2">
        <span className="fw-semibold small">
          Consola de Diagnósticos ({diagnosticos.length})
        </span>

        {/* Botones de filtro por fase */}
        <div className="btn-group btn-group-sm">
          {botones.map((b) => (
            <button
              key={b.id}
              type="button"
              className={`btn ${filtro === b.id ? 'btn-primary' : 'btn-outline-secondary'}`}
              onClick={() => setFiltro(b.id)}
            >
              {b.texto}
            </button>
          ))}
        </div>
      </div>

      <div className="card-body p-2 overflow-auto" style={{ maxHeight: 220 }}>
        {!yaAnalizado ? (
          <div className="text-secondary small p-2">
            Ejecuta un análisis para ver los errores y advertencias aquí.
          </div>
        ) : diagnosticos.length === 0 ? (
          <div className="alert alert-success mb-0 py-2 px-3 small fw-semibold">
            ✓ Sin errores encontrados. El código superó el análisis correctamente.
          </div>
        ) : filtrados.length === 0 ? (
          <div className="text-secondary small p-2">
            No hay diagnósticos en la fase seleccionada.
          </div>
        ) : (
          <div className="list-group list-group-flush">
            {filtrados.map((d, i) => {
              const esAdvertencia = d.severidad === 'ADVERTENCIA';
              return (
                <button
                  key={`${d.fase}-${d.linea}-${d.columna}-${i}`}
                  type="button"
                  className={`list-group-item list-group-item-action d-flex align-items-center flex-wrap gap-2 py-2 border-start border-4 ${
                    esAdvertencia ? 'border-warning' : 'border-danger'
                  }`}
                  onClick={() => alSeleccionarLinea(d.linea)}
                  title={`Resaltar línea ${d.linea} en el editor`}
                >
                  <span className={esAdvertencia ? 'text-warning fw-bold' : 'text-danger fw-bold'}>
                    {esAdvertencia ? '⚠' : '✕'}
                  </span>
                  <span className="badge text-bg-light border text-dark font-monospace">
                    {d.fase}
                  </span>
                  <span className="small flex-grow-1 text-start">{d.mensaje}</span>
                  {d.lexema && <code className="text-dark">{d.lexema}</code>}
                  <span className="font-monospace small text-secondary">
                    L{d.linea}:C{d.columna}
                  </span>
                </button>
              );
            })}
          </div>
        )}
      </div>
    </section>
  );
}
