import { useEffect, useRef, type KeyboardEvent } from 'react';

interface Props {
  codigo: string;
  alCambiar: (nuevo: string) => void;
  lineasConError: Set<number>;
  lineaActiva: number | null;
  alAnalizar: () => void;
}

export function PanelEditorCodigo({
  codigo,
  alCambiar,
  lineasConError,
  lineaActiva,
  alAnalizar,
}: Props) {
  // Referencias a los 3 elementos para mover su scroll al mismo tiempo
  const textareaRef = useRef<HTMLTextAreaElement | null>(null);
  const numerosRef = useRef<HTMLDivElement | null>(null);
  const fondoRef = useRef<HTMLDivElement | null>(null);

  // Partimos el texto en saltos de línea para saber cuántos números dibujar
  const lineas = codigo.split('\n');

  // Cuando el usuario baja o sube en el texto, movemos igual los números y el fondo
  const sincronizarScroll = () => {
    const top = textareaRef.current?.scrollTop ?? 0;
    if (numerosRef.current) numerosRef.current.scrollTop = top;
    if (fondoRef.current) fondoRef.current.scrollTop = top;
  };

  // Si hacen clic en un error/token/AST, desplazamos el editor hasta esa línea
  useEffect(() => {
    if (lineaActiva === null || !textareaRef.current) return;
    textareaRef.current.scrollTop = Math.max(0, (lineaActiva - 3) * 24);
    sincronizarScroll();
  }, [lineaActiva]);

  // Atajos cómodos de teclado: Ctrl+Enter analiza y Tab inserta 4 espacios
  const manejarTecla = (e: KeyboardEvent<HTMLTextAreaElement>) => {
    if ((e.ctrlKey || e.metaKey) && e.key === 'Enter') {
      e.preventDefault();
      alAnalizar();
    } else if (e.key === 'Tab') {
      e.preventDefault();
      const el = e.currentTarget;
      const inicio = el.selectionStart;
      alCambiar(codigo.slice(0, inicio) + '    ' + codigo.slice(el.selectionEnd));
      requestAnimationFrame(() => {
        el.selectionStart = el.selectionEnd = inicio + 4;
      });
    }
  };

  return (
    <section className="card h-100 shadow-sm overflow-hidden">
      <div className="card-header bg-white d-flex justify-content-between py-2">
        <span className="fw-semibold small">Editor de Código C</span>
        <span className="text-secondary font-monospace small">
          {lineas.length} líneas{lineaActiva ? ` · Línea ${lineaActiva}` : ''}
        </span>
      </div>

      <div className="editor-contenedor flex-grow-1">
        {/* Capa 1: Números de línea */}
        <div ref={numerosRef} className="editor-numeros" aria-hidden="true">
          {lineas.map((_, i) => {
            const num = i + 1;
            const cls =
              lineaActiva === num
                ? 'linea-activa'
                : lineasConError.has(num)
                  ? 'linea-error'
                  : '';
            return (
              <div key={num} className={`numero-linea ${cls}`}>
                {num}
              </div>
            );
          })}
        </div>

        <div className="editor-superficie">
          {/* Capa 2: Fondo de colores detrás de cada renglón */}
          <div ref={fondoRef} className="editor-capa-fondo" aria-hidden="true">
            {lineas.map((_, i) => {
              const num = i + 1;
              const cls =
                lineaActiva === num
                  ? 'linea-activa-fondo'
                  : lineasConError.has(num)
                    ? 'linea-error-fondo'
                    : '';
              return <div key={num} className={`fondo-linea ${cls}`} />;
            })}
          </div>

          {/* Capa 3: Caja de texto donde escribe el usuario */}
          <textarea
            ref={textareaRef}
            className="editor-textarea"
            value={codigo}
            onChange={(e) => alCambiar(e.target.value)}
            onScroll={sincronizarScroll}
            onKeyDown={manejarTecla}
            spellCheck={false}
            placeholder="Escribe o pega tu código en C aquí..."
          />
        </div>
      </div>
    </section>
  );
}
