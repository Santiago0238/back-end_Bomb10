package com.taller.proye01.controller;

import java.util.HashMap;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.taller.proye01.servicio.AuthService.SesionUsuario;

import com.taller.proye01.DTO.RutaDTO;
import com.taller.proye01.model.PuntoRuta;
import com.taller.proye01.model.Ruta;
import com.taller.proye01.repository.PuntoRutaRepo;
import com.taller.proye01.repository.RutaRepo;
import com.taller.proye01.servicio.RutaService;

@RestController
@RequestMapping("/api/rutas")
@CrossOrigin("*")
public class RutaController {

    private final RutaService rutaService;
    private final RutaRepo rutaRepo;
    private final PuntoRutaRepo prutaRepo;

    public RutaController(RutaService rutaService, RutaRepo rutaRepo, PuntoRutaRepo prutaRepo) {
        this.rutaService = rutaService;
        this.rutaRepo = rutaRepo;
        this.prutaRepo = prutaRepo;
    }

    // Listado de gestión: ruta + usuario que la cargó + estado de verificación.
    // La línea y los puntos de interés se obtienen de /api/rutas/geojson.
    @GetMapping
    public List<Map<String, Object>> listarRutasCompletas() {
        return rutaService.listarParaGestion();
    }

    // Verificación: { "estado": "VERIFICADA" | "RECHAZADA" | "PENDIENTE", "observacion": "..." }.
    // Quien verifica es siempre el usuario de la sesión.
    @PutMapping("/{id}/verificacion")
    public ResponseEntity<Map<String, Object>> verificarRuta(
            @PathVariable Integer id,
            @RequestBody Map<String, Object> payload,
            @AuthenticationPrincipal SesionUsuario sesion) {

        if (sesion == null || sesion.id() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Debe iniciar sesión");
        }

        Object estado = payload.get("estado");
        Object observacion = payload.get("observacion");
        return ResponseEntity.ok(rutaService.verificarRuta(
                id,
                estado != null ? estado.toString() : null,
                observacion != null ? observacion.toString() : null,
                sesion.id()));
    }
    @PostMapping(
    	    value = "/importar/kml",
    	    consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    	)
    	public ResponseEntity<Map<String, Object>> importarKml(

    	        @RequestParam("archivo") MultipartFile archivo,

    	        @RequestParam(
    	            value = "usuarioId",
    	            required = false
    	        ) Integer usuarioId,

    	        @RequestParam(
    	            value = "nombre",
    	            required = false
    	        ) String nombre,

    	        @RequestParam(
    	            value = "descripcion",
    	            required = false
    	        ) String descripcion,

    	        @AuthenticationPrincipal SesionUsuario sesion

    	) {

    	    // El autor es el usuario de la sesión (JWT), no el usuarioId que envíe el
    	    // cliente: así "Cargada por" siempre corresponde a quien subió el KML.
    	    if (sesion == null || sesion.id() == null) {
    	        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Debe iniciar sesión");
    	    }
    	    usuarioId = sesion.id();

    	    try {

    	        if (archivo.isEmpty()) {
    	            return ResponseEntity
    	                    .badRequest()
    	                    .body(Map.of(
    	                        "error",
    	                        "El archivo KML está vacío"
    	                    ));
    	        }

    	        Map<String, Object> resultado =
    	                rutaService.registrarRutaDesdeKml(
    	                    archivo.getInputStream(),
    	                    usuarioId,
    	                    nombre,
    	                    descripcion
    	                );

    	        return ResponseEntity.ok(resultado);

    	    } catch (Exception e) {

    	        return ResponseEntity
    	                .badRequest()
    	                .body(Map.of(
    	                    "error",
    	                    e.getMessage()
    	                ));
    	    }
    	}

    @GetMapping("/geojson")
    public ResponseEntity<Map<String, Object>> listarComoGeoJSON() {
        return ResponseEntity.ok(rutaService.listarComoGeoJSON());
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> registrarRuta(
            @RequestBody Map<String, Object> payload,
            @AuthenticationPrincipal SesionUsuario sesion) {

        // El autor de la ruta es siempre el usuario de la sesión (JWT),
        // no un valor enviado por el cliente.
        if (sesion == null || sesion.id() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Debe iniciar sesión");
        }

        Map<String, Object> datos = new HashMap<>(payload);
        datos.put("usuarioId", sesion.id());

        return ResponseEntity.ok(rutaService.registrarRuta(datos));
    }

    @GetMapping(
        value = "/{id}/kml",
        produces = "application/vnd.google-earth.kml+xml"
    )
    public ResponseEntity<byte[]> exportarKml(
            @PathVariable Integer id) {

        return rutaService.exportarKml(id);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> editarRuta(
            @PathVariable Integer id,
            @RequestBody Ruta datosActualizados) {

        return ResponseEntity.ok(rutaService.editarRuta(id, datosActualizados));
    }

    @GetMapping("/filtrar")
    public ResponseEntity<List<RutaDTO>> filtrarRutas(
            @RequestParam String wktArea) {

        return ResponseEntity.ok(rutaService.filtrarRutas(wktArea));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> eliminarRuta(
            @PathVariable Integer id) {

        return ResponseEntity.ok(rutaService.eliminarRuta(id));
    }
}