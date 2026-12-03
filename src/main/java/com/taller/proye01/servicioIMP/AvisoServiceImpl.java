package com.taller.proye01.servicioIMP;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.PrecisionModel;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.taller.proye01.DTO.AvisoRequestDTO;
import com.taller.proye01.DTO.AvisoResponseDTO;
import com.taller.proye01.model.Alerta;
import com.taller.proye01.model.Aviso;
import com.taller.proye01.repository.AlertaAvisoRepo;
import com.taller.proye01.repository.AvisoRepo;
import com.taller.proye01.servicio.AvisoService;

@Service
public class AvisoServiceImpl implements AvisoService {

    private final AvisoRepo avisoRepo;
    private final AlertaAvisoRepo alertaAvisoRepo;

    private final GeometryFactory geometryFactory =
            new GeometryFactory(
                    new PrecisionModel(),
                    4326
            );

    public AvisoServiceImpl(AvisoRepo avisoRepo, AlertaAvisoRepo alertaAvisoRepo) {
        this.avisoRepo = avisoRepo;
        this.alertaAvisoRepo = alertaAvisoRepo;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AvisoResponseDTO> listar() {

        return avisoRepo
                .findAllByOrderByFechaRegistroDesc()
                .stream()
                .map(this::convertirDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AvisoResponseDTO obtenerPorId(Integer id) {

        Aviso aviso = buscarAviso(id);

        return convertirDTO(aviso);
    }

    @Override
    @Transactional
    public AvisoResponseDTO guardar(AvisoRequestDTO dto) {

        if (dto == null) {
            throw error(
                    HttpStatus.BAD_REQUEST,
                    "Los datos del aviso son obligatorios"
            );
        }

        String referencia = limpiar(
                dto.getReferenciaGeografica()
        );

        String descripcion = limpiar(
                dto.getDescripcion()
        );

        if (referencia == null || referencia.isBlank()) {
            throw error(
                    HttpStatus.BAD_REQUEST,
                    "La referencia geográfica es obligatoria"
            );
        }

        if (descripcion == null || descripcion.isBlank()) {
            throw error(
                    HttpStatus.BAD_REQUEST,
                    "La descripción es obligatoria"
            );
        }

        validarCoordenadas(
                dto.getLatitud(),
                dto.getLongitud()
        );

        Aviso aviso = new Aviso();

        aviso.setReferenciaGeografica(referencia);
        aviso.setDescripcion(descripcion);
        aviso.setTelefonoContacto(
                limpiar(dto.getTelefonoContacto())
        );

        aviso.setNivelConfianza(null);
        aviso.setEstado("PENDIENTE");

        aviso.setFechaRegistro(
                Timestamp.from(Instant.now())
        );

        if (
                dto.getLatitud() != null &&
                dto.getLongitud() != null
        ) {

            Point punto = geometryFactory.createPoint(
                    new Coordinate(
                            dto.getLongitud(),
                            dto.getLatitud()
                    )
            );

            punto.setSRID(4326);

            aviso.setUbicacion(punto);
        }

        Aviso guardado = avisoRepo.save(aviso);

        return convertirDTO(guardado);
    }

    @Override
    @Transactional
    public AvisoResponseDTO cambiarEstado(
            Integer id,
            String estado) {

        Aviso aviso = buscarAviso(id);

        String nuevoEstado =
                normalizarEstado(estado);

        aviso.setEstado(nuevoEstado);

        return convertirDTO(
                avisoRepo.save(aviso)
        );
    }

    @Override
    @Transactional
    public AvisoResponseDTO cambiarConfianza(
            Integer id,
            String nivelConfianza) {

        Aviso aviso = buscarAviso(id);

        String confianza =
                normalizarConfianza(nivelConfianza);

        aviso.setNivelConfianza(confianza);

        return convertirDTO(
                avisoRepo.save(aviso)
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<AvisoResponseDTO> buscarPorEstado(
            String estado) {

        String normalizado =
                normalizarEstado(estado);

        return avisoRepo
                .findByEstadoIgnoreCaseOrderByFechaRegistroDesc(
                        normalizado
                )
                .stream()
                .map(this::convertirDTO)
                .toList();
    }

    private Aviso buscarAviso(Integer id) {

        if (id == null || id <= 0) {
            throw error(
                    HttpStatus.BAD_REQUEST,
                    "El id del aviso no es válido"
            );
        }

        return avisoRepo.findById(id)
                .orElseThrow(() -> error(
                        HttpStatus.NOT_FOUND,
                        "Aviso no encontrado"
                ));
    }

    private AvisoResponseDTO convertirDTO(
            Aviso aviso) {

        Double latitud = null;
        Double longitud = null;

        if (aviso.getUbicacion() != null) {

            latitud =
                    aviso.getUbicacion().getY();

            longitud =
                    aviso.getUbicacion().getX();
        }

        return new AvisoResponseDTO(
                aviso.getId(),
                aviso.getReferenciaGeografica(),
                aviso.getDescripcion(),
                aviso.getTelefonoContacto(),
                latitud,
                longitud,
                aviso.getNivelConfianza(),
                aviso.getEstado(),
                aviso.getFechaRegistro(),
                aviso.getId() != null ? alertaAvisoRepo.idsAlertasDeAviso(aviso.getId()) : java.util.List.of()
        );
    }

    private void validarCoordenadas(
            Double latitud,
            Double longitud) {

        if (latitud == null && longitud == null) {
            return;
        }

        if (latitud == null || longitud == null) {
            throw error(
                    HttpStatus.BAD_REQUEST,
                    "Debe proporcionar latitud y longitud"
            );
        }

        if (latitud < -90 || latitud > 90) {
            throw error(
                    HttpStatus.BAD_REQUEST,
                    "La latitud no es válida"
            );
        }

        if (longitud < -180 || longitud > 180) {
            throw error(
                    HttpStatus.BAD_REQUEST,
                    "La longitud no es válida"
            );
        }
    }

    private String normalizarEstado(String valor) {

        if (valor == null || valor.isBlank()) {
            throw error(
                    HttpStatus.BAD_REQUEST,
                    "El estado es obligatorio"
            );
        }

        String estado =
                valor.trim().toUpperCase(Locale.ROOT);

        if (
                !estado.equals("PENDIENTE") &&
                !estado.equals("EVALUADO") &&
                !estado.equals("DESCARTADO")
        ) {

            throw error(
                    HttpStatus.BAD_REQUEST,
                    "Estado de aviso no válido"
            );
        }

        return estado;
    }

    private String normalizarConfianza(
            String valor) {

        if (valor == null || valor.isBlank()) {
            throw error(
                    HttpStatus.BAD_REQUEST,
                    "El nivel de confianza es obligatorio"
            );
        }

        String confianza =
                valor.trim().toUpperCase(Locale.ROOT);

        if (
                !confianza.equals("BAJO") &&
                !confianza.equals("MEDIO") &&
                !confianza.equals("ALTO")
        ) {

            throw error(
                    HttpStatus.BAD_REQUEST,
                    "Nivel de confianza no válido"
            );
        }

        return confianza;
    }

    private String limpiar(String valor) {

        if (valor == null) {
            return null;
        }

        String limpio = valor.trim();

        return limpio.isEmpty()
                ? null
                : limpio;
    }

    private ResponseStatusException error(
            HttpStatus estado,
            String mensaje) {

        return new ResponseStatusException(
                estado,
                mensaje
        );
    }

	@Override
	  @Transactional
	public void eliminar(Integer id) {
		
		  Aviso alerta = avisoRepo.findById(id)
	                .orElseThrow(() -> new RuntimeException(
	                        "No se encontró el aviso con id: " + id
	                ));
		// Primero las asociaciones con alertas (clave foránea de alerta_aviso).
		alertaAvisoRepo.eliminarPorAviso(id);
		avisoRepo.deleteById(id);
	
	}
	
}