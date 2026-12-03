package com.taller.proye01.servicio;

import java.util.List;

import com.taller.proye01.DTO.AvisoAsociadoDTO;

public interface AlertaAvisoService {

	List<AvisoAsociadoDTO> listarAvisosDeAlerta(Integer idAlerta);

	AvisoAsociadoDTO asociar(Integer idAlerta, Integer idAviso);

	void desasociar(Integer idAlerta, Integer idAviso);
}
