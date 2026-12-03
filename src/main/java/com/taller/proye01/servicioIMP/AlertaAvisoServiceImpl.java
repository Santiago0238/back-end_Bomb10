package com.taller.proye01.servicioIMP;

import java.sql.Timestamp;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.taller.proye01.DTO.AvisoAsociadoDTO;
import com.taller.proye01.model.Alerta;
import com.taller.proye01.model.AlertaAviso;
import com.taller.proye01.model.AlertaAvisoPK;
import com.taller.proye01.model.Aviso;
import com.taller.proye01.repository.AlertaAvisoRepo;
import com.taller.proye01.repository.AlertaRepo;
import com.taller.proye01.repository.AvisoRepo;
import com.taller.proye01.servicio.AlertaAvisoService;
import com.taller.proye01.servicio.AvisoService;

/**
 * Asocia avisos ciudadanos a una alerta oficial (tabla alerta_aviso).
 * - Un aviso descartado no puede respaldar una alerta.
 * - Una alerta cerrada no admite avisos nuevos.
 * - Un aviso PENDIENTE asociado pasa a EVALUADO: ya fue revisado y aceptado.
 */
@Service
public class AlertaAvisoServiceImpl implements AlertaAvisoService {

	private final AlertaAvisoRepo alertaAvisoRepo;
	private final AlertaRepo alertaRepo;
	private final AvisoRepo avisoRepo;
	private final AvisoService avisoService;

	public AlertaAvisoServiceImpl(AlertaAvisoRepo alertaAvisoRepo, AlertaRepo alertaRepo, AvisoRepo avisoRepo,
			AvisoService avisoService) {
		this.alertaAvisoRepo = alertaAvisoRepo;
		this.alertaRepo = alertaRepo;
		this.avisoRepo = avisoRepo;
		this.avisoService = avisoService;
	}

	@Override
	@Transactional(readOnly = true)
	public List<AvisoAsociadoDTO> listarAvisosDeAlerta(Integer idAlerta) {
		buscarAlerta(idAlerta);
		return alertaAvisoRepo.listarPorAlerta(idAlerta).stream()
				.map(this::convertir)
				.toList();
	}

	@Override
	@Transactional
	public AvisoAsociadoDTO asociar(Integer idAlerta, Integer idAviso) {
		Alerta alerta = buscarAlerta(idAlerta);
		Aviso aviso = avisoRepo.findById(idAviso)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró el aviso"));

		AlertaAvisoPK clave = new AlertaAvisoPK(idAlerta, idAviso);
		AlertaAviso existente = alertaAvisoRepo.findById(clave).orElse(null);
		if (existente != null) {
			// Volver a asociar el mismo aviso no duplica la fila.
			return convertir(existente);
		}

		if ("CERRADA".equalsIgnoreCase(alerta.getEstado())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"La alerta está cerrada: no se le pueden asociar avisos");
		}
		if ("DESCARTADO".equalsIgnoreCase(aviso.getEstado())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"Un aviso descartado no puede respaldar una alerta");
		}

		if (aviso.getEstado() == null || "PENDIENTE".equalsIgnoreCase(aviso.getEstado())) {
			aviso.setEstado("EVALUADO");
			avisoRepo.save(aviso);
		}

		AlertaAviso relacion = new AlertaAviso(clave, alerta, aviso, new Timestamp(System.currentTimeMillis()));
		return convertir(alertaAvisoRepo.save(relacion));
	}

	@Override
	@Transactional
	public void desasociar(Integer idAlerta, Integer idAviso) {
		AlertaAvisoPK clave = new AlertaAvisoPK(idAlerta, idAviso);
		if (!alertaAvisoRepo.existsById(clave)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "El aviso no está asociado a esta alerta");
		}
		alertaAvisoRepo.deleteById(clave);
	}

	private Alerta buscarAlerta(Integer idAlerta) {
		return alertaRepo.findById(idAlerta)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró la alerta"));
	}

	private AvisoAsociadoDTO convertir(AlertaAviso relacion) {
		return new AvisoAsociadoDTO(
				relacion.getId().getIdAlerta(),
				relacion.getFechaAsociacion(),
				avisoService.obtenerPorId(relacion.getId().getIdAviso()));
	}
}
