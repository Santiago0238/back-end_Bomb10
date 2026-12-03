package com.taller.proye01.servicioIMP;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.PrecisionModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.taller.proye01.model.Ruta;
import com.taller.proye01.model.Usuario;
import com.taller.proye01.repository.RutaRepo;
import com.taller.proye01.repository.UsuarioRepo;
import com.taller.proye01.servicio.RutaService;

/** Usa la base configurada; cada test se revierte al terminar (@Transactional). */
@SpringBootTest
@Transactional
class RutaVerificacionTest {

	@Autowired private RutaService rutaService;
	@Autowired private RutaRepo rutaRepo;
	@Autowired private UsuarioRepo usuarioRepo;
	@Autowired private jakarta.persistence.EntityManager em;

	private Ruta ruta(Usuario autor) {
		GeometryFactory fabrica = new GeometryFactory(new PrecisionModel(), 4326);
		Ruta ruta = new Ruta();
		ruta.setNombre("Prueba verificación");
		ruta.setUsuarioId(autor.getId());
		ruta.setDistanciaKm(BigDecimal.ONE);
		ruta.setFechaCreacion(new Timestamp(System.currentTimeMillis()));
		ruta.setRutaLinea(fabrica.createLineString(new Coordinate[] {
				new Coordinate(-64.80, -21.56, 0), new Coordinate(-64.79, -21.55, 0) }));
		Ruta guardada = rutaRepo.saveAndFlush(ruta);
		// Como entre dos peticiones: la ruta se vuelve a leer desde la base.
		em.clear();
		return guardada;
	}

	private Map<String, Object> enListado(Integer id) {
		return rutaService.listarParaGestion().stream()
				.filter(r -> id.equals(r.get("id"))).findFirst().orElseThrow();
	}

	@Test
	void unaRutaNuevaQuedaPendienteYMuestraQuienLaCargo() {
		Usuario autor = usuarioRepo.findAll().get(0);
		Ruta ruta = ruta(autor);

		Map<String, Object> fila = enListado(ruta.getId());
		assertEquals("PENDIENTE", fila.get("estadoVerificacion"));
		assertEquals(autor.getNombre(), fila.get("usuarioNombre"));
		assertNull(fila.get("verificadoPorNombre"));
	}

	@Test
	void verificarRechazarYVolverAPendiente() {
		Usuario autor = usuarioRepo.findAll().get(0);
		Ruta ruta = ruta(autor);

		Map<String, Object> verificada = rutaService.verificarRuta(ruta.getId(), "verificada", " Recorrido confirmado ", autor.getId());
		assertEquals("VERIFICADA", verificada.get("estadoVerificacion"));
		assertEquals(autor.getNombre(), verificada.get("verificadoPorNombre"));
		assertNotNull(verificada.get("fechaVerificacion"));
		assertEquals("Recorrido confirmado", verificada.get("observacionVerificacion"));

		// Rechazar exige motivo; un estado desconocido no se acepta.
		assertThrows(ResponseStatusException.class, () -> rutaService.verificarRuta(ruta.getId(), "RECHAZADA", "  ", autor.getId()));
		assertThrows(ResponseStatusException.class, () -> rutaService.verificarRuta(ruta.getId(), "APROBADA", null, autor.getId()));

		Map<String, Object> rechazada = rutaService.verificarRuta(ruta.getId(), "RECHAZADA", "El trazo no coincide con el sendero", autor.getId());
		assertEquals("RECHAZADA", rechazada.get("estadoVerificacion"));

		Map<String, Object> pendiente = rutaService.verificarRuta(ruta.getId(), "PENDIENTE", null, autor.getId());
		assertEquals("PENDIENTE", pendiente.get("estadoVerificacion"));
		assertNull(pendiente.get("verificadoPorNombre"));
		assertNull(pendiente.get("fechaVerificacion"));
	}
}
