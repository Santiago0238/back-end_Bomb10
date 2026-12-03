package com.taller.proye01.servicioIMP;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Timestamp;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.taller.proye01.DTO.AlertaRequestDTO;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.PrecisionModel;

import com.taller.proye01.model.Alerta;
import com.taller.proye01.model.Comunidad;
import com.taller.proye01.repository.AlertaRepo;
import com.taller.proye01.repository.comunidadRepo;
import com.taller.proye01.servicio.AlertaService;

/** Caso de uso "Modificar alerta". Cada test se revierte al terminar. */
@SpringBootTest
@Transactional
class AlertaModificarTest {

	@Autowired private AlertaService alertaService;
	@Autowired private AlertaRepo alertaRepo;
	@Autowired private comunidadRepo comunidadRepo;

	private Comunidad comunidad(String nombre, double lon, double lat) {
		Comunidad c = new Comunidad();
		c.setNombre(nombre);
		c.setUbicacion(new GeometryFactory(new PrecisionModel(), 4326).createPoint(new Coordinate(lon, lat)));
		return comunidadRepo.saveAndFlush(c);
	}

	private final Timestamp hace1h = new Timestamp(System.currentTimeMillis() - 3_600_000);

	private Alerta alerta(String estado) {
		Alerta alerta = new Alerta();
		alerta.setTipoIncendio("Incendio forestal");
		alerta.setNivel("BAJA");
		alerta.setEstado(estado);
		alerta.setDescripcion("Humo leve");
		alerta.setFechaEmision(hace1h);
		alerta.setFechaActualizacion(hace1h);
		return alertaRepo.saveAndFlush(alerta);
	}

	private AlertaRequestDTO datos(String nivel, String descripcion) {
		return new AlertaRequestDTO(null, null, "Incendio de interfaz", nivel, descripcion, -21.56, -64.80);
	}

	@Test
	void actualizaLosDatosYLaFechaDeModificacion() {
		Alerta original = alerta("ACTIVA");

		Alerta modificada = alertaService.actualizarDesdeDTO(original.getId(), datos("alta", " Fuego activo "));

		assertEquals("Incendio de interfaz", modificada.getTipoIncendio());
		assertEquals("ALTA", modificada.getNivel());
		assertEquals("Fuego activo", modificada.getDescripcion());
		assertEquals(-64.80, modificada.getPuntoUbicacion().getX(), 1e-9);
		assertTrue(modificada.getFechaActualizacion().after(hace1h));
		assertEquals(hace1h, modificada.getFechaEmision());
		assertEquals("ACTIVA", modificada.getEstado());
	}

	@Test
	void alertaInexistenteDevuelve404() {
		ResponseStatusException error = assertThrows(ResponseStatusException.class,
				() -> alertaService.actualizarDesdeDTO(-1, datos("MEDIA", "x")));
		assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
	}

	@Test
	void datosInvalidosNoActualizanLaTabla() {
		Alerta original = alerta("PUBLICADA");
		Integer id = original.getId();

		assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class,
				() -> alertaService.actualizarDesdeDTO(id, datos("ROJA", "Nivel inexistente"))).getStatusCode());
		assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class,
				() -> alertaService.actualizarDesdeDTO(id, datos("ALTA", "  "))).getStatusCode());
		assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class,
				() -> alertaService.actualizarDesdeDTO(id, datos("ALTA", "x".repeat(256)))).getStatusCode());

		Alerta guardada = alertaRepo.findById(id).orElseThrow();
		assertEquals("BAJA", guardada.getNivel());
		assertEquals("Humo leve", guardada.getDescripcion());
		assertEquals(hace1h, guardada.getFechaActualizacion());
	}

	@Test
	void alertaCerradaNoSeModifica() {
		Alerta cerrada = alerta("CERRADA");
		ResponseStatusException error = assertThrows(ResponseStatusException.class,
				() -> alertaService.actualizarDesdeDTO(cerrada.getId(), datos("ALTA", "Cambio")));
		assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
	}

	@Test
	void guardaLaComunidadElegidaOLaMasCercana() {
		// Punto de prueba lejos de cualquier comunidad real, con una comunidad justo encima.
		Comunidad cercana = comunidad("Prueba cercana", 10.0001, 10.0001);
		Comunidad elegida = comunidad("Prueba elegida", 11.0, 11.0);
		Alerta original = alerta("ACTIVA");

		AlertaRequestDTO automatica = new AlertaRequestDTO(null, null, "Incendio forestal", "MEDIA", "Auto", 10.0, 10.0);
		assertEquals(cercana.getId(), alertaService.actualizarDesdeDTO(original.getId(), automatica).getComunidad().getId());

		AlertaRequestDTO manual = new AlertaRequestDTO(null, elegida.getId(), "Incendio forestal", "MEDIA", "Manual", 10.0, 10.0);
		assertEquals(elegida.getId(), alertaService.actualizarDesdeDTO(original.getId(), manual).getComunidad().getId());

		AlertaRequestDTO inexistente = new AlertaRequestDTO(null, -5, "Incendio forestal", "MEDIA", "X", 10.0, 10.0);
		assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class,
				() -> alertaService.actualizarDesdeDTO(original.getId(), inexistente)).getStatusCode());

		// Eliminar la comunidad deja la alerta sin comunidad, no la borra.
		alertaRepo.quitarComunidad(elegida.getId());
		assertEquals(null, alertaRepo.findById(original.getId()).orElseThrow().getComunidad());
	}
}
