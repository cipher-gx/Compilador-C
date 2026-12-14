import { useState } from 'react';
import type { CategoriaSimbolo, EntradaSimbolo } from '../types/analisis';

interface Props {
  simbolos: EntradaSimbolo[];
  alSeleccionarLinea: (linea: number) => void;
}

// Lista fija de categorías válidas según el enum CategoriaSimbolo de Java
const CATEGORIAS: CategoriaSimbolo[] = [
  'FUNCION',
  'VARIABLE',
  'PARAMETRO',
  'STRUCT',
  'ARREGLO',
];

export function VistaTablaSimbolos({ simbolos, alSeleccionarLinea }: Props) {
  const [busqueda, setBusqueda] = useState('');
  const [ambito, setAmbito] = useState('TODOS');
  const [categoria, setCategoria] = useState<'TODAS' | CategoriaSimbolo>('TODAS');

  // Obtenemos los ámbitos únicos que vinieron del servidor (ej. global, main...)
  const ambitosUnicos = Array.from(new Set(simbolos.map((s) => s.ambito))).sort();

  const texto = busqueda.trim().toLowerCase();
  const filtrados = simbolos.filter((s) => {
    const okAmbito = ambito === 'TODOS' || s.ambito === ambito;
    const okCategoria = categoria === 'TODAS' || s.categoria === categoria;
    const okTexto =
      !texto ||
      s.nombre.toLowerCase().includes(texto) ||
      s.tipoDato.toLowerCase().includes(texto);
    return okAmbito && okCategoria && okTexto;
  });

  return (
    <div className="d-flex flex-column gap-2 h-100">
      {/* Barra de búsqueda + filtros por ámbito y categoría */}
      <div className="d-flex flex-wrap gap-2">
        <input
          type="text"
          className="form-control form-control-sm flex-grow-1"
          style={{ minWidth: 140 }}
          placeholder="Buscar por nombre o tipo..."
          value={busqueda}
          onChange={(e) => setBusqueda(e.target.value)}
        />

        <select
          className="form-select form-select-sm w-auto"
          value={ambito}
          onChange={(e) => setAmbito(e.target.value)}
        >
          <option value="TODOS">Todos los ámbitos</option>
          {ambitosUnicos.map((a) => (
            <option key={a} value={a}>
              {a}
            </option>
          ))}
        </select>

        <select
          className="form-select form-select-sm w-auto"
          value={categoria}
          onChange={(e) => setCategoria(e.target.value as 'TODAS' | CategoriaSimbolo)}
        >
          <option value="TODAS">Todas las categorías</option>
          {CATEGORIAS.map((c) => (
            <option key={c} value={c}>
              {c}
            </option>
          ))}
        </select>
      </div>

      {/* Mensaje si aún está vacía o si el filtro no encontró coincidencias */}
      {filtrados.length === 0 ? (
        <div className="text-center text-secondary py-4 small">
          {simbolos.length === 0
            ? 'No hay símbolos registrados en este análisis todavía.'
            : 'No hay símbolos que coincidan con el filtro.'}
        </div>
      ) : (
        <div className="table-responsive border rounded flex-grow-1" style={{ maxHeight: 340 }}>
          <table className="table table-sm table-hover align-middle mb-0">
            <thead className="table-light sticky-top">
              <tr>
                <th>Nombre</th>
                <th>Categoría</th>
                <th>Tipo</th>
                <th>Ámbito</th>
                <th>Parámetros</th>
                <th>Inicializada</th>
                <th>Posición</th>
              </tr>
            </thead>
            <tbody>
              {filtrados.map((s, i) => (
                <tr
                  key={`${s.nombre}-${s.ambito}-${s.linea}-${i}`}
                  role="button"
                  onClick={() => alSeleccionarLinea(s.linea)}
                  title={`Resaltar línea ${s.linea} en el editor`}
                >
                  <td className="font-monospace fw-semibold">{s.nombre}</td>
                  <td>
                    <span className="badge text-bg-light border text-dark font-monospace">
                      {s.categoria}
                    </span>
                  </td>
                  <td className="font-monospace small">{s.tipoDato}</td>
                  <td className="font-monospace small">{s.ambito}</td>
                  <td className="font-monospace small">
                    {s.parametros?.length ? `(${s.parametros.join(', ')})` : '—'}
                  </td>
                  <td className={s.inicializada ? 'text-success fw-semibold small' : 'text-secondary small'}>
                    {s.inicializada ? 'Sí' : 'No'}
                  </td>
                  <td className="font-monospace small">
                    L{s.linea}:C{s.columna}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}