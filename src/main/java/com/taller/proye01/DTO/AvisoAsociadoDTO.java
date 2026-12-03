package com.taller.proye01.DTO;

import java.sql.Timestamp;

/** Aviso ciudadano asociado a una alerta (fila de alerta_aviso). */
public record AvisoAsociadoDTO(
		Integer idAlerta,
		Timestamp fechaAsociacion,
		AvisoResponseDTO aviso) {
}
