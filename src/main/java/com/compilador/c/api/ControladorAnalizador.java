package com.compilador.c.api;

import java.util.Map;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.compilador.c.model.RespuestaAnalisis;
import com.compilador.c.model.SolicitudAnalisis;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = {"http://localhost:5173", "http://127.0.0.1:5173"})
public class ControladorAnalizador {

    private final ServicioPipelineCompilador pipeline;

    public ControladorAnalizador(ServicioPipelineCompilador pipeline) {
        this.pipeline = pipeline;
    }

    @GetMapping("/salud")
    public Map<String, String> salud() {
        return Map.of(
                "estado", "ACTIVO",
                "servicio", "analizador-c"
        );
    }

    @PostMapping("/analizar")
    public RespuestaAnalisis analizar(@RequestBody(required = false) SolicitudAnalisis solicitud) {
        String codigoFuente = (solicitud == null) ? "" : solicitud.codigoFuente();
        return pipeline.analizar(codigoFuente);
    }
}