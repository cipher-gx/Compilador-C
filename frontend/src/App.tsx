import { useEffect, useState } from 'react';
import { BarraResumen } from './components/BarraResumen';
import { BarraSuperior } from './components/BarraSuperior';
import { ConsolaDiagnosticos } from './components/ConsolaDiagnosticos';
import { PanelEditorCodigo } from './components/PanelEditorCodigo';
import { TablaTokens } from './components/TablaTokens';
import { VisorArbolAst } from './components/VisorArbolAst';
import { VistaTablaSimbolos } from './components/VistaTablaSimbolos';
import { analizarCodigo, verificarSalud } from './services/apiAnalizador';
import type { RespuestaAnalisis } from './types/analisis';

type Pestana = 'tokens' | 'ast' | 'simbolos';

const CODIGO_INICIAL = `#include <stdio.h>

int main() {
    int x = 10;
    return 0;
}
`;

export default function App() {
  // Estados principales de toda la aplicación
  const [codigo, setCodigo] = useState(CODIGO_INICIAL);
  const [nombreArchivo, setNombreArchivo] = useState<string | null>(null);
  const [resultado, setResultado] = useState<RespuestaAnalisis | null>(null);
  const [pestana, setPestana] = useState<Pestana>('tokens');
  const [lineaActiva, setLineaActiva] = useState<number | null>(null);
  const [analizando, setAnalizando] = useState(false);
  const [servidorActivo, setServidorActivo] = useState(false);
  const [errorRed, setErrorRed] = useState<string | null>(null);

  // Consulta GET /api/salud en Spring Boot
  const revisarServidor = async () => {
    const activo = await verificarSalud();
    setServidorActivo(activo);
  };

  // Se ejecuta una sola vez al abrir la página (por el arreglo vacío [])
  useEffect(() => {
    void revisarServidor();
  }, []);

  // Envía el código al servidor Java (POST /api/analizar)
  const analizar = async () => {
    setAnalizando(true);
    setErrorRed(null);
    setLineaActiva(null);

    try {
      const respuesta = await analizarCodigo(codigo);
      setResultado(respuesta);
      setServidorActivo(true);
    } catch {
      setServidorActivo(false);
      setErrorRed(
        'No se pudo conectar con el servidor Java. Verifica que Spring Boot esté encendido en el puerto 8080.'
      );
    } finally {
      setAnalizando(false);
    }
  };

  // Limpia el editor y reinicia todos los paneles de análisis
  const limpiar = () => {
    setCodigo('');
    setNombreArchivo(null);
    setResultado(null);
    setPestana('tokens');
    setLineaActiva(null);
    setErrorRed(null);
  };

  // Conjunto con los números de línea que tienen al menos un ERROR (para pintarlos en rojo)
  const lineasConError = new Set(
    (resultado?.diagnosticos ?? [])
      .filter((d) => d.severidad === 'ERROR')
      .map((d) => d.linea)
  );

  return (
    <div className="min-vh-100 d-flex flex-column gap-3 p-3">
      <BarraSuperior
        servidorActivo={servidorActivo}
        analizando={analizando}
        nombreArchivo={nombreArchivo}
        alCargarArchivo={(contenido, nombre) => {
          setCodigo(contenido);
          setNombreArchivo(nombre);
          setLineaActiva(null);
        }}
        alLimpiar={limpiar}
        alAnalizar={analizar}
        alReverificar={revisarServidor}
      />

      {errorRed && (
        <div className="alert alert-danger mb-0 py-2 px-3 small" role="alert">
          <strong>Error de conexión:</strong> {errorRed}
        </div>
      )}

      <BarraResumen resultado={resultado} />

      <main className="row g-3 flex-grow-1">
        {/* Columna izquierda: Editor de código C */}
        <div className="col-lg-5 d-flex flex-column">
          <PanelEditorCodigo
            codigo={codigo}
            alCambiar={(nuevo) => {
              setCodigo(nuevo);
              setLineaActiva(null);
            }}
            lineasConError={lineasConError}
            lineaActiva={lineaActiva}
            alAnalizar={analizar}
          />
        </div>

        {/* Columna derecha: 3 pestañas + Consola de diagnósticos */}
        <div className="col-lg-7 d-flex flex-column gap-3">
          <section className="card shadow-sm flex-grow-1">
            <div className="card-header bg-white pb-0 pt-2">
              <ul className="nav nav-tabs card-header-tabs" role="tablist">
                <li className="nav-item">
                  <button
                    type="button"
                    className={`nav-link small fw-semibold ${pestana === 'tokens' ? 'active' : ''}`}
                    onClick={() => setPestana('tokens')}
                  >
                    1. Tokens (Léxico)
                    {resultado ? ` (${resultado.tokens.length})` : ''}
                  </button>
                </li>
                <li className="nav-item">
                  <button
                    type="button"
                    className={`nav-link small fw-semibold ${pestana === 'ast' ? 'active' : ''}`}
                    onClick={() => setPestana('ast')}
                  >
                    2. Árbol AST (Sintáctico)
                  </button>
                </li>
                <li className="nav-item">
                  <button
                    type="button"
                    className={`nav-link small fw-semibold ${pestana === 'simbolos' ? 'active' : ''}`}
                    onClick={() => setPestana('simbolos')}
                  >
                    3. Tabla de Símbolos
                    {resultado ? ` (${resultado.tablaSimbolos.length})` : ''}
                  </button>
                </li>
              </ul>
            </div>

            <div className="card-body p-3">
              {!resultado ? (
                <div className="text-center text-secondary py-5 small">
                  Presiona <strong>▶ Analizar</strong> para inspeccionar los tokens, el árbol AST y
                  la tabla de símbolos.
                </div>
              ) : pestana === 'tokens' ? (
                <TablaTokens
                  directivas={resultado.directivas ?? []}
                  tokens={resultado.tokens ?? []}
                  alSeleccionarLinea={setLineaActiva}
                />
              ) : pestana === 'ast' ? (
                <VisorArbolAst
                  ast={resultado.ast}
                  alSeleccionarLinea={setLineaActiva}
                />
              ) : (
                <VistaTablaSimbolos
                  simbolos={resultado.tablaSimbolos ?? []}
                  alSeleccionarLinea={setLineaActiva}
                />
              )}
            </div>
          </section>

          <ConsolaDiagnosticos
            diagnosticos={resultado?.diagnosticos ?? []}
            yaAnalizado={resultado !== null}
            alSeleccionarLinea={setLineaActiva}
          />
        </div>
      </main>
    </div>
  );
}