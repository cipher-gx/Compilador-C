import { useRef, type ChangeEvent } from 'react';

// Datos y funciones que App.tsx le pasa a esta barra
interface Props {
  servidorActivo: boolean;
  analizando: boolean;
  nombreArchivo: string | null;
  alCargarArchivo: (contenido: string, nombre: string) => void;
  alLimpiar: () => void;
  alAnalizar: () => void;
  alReverificar: () => void;
}

export function BarraSuperior({
  servidorActivo,
  analizando,
  nombreArchivo,
  alCargarArchivo,
  alLimpiar,
  alAnalizar,
  alReverificar,
}: Props) {
  // Referencia para abrir el selector de archivos oculto desde un botón bonito
  const inputRef = useRef<HTMLInputElement | null>(null);

  // Lee un archivo .c desde la computadora del usuario sin enviarlo todavía
  const leerArchivo = async (e: ChangeEvent<HTMLInputElement>) => {
    const archivo = e.target.files?.[0];
    if (!archivo) return;
    const texto = await archivo.text();
    alCargarArchivo(texto, archivo.name);
    e.target.value = '';
  };

  const manejarLimpiar = () => {
    if (inputRef.current) {
      inputRef.current.value = '';
    }
    alLimpiar();
  };

  return (
    <nav className="navbar bg-white border rounded-3 px-3 py-2 shadow-sm">
      <div className="container-fluid px-0 gap-2">
        {/* Logo y título */}
        <div className="d-flex align-items-center gap-2">
          <div>
            <h1 className="h5 mb-0 fw-bold">Analizador de Código C</h1>
            <small className="text-secondary">
              Léxico - Sintáctico - Semántico{nombreArchivo ? ` — ${nombreArchivo}` : ''}
            </small>
          </div>
        </div>

        {/* Botones de control */}
        <div className="d-flex flex-wrap align-items-center gap-2">
          <button
            type="button"
            className={`btn btn-sm rounded-pill ${
              servidorActivo ? 'btn-outline-success' : 'btn-outline-danger'
            }`}
            onClick={alReverificar}
          >
            ● {servidorActivo ? 'Servidor Activo' : 'Servidor Apagado'}
          </button>

          <button
            type="button"
            className="btn btn-sm btn-outline-secondary"
            onClick={manejarLimpiar}
            disabled={analizando}
            title="Vaciar el editor y reiniciar los resultados"
          >
            Limpiar
          </button>

          <input
            ref={inputRef}
            type="file"
            accept=".c,.h,.txt"
            onChange={leerArchivo}
            className="d-none"
          />
          <button
            type="button"
            className="btn btn-sm btn-outline-secondary"
            onClick={() => inputRef.current?.click()}
          >
            Cargar archivo .c
          </button>

          <button
            type="button"
            className="btn btn-sm btn-primary fw-semibold px-3"
            onClick={alAnalizar}
            disabled={analizando}
          >
            {analizando ? 'Analizando...' : '▶ Analizar'}
          </button>
        </div>
      </div>
    </nav>
  );
}