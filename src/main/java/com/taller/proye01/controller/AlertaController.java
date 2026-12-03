package com.taller.proye01.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.taller.proye01.DTO.AlertaRequestDTO;
import com.taller.proye01.DTO.AlertaResponseDTO;
import com.taller.proye01.DTO.AvisoAsociadoDTO;
import com.taller.proye01.DTO.ComunidadAlertaDTO;
import com.taller.proye01.DTO.UsuarioAlertaDTO;
import com.taller.proye01.model.Alerta;
import com.taller.proye01.servicio.AlertaAvisoService;
import com.taller.proye01.servicio.AlertaService;

@RestController
@RequestMapping("/api/alertas")
@CrossOrigin(origins = "*")
public class AlertaController {

	private final AlertaService alertaService;
	private final AlertaAvisoService alertaAvisoService;

	public AlertaController(AlertaService alertaService, AlertaAvisoService alertaAvisoService) {
		this.alertaService = alertaService;
		this.alertaAvisoService = alertaAvisoService;
	}

	// ---------- Avisos ciudadanos que respaldan la alerta (alerta_aviso) ----------

	@GetMapping("/{id}/avisos")
	public ResponseEntity<List<AvisoAsociadoDTO>> listarAvisos(@PathVariable Integer id) {
		return ResponseEntity.ok(alertaAvisoService.listarAvisosDeAlerta(id));
	}

	@PostMapping("/{id}/avisos/{idAviso}")
	public ResponseEntity<AvisoAsociadoDTO> asociarAviso(@PathVariable Integer id, @PathVariable Integer idAviso) {
		return ResponseEntity.ok(alertaAvisoService.asociar(id, idAviso));
	}

	@DeleteMapping("/{id}/avisos/{idAviso}")
	public ResponseEntity<Void> desasociarAviso(@PathVariable Integer id, @PathVariable Integer idAviso) {
		alertaAvisoService.desasociar(id, idAviso);
		return ResponseEntity.noContent().build();
	}

	@GetMapping
	public ResponseEntity<List<AlertaResponseDTO>> listar() {

		List<AlertaResponseDTO> alertas = alertaService.listar()
				.stream()
				.map(this::convertirDTO)
				.toList();

		return ResponseEntity.ok(alertas);
	}
	
	@DeleteMapping("/{id}")
	public ResponseEntity<Void> eliminar(@PathVariable Integer id) {
	    alertaService.eliminar(id);
	    return ResponseEntity.noContent().build();
	}

	@GetMapping("/{id}")
	public ResponseEntity<AlertaResponseDTO> obtenerPorId(@PathVariable Integer id) {

		Alerta alerta = alertaService.obtenerPorId(id);

		return ResponseEntity.ok(convertirDTO(alerta));
	}

	@GetMapping("/activas")
	public ResponseEntity<List<AlertaResponseDTO>> listarActivas() {

		List<AlertaResponseDTO> alertas = alertaService.listarActivas()
				.stream()
				.map(this::convertirDTO)
				.toList();

		return ResponseEntity.ok(alertas);
	}

	@GetMapping("/historial")
	public ResponseEntity<List<AlertaResponseDTO>> listarHistorial() {

		List<AlertaResponseDTO> alertas = alertaService.listarHistorial()
				.stream()
				.map(this::convertirDTO)
				.toList();

		return ResponseEntity.ok(alertas);
	}

	@PostMapping
	public ResponseEntity<?> guardar(@RequestBody AlertaRequestDTO dto) {

		Alerta guardada = alertaService.guardarDesdeDTO(dto);

		Map<String, Object> response = new HashMap<>();

		response.put("id", guardada.getId());
		response.put("estado", guardada.getEstado());
		response.put("mensaje", "Alerta guardada exitosamente");

		return ResponseEntity.ok(response);
	}

	@PutMapping("/{id}")
	public ResponseEntity<AlertaResponseDTO> actualizar(
			@PathVariable Integer id,
			@RequestBody AlertaRequestDTO dto) {

		Alerta actualizada = alertaService.actualizarDesdeDTO(id, dto);

		return ResponseEntity.ok(convertirDTO(actualizada));
	}

