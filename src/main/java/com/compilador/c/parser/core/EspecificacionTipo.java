package com.compilador.c.parser.core;

public record EspecificacionTipo(
        String tipoBase,
        int nivelPuntero,
        boolean esConst,
        boolean esUnsigned
) {
    public String formateado() {
        StringBuilder sb = new StringBuilder();
        if (esConst) {
            sb.append("const ");
        }
        if (esUnsigned) {
            sb.append("unsigned ");
        }
        sb.append(tipoBase);
        sb.append("*".repeat(Math.max(0, nivelPuntero)));
        return sb.toString();
    }
}