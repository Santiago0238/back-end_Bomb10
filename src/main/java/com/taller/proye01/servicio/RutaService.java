package com.taller.proye01.servicio;

import java.io.InputStream;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;

import com.taller.proye01.DTO.RutaDTO;
import com.taller.proye01.model.Ruta;

public interface RutaService {

    List<RutaDTO> listarRutas();

    /** Listado de gestión: datos de la ruta, quién la cargó y su verificación. */
    List<Map<String, Object>> listarParaGestion();

    /** Cambia el estado de verificación (PENDIENTE, VERIFICADA o RECHAZADA). */
    Map<String, Object> verificarRuta(Integer id, String estado, String observacion, Integer idVerificador);

    Map<String, Object> listarComoGeoJSON();

    Map<String, Object> registrarRuta(Map<String, Object> payload);

    Map<String, Object> editarRuta(Integer id, Ruta datosActualizados);

    List<RutaDTO> filtrarRutas(String wktArea);

    Map<String, Object> eliminarRuta(Integer id);

	ResponseEntity<byte[]> exportarKml(Integer id);
	Map<String, Object> registrarRutaDesdeKml(
		    InputStream kmlInputStream,
		    Integer usuarioId,
		    String nombreRuta,
		    String descripcionRuta
		);
}