	@PutMapping("/{id}/estado")
	public ResponseEntity<AlertaResponseDTO> cambiarEstado(
			@PathVariable Integer id,
			@RequestBody Map<String, Object> payload) {

		Object estadoObject = payload.get("estado");

		if (estadoObject == null) {
			throw new RuntimeException("El campo estado es obligatorio");
		}

		Alerta actualizada = alertaService.cambiarEstado(
				id,
				estadoObject.toString()
		);

		return ResponseEntity.ok(convertirDTO(actualizada));
	}

	@PutMapping("/{id}/publicar")
	public ResponseEntity<?> publicar(@PathVariable Integer id) {

		Alerta publicada = alertaService.publicar(id);

		Map<String, Object> response = new HashMap<>();

		response.put("id", publicada.getId());
		response.put("estado", publicada.getEstado());
		response.put("fechaPublicacion", publicada.getFechaPublicacion());
		response.put("mensaje", "Alerta publicada exitosamente");

		return ResponseEntity.ok(response);
	}

	@PutMapping("/{id}/cerrar")
	public ResponseEntity<?> cerrar(@PathVariable Integer id) {

		Alerta cerrada = alertaService.cerrar(id);

		Map<String, Object> response = new HashMap<>();

		response.put("id", cerrada.getId());
		response.put("estado", cerrada.getEstado());
		response.put("fechaCierre", cerrada.getFechaCierre());
		response.put("mensaje", "Alerta cerrada exitosamente");

		return ResponseEntity.ok(response);
	}

	@GetMapping("/buscar/severidad")
	public ResponseEntity<List<AlertaResponseDTO>> buscarPorSeveridad(
			@RequestParam String severidad) {

		List<AlertaResponseDTO> alertas = alertaService.buscarPorSeveridad(severidad)
				.stream()
				.map(this::convertirDTO)
				.toList();

		return ResponseEntity.ok(alertas);
	}

	@GetMapping("/buscar/estado")
	public ResponseEntity<List<AlertaResponseDTO>> buscarPorEstado(
			@RequestParam String estado) {

		List<AlertaResponseDTO> alertas = alertaService.buscarPorEstado(estado)
				.stream()
				.map(this::convertirDTO)
				.toList();

		return ResponseEntity.ok(alertas);
	}

	@GetMapping("/buscar")
	public ResponseEntity<List<AlertaResponseDTO>> buscarPorTexto(
			@RequestParam(required = false) String texto) {

		List<AlertaResponseDTO> alertas = alertaService.buscarPorTexto(texto)
				.stream()
				.map(this::convertirDTO)
				.toList();

		return ResponseEntity.ok(alertas);
	}

	private AlertaResponseDTO convertirDTO(Alerta alerta) {

		UsuarioAlertaDTO usuarioDTO = null;

		if (alerta.getUsuario() != null) {

			usuarioDTO = new UsuarioAlertaDTO(
					alerta.getUsuario().getId(),
					alerta.getUsuario().getNombre()
			);
		}

		ComunidadAlertaDTO comunidadDTO = null;

		if (alerta.getComunidad() != null) {
			comunidadDTO = new ComunidadAlertaDTO(
					alerta.getComunidad().getId(),
					alerta.getComunidad().getNombre()
			);
		}

		Double latitud = null;
		Double longitud = null;

		if (alerta.getPuntoUbicacion() != null) {

			latitud = alerta.getPuntoUbicacion().getY();
			longitud = alerta.getPuntoUbicacion().getX();
		}

		return new AlertaResponseDTO(
				alerta.getId(),
				usuarioDTO,
				comunidadDTO,
				alerta.getTipoIncendio(),
				alerta.getNivel(),
				alerta.getEstado(),
				alerta.getDescripcion(),
				alerta.getFechaEmision(),
				alerta.getFechaActualizacion(),
				alerta.getFechaPublicacion(),
				alerta.getFechaCierre(),
				latitud,
				longitud
		);
	}
}