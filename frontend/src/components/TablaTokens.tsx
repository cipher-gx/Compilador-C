import { useState } from 'react';
import type { Directiva, Token } from '../types/analisis';

interface Props {
  directivas: Directiva[];
  tokens: Token[];
  alSeleccionarLinea: (linea: number) => void;
}

export function TablaTokens({ directivas, tokens, alSeleccionarLinea }: Props) {
  // Estados propios de esta tabla: lo que escribe el usuario y el tipo elegido
  const [busqueda, setBusqueda] = useState('');
  const [filtroTipo, setFiltroTipo] = useState('TODOS');

  // Sacamos los tipos de token sin repetir y en orden alfabético para el <select>
  const tiposUnicos = Array.from(new Set(tokens.map((t) => t.tipo))).sort();

  // Filtramos los tokens según el texto buscado y el tipo seleccionado
  const texto = busqueda.trim().toLowerCase();
  const filtrados = tokens.filter((t) => {
    const coincideTipo = filtroTipo === 'TODOS' || t.tipo === filtroTipo;
    const coincideTexto =
      !texto ||
      t.lexema.toLowerCase().includes(texto) ||
      t.tipo.toLowerCase().includes(texto) ||
      String(t.linea).includes(texto);
    return coincideTipo && coincideTexto;
  });

  return (
    <div className="d-flex flex-column gap-2 h-100">
      {/* Directivas (#include, #define) solo si el servidor devolvió al menos una */}
      {directivas.length > 0 && (
        <div className="bg-light border rounded p-2">
          <div className="small text-secondary fw-semibold mb-1">
            Directivas ({directivas.length})
          </div>
          <div className="d-flex flex-wrap gap-1">
            {directivas.map((d, i) => (
              <button
                key={`${d.linea}-${i}`}
                type="button"
                className="btn btn-sm bg-white border py-0 px-2 d-inline-flex gap-2 align-items-center"
                onClick={() => alSeleccionarLinea(d.linea)}
              >
                <span className="badge text-bg-secondary">{d.tipo}</span>
                <code className="text-dark">{d.textoOriginal}</code>
                <span className="small text-secondary">L{d.linea}</span>
              </button>
            ))}
          </div>
        </div>
      )}

      {/* Barra de búsqueda y filtro por TipoToken */}
      <div className="d-flex flex-wrap gap-2">
        <input
          type="text"
          className="form-control form-control-sm flex-grow-1"
          style={{ minWidth: 160 }}
          placeholder="Buscar por lexema, tipo o línea..."
          value={busqueda}
          onChange={(e) => setBusqueda(e.target.value)}
        />
        <select
          className="form-select form-select-sm w-auto"
          value={filtroTipo}
          onChange={(e) => setFiltroTipo(e.target.value)}
        >
          <option value="TODOS">Todos los tipos ({tokens.length})</option>
          {tiposUnicos.map((tipo) => (
            <option key={tipo} value={tipo}>
              {tipo}
            </option>
          ))}
        </select>
      </div>

      {/* Tabla de resultados */}
      {filtrados.length === 0 ? (
        <div className="text-center text-secondary py-4 small">
          No hay tokens que coincidan con el filtro.
        </div>
      ) : (
        <div className="table-responsive border rounded flex-grow-1" style={{ maxHeight: 340 }}>
          <table className="table table-sm table-hover align-middle mb-0">
            <thead className="table-light sticky-top">
              <tr>
                <th>#</th>
                <th>Tipo</th>
                <th>Lexema</th>
                <th>Línea</th>
                <th>Columna</th>
              </tr>
            </thead>
            <tbody>
              {filtrados.map((t) => (
                <tr
                  key={`${t.indice}-${t.linea}-${t.columna}`}
                  role="button"
                  onClick={() => alSeleccionarLinea(t.linea)}
                  title={`Resaltar línea ${t.linea} en el editor`}
                >
                  <td className="font-monospace small text-secondary">{t.indice}</td>
                  <td>
                    <span className="badge bg-success-subtle text-success-emphasis border font-monospace">
                      {t.tipo}
                    </span>
                  </td>
                  <td className="font-monospace fw-semibold">{t.lexema || '<EOF>'}</td>
                  <td className="font-monospace small">{t.linea}</td>
                  <td className="font-monospace small">{t.columna}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
