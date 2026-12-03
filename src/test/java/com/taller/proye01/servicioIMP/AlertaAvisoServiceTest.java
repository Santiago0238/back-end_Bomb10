package com.taller.proye01.servicioIMP;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Timestamp;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.taller.proye01.DTO.AvisoAsociadoDTO;
import com.taller.proye01.model.Alerta;
import com.taller.proye01.model.Aviso;
import com.taller.proye01.repository.AlertaAvisoRepo;
import com.taller.proye01.repository.AlertaRepo;
import com.taller.proye01.repository.AvisoRepo;
import com.taller.proye01.servicio.AlertaAvisoService;
import com.taller.proye01.servicio.AlertaService;
import com.taller.proye01.servicio.AvisoService;

/** Usa la base configurada; cada test se revierte al terminar (@Transactional). */
@SpringBootTest
@Transactional
class AlertaAvisoServiceTest {

	@Autowired private AlertaAvisoService alertaAvisoService;
	@Autowired private AlertaService alertaService;
	@Autowired private AvisoService avisoService;
	@Autowired private AlertaRepo alertaRepo;
	@Autowired private AvisoRepo avisoRepo;
	@Autowired private AlertaAvisoRepo alertaAvisoRepo;

	private Alerta alerta(String estado) {
		Alerta alerta = new Alerta();
		alerta.setNivel("ALTA");
		alerta.setEstado(estado);
		alerta.setTipoIncendio("Prueba alerta_aviso");
		alerta.setFechaEmision(new Timestamp(System.currentTimeMillis()));
		return alertaRepo.save(alerta);
	}

	private Aviso aviso(String estado) {
		Aviso aviso = new Aviso();
		aviso.setReferenciaGeografica("Prueba alerta_aviso");
		aviso.setDescripcion("Humo visible");
		aviso.setEstado(estado);
		aviso.setNivelConfianza("MEDIO");
		aviso.setFechaRegistro(new Timestamp(System.currentTimeMillis()));
		return avisoRepo.save(aviso);
	}

	@Test
	void asociaListaYDesasociaSinDuplicar() {
		Alerta alerta = alerta("ACTIVA");
		Aviso aviso = aviso("PENDIENTE");

		AvisoAsociadoDTO asociado = alertaAvisoService.asociar(alerta.getId(), aviso.getId());
		assertNotNull(asociado.fechaAsociacion());
		// Un aviso pendiente que respalda una alerta queda evaluado.
		assertEquals("EVALUADO", avisoRepo.findById(aviso.getId()).orElseThrow().getEstado());

		alertaAvisoService.asociar(alerta.getId(), aviso.getId());
		List<AvisoAsociadoDTO> lista = alertaAvisoService.listarAvisosDeAlerta(alerta.getId());
		assertEquals(1, lista.size());
		assertEquals(aviso.getId(), lista.get(0).aviso().getId());
		assertEquals(List.of(alerta.getId()), avisoService.obtenerPorId(aviso.getId()).getIdsAlertas());

		alertaAvisoService.desasociar(alerta.getId(), aviso.getId());
		assertTrue(alertaAvisoService.listarAvisosDeAlerta(alerta.getId()).isEmpty());
		assertThrows(ResponseStatusException.class, () -> alertaAvisoService.desasociar(alerta.getId(), aviso.getId()));
	}

	@Test
	void rechazaAvisoDescartadoYAlertaCerrada() {
		Alerta activa = alerta("ACTIVA");
		Alerta cerrada = alerta("CERRADA");
		Aviso descartado = aviso("DESCARTADO");
		Aviso evaluado = aviso("EVALUADO");

		assertThrows(ResponseStatusException.class, () -> alertaAvisoService.asociar(activa.getId(), descartado.getId()));
		assertThrows(ResponseStatusException.class, () -> alertaAvisoService.asociar(cerrada.getId(), evaluado.getId()));
		assertTrue(alertaAvisoService.listarAvisosDeAlerta(activa.getId()).isEmpty());
		assertTrue(alertaAvisoService.listarAvisosDeAlerta(cerrada.getId()).isEmpty());
	}

	@Test
	void eliminarAlertaOAvisoBorraSusAsociaciones() {
		Alerta alerta = alerta("ACTIVA");
		Aviso aviso1 = aviso("EVALUADO");
		Aviso aviso2 = aviso("EVALUADO");
		alertaAvisoService.asociar(alerta.getId(), aviso1.getId());
		alertaAvisoService.asociar(alerta.getId(), aviso2.getId());

		avisoService.eliminar(aviso1.getId());
		assertEquals(1, alertaAvisoService.listarAvisosDeAlerta(alerta.getId()).size());

		alertaService.eliminar(alerta.getId());
		assertFalse(alertaRepo.existsById(alerta.getId()));
		assertTrue(avisoRepo.existsById(aviso2.getId()), "El aviso se conserva; solo se quita la relación");
		assertTrue(alertaAvisoRepo.idsAlertasDeAviso(aviso2.getId()).isEmpty());
	}
}
