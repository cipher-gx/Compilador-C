import type { RespuestaAnalisis } from '../types/analisis';

interface Props {
  resultado: RespuestaAnalisis | null;
}

export function BarraResumen({ resultado }: Props) {
  // Si todavía no se ha ejecutado ningún análisis, mostramos un aviso sencillo
  if (!resultado) {
    return (
      <div className="alert alert-light border mb-0 py-2 px-3 small text-secondary">
        Escribe código en C o carga un archivo <code>.c</code> y presiona{' '}
        <strong>▶ Analizar</strong>.
      </div>
    );
  }

  const { exito, resumen } = resultado;

  // Arreglo con las 7 tarjetas para no repetir el mismo HTML 7 veces
  const tarjetas = [
    {
      titulo: 'Estado',
      valor: exito ? '✓ Sin errores' : '✕ Con errores',
      clase: exito
        ? 'border-success bg-success-subtle text-success-emphasis'
        : 'border-danger bg-danger-subtle text-danger-emphasis',
    },
    { titulo: 'Total Tokens', valor: resumen.totalTokens, clase: '' },
    {
      titulo: 'Err. Léxicos',
      valor: resumen.erroresLexicos,
      clase: resumen.erroresLexicos > 0 ? 'border-danger bg-danger-subtle' : '',
    },
    {
      titulo: 'Err. Sintácticos',
      valor: resumen.erroresSintacticos,
      clase: resumen.erroresSintacticos > 0 ? 'border-danger bg-danger-subtle' : '',
    },
    {
      titulo: 'Err. Semánticos',
      valor: resumen.erroresSemanticos,
      clase: resumen.erroresSemanticos > 0 ? 'border-danger bg-danger-subtle' : '',
    },
    {
      titulo: 'Advertencias',
      valor: resumen.advertencias,
      clase: resumen.advertencias > 0 ? 'border-warning bg-warning-subtle' : '',
    },
    { titulo: 'Tiempo', valor: `${(resumen.tiempoMs / 1000).toFixed(3)} seg.`, clase: '' },
  ];

  return (
    <section className="row g-2">
      {tarjetas.map((t) => (
        <div key={t.titulo} className="col-6 col-md-4 col-xl">
          <div className={`card h-100 shadow-sm ${t.clase}`}>
            <div className="card-body py-2 px-3">
              <div className="text-uppercase small text-secondary">{t.titulo}</div>
              <div className="fw-bold font-monospace">{t.valor}</div>
            </div>
          </div>
        </div>
      ))}
    </section>
  );
}
