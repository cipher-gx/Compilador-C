import type { RespuestaAnalisis } from '../types/analisis';

// 1. Revisa si Spring Boot está encendido (GET /api/salud)
export async function verificarSalud(): Promise<boolean> {
  try {
    const respuesta = await fetch('/api/salud');
    return respuesta.ok;
  } catch {
    return false;
  }
}

// 2. Envía el código C al servidor Java y recibe el análisis (POST /api/analizar)
export async function analizarCodigo(codigoFuente: string): Promise<RespuestaAnalisis> {
  const respuesta = await fetch('/api/analizar', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ codigoFuente }),
  });

  if (!respuesta.ok) {
    throw new Error(`Error del servidor (HTTP ${respuesta.status})`);
  }

  return (await respuesta.json()) as RespuestaAnalisis;
}
