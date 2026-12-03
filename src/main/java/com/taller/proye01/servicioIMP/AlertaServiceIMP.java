package com.taller.proye01.servicioIMP;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.PrecisionModel;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.taller.proye01.DTO.AlertaRequestDTO;
import com.taller.proye01.model.Alerta;
import com.taller.proye01.model.Comunidad;
import com.taller.proye01.model.Usuario;
import com.taller.proye01.repository.AlertaAvisoRepo;
import com.taller.proye01.repository.AlertaRepo;
import com.taller.proye01.repository.NotificacionRepo;
import com.taller.proye01.repository.comunidadRepo;
import com.taller.proye01.repository.UsuarioRepo;
import com.taller.proye01.servicio.AlertaService;
import com.taller.proye01.servicio.NotificacionService;

@Service
public class AlertaServiceIMP implements AlertaService {

    private final AlertaRepo alertaRepo;
    private final UsuarioRepo usuarioRepo;
    private final comunidadRepo comunidadRepository;
 

    private final NotificacionService notificacionService;
    
    private final NotificacionRepo notificacionrepo;

    private final AlertaAvisoRepo alertaAvisoRepo;
    
    private final GeometryFactory geometryFactory =
            new GeometryFactory(
                    new PrecisionModel(),
                    4326
            );

    public AlertaServiceIMP(
            AlertaRepo alertaRepository,
            NotificacionRepo notificacionrepo,
            UsuarioRepo usuarioRepository,
            comunidadRepo comunidadRepository,
            NotificacionService notificacionService,
            AlertaAvisoRepo alertaAvisoRepo) {

        this.alertaRepo = alertaRepository;
        this.usuarioRepo = usuarioRepository;
        this.comunidadRepository = comunidadRepository;
        this.notificacionService = notificacionService;
        this.notificacionrepo = notificacionrepo;
        this.alertaAvisoRepo = alertaAvisoRepo;
    }

    // =========================================================
    // LISTAR TODAS
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public List<Alerta> listar() {
        return alertaRepo.findAll();
    }

    // =========================================================
    // OBTENER POR ID
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public Alerta obtenerPorId(Integer id) {

        if (id == null) {
            throw new RuntimeException(
                    "El ID de la alerta es obligatorio"
            );
        }

        return buscarExistente(id);
    }

    // Caso de uso "Modificar alerta", curso alternativo 2A: si la alerta no
    // existe no se permite continuar (404 con motivo legible).
    private Alerta buscarExistente(Integer id) {
        if (id == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El ID de la alerta es obligatorio");
        }
        return alertaRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "La alerta #" + id + " no existe o fue eliminada"));
    }

    // =========================================================
    // LISTAR ACTIVAS
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public List<Alerta> listarActivas() {
        return alertaRepo.listarActivas();
    }

    // =========================================================
    // LISTAR HISTORIAL
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public List<Alerta> listarHistorial() {
        return alertaRepo.listarHistorial();
    }

     // Asegúrate de agregarlo como dependencia en los atributos de la clase y en el constructor

    @Override
    @Transactional
    public void eliminar(Integer id) {
        Alerta alerta = alertaRepo.findById(id)
                .orElseThrow(() -> new RuntimeException(
                        "No se encontró la alerta con id: " + id
                ));

     
        notificacionrepo.deleteByAlertaId(id);
        // Avisos asociados (alerta_aviso): se quita la relación, no el aviso.
        alertaAvisoRepo.eliminarPorAlerta(id);

    
        alertaRepo.delete(alerta);
    }

    @Override
    @Transactional
    public Alerta guardar(Alerta alerta) {

        if (alerta == null) {
            throw new RuntimeException(
                    "La alerta no puede ser nula"
            );
        }

        validarDatos(
                alerta.getTipoIncendio(),
                alerta.getNivel(),
                alerta.getDescripcion()
        );

        alerta.setTipoIncendio(
                alerta.getTipoIncendio().trim()
        );

        alerta.setNivel(
                normalizarNivel(alerta.getNivel())
        );

        alerta.setDescripcion(
                alerta.getDescripcion().trim()
        );

        alerta.setEstado("ACTIVA");

        Timestamp ahora =
                new Timestamp(
                        System.currentTimeMillis()
                );

        if (alerta.getFechaEmision() == null) {
            alerta.setFechaEmision(ahora);
        }

        alerta.setFechaActualizacion(ahora);
        alerta.setFechaPublicacion(null);
        alerta.setFechaCierre(null);

        return alertaRepo.save(alerta);
    }

    // =========================================================
    // ACTUALIZAR ENTIDAD
    // =========================================================

    @Override
    @Transactional
    public Alerta actualizar(
            Integer id,
            Alerta alerta) {

        if (id == null) {
            throw new RuntimeException(
                    "El ID de la alerta es obligatorio"
            );
        }

        if (alerta == null) {
            throw new RuntimeException(
                    "La información de la alerta es obligatoria"
            );
        }

        Alerta actual =
                alertaRepo.findById(id)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Alerta no encontrada"
                                )
                        );

        validarDatos(
                alerta.getTipoIncendio(),
                alerta.getNivel(),
                alerta.getDescripcion()
        );

        actual.setTipoIncendio(
                alerta.getTipoIncendio().trim()
        );

        actual.setNivel(
                normalizarNivel(alerta.getNivel())
        );

        actual.setDescripcion(
                alerta.getDescripcion().trim()
        );

        actual.setPuntoUbicacion(
                alerta.getPuntoUbicacion()
        );

        actual.setUsuario(
                alerta.getUsuario()
        );

        

        actual.setFechaActualizacion(
                new Timestamp(
                        System.currentTimeMillis()
                )
        );

        return alertaRepo.save(actual);
    }

    // =========================================================
    // GUARDAR DESDE DTO
    // =========================================================

    @Override
    @Transactional
    public Alerta guardarDesdeDTO(
            AlertaRequestDTO dto) {

        if (dto == null) {
            throw new RuntimeException(
                    "La información de la alerta es obligatoria"
            );
        }

        validarDatos(
                dto.getTipoIncendio(),
                dto.getNivel(),
                dto.getDescripcion()
        );

        validarCoordenadas(
                dto.getLatitud(),
                dto.getLongitud()
        );

        Alerta alerta = new Alerta();

        alerta.setTipoIncendio(
                dto.getTipoIncendio().trim()
        );

        alerta.setNivel(
                normalizarNivel(dto.getNivel())
        );

        alerta.setDescripcion(
                dto.getDescripcion().trim()
        );

        alerta.setEstado("ACTIVA");

        alerta.setPuntoUbicacion(
                construirPunto(
                        dto.getLatitud(),
                        dto.getLongitud()
                )
        );

        // -----------------------------------------------------
        // USUARIO
        // -----------------------------------------------------

        if (dto.getIdUsuario() != null) {

            Usuario usuario =
                    usuarioRepo.findById(
                            dto.getIdUsuario()
                    ).orElseThrow(() ->
                            new RuntimeException(
                                    "Usuario no encontrado"
                            )
                    );

            alerta.setUsuario(usuario);
        }

        // -----------------------------------------------------
        // COMUNIDAD
        // -----------------------------------------------------

        alerta.setComunidad(resolverComunidad(dto));

        // -----------------------------------------------------
        // FECHAS
        // -----------------------------------------------------

        Timestamp ahora =
                new Timestamp(
                        System.currentTimeMillis()
                );

        alerta.setFechaEmision(ahora);
        alerta.setFechaActualizacion(ahora);
        alerta.setFechaPublicacion(null);
        alerta.setFechaCierre(null);

        return alertaRepo.save(alerta);
    }

    // =========================================================
    // ACTUALIZAR DESDE DTO
    // =========================================================

    @Override
    @Transactional
    public Alerta actualizarDesdeDTO(
            Integer id,
            AlertaRequestDTO dto) {

        if (dto == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La información de la alerta es obligatoria");
        }

        // 2A: la alerta debe existir.
        Alerta alerta = buscarExistente(id);

        // Una alerta cerrada es histórica: ya no se modifica.
        if ("CERRADA".equalsIgnoreCase(alerta.getEstado())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Una alerta cerrada no se puede modificar");
        }

        // 6A: si los datos son inválidos se lanza 400 antes de tocar la entidad,
        // así la tabla alerta no se actualiza.
        validarDatos(
                dto.getTipoIncendio(),
                dto.getNivel(),
                dto.getDescripcion()
        );

        validarCoordenadas(
                dto.getLatitud(),
                dto.getLongitud()
        );

        alerta.setTipoIncendio(
                dto.getTipoIncendio().trim()
        );

        alerta.setNivel(
                normalizarNivel(dto.getNivel())
        );

        alerta.setDescripcion(
                dto.getDescripcion().trim()
        );

        alerta.setPuntoUbicacion(
                construirPunto(
                        dto.getLatitud(),
                        dto.getLongitud()
                )
        );

        // El usuario de la alerta es quien la emitió: modificarla no cambia
        // el autor. Solo se completa si el registro antiguo no lo tenía.
        if (alerta.getUsuario() == null && dto.getIdUsuario() != null) {
            usuarioRepo.findById(dto.getIdUsuario()).ifPresent(alerta::setUsuario);
        }

        alerta.setComunidad(resolverComunidad(dto));

        // Paso 7: fecha de la modificación.
        alerta.setFechaActualizacion(
                new Timestamp(
                        System.currentTimeMillis()
                )
        );

        return alertaRepo.save(alerta);
    }

    // =========================================================
    // CAMBIAR ESTADO
    // =========================================================

    @Override
    @Transactional
    public Alerta cambiarEstado(
            Integer id,
            String estado) {

        if (id == null) {
            throw new RuntimeException(
                    "El ID de la alerta es obligatorio"
            );
        }

        if (estado == null || estado.isBlank()) {
            throw new RuntimeException(
                    "El estado es obligatorio"
            );
        }

        Alerta alerta =
                alertaRepo.findById(id)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Alerta no encontrada"
                                )
                        );

        String nuevoEstado =
                estado.trim().toUpperCase();

        if (!nuevoEstado.equals("ACTIVA")
                && !nuevoEstado.equals("PUBLICADA")
                && !nuevoEstado.equals("CERRADA")) {

            throw new RuntimeException(
                    "Estado no válido. Estados permitidos: "
                            + "ACTIVA, PUBLICADA, CERRADA"
            );
        }

        Timestamp ahora =
                new Timestamp(
                        System.currentTimeMillis()
                );

        alerta.setEstado(nuevoEstado);
        alerta.setFechaActualizacion(ahora);

        if ("ACTIVA".equals(nuevoEstado)) {

            alerta.setFechaPublicacion(null);
            alerta.setFechaCierre(null);
        }

        if ("PUBLICADA".equals(nuevoEstado)) {

            if (alerta.getFechaPublicacion() == null) {
                alerta.setFechaPublicacion(ahora);
            }

            alerta.setFechaCierre(null);
        }

        if ("CERRADA".equals(nuevoEstado)) {

            if (alerta.getFechaCierre() == null) {
                alerta.setFechaCierre(ahora);
            }
        }

        return alertaRepo.save(alerta);
    }

    // =========================================================
    // PUBLICAR
    // =========================================================

    @Override
    @Transactional
    public Alerta publicar(Integer id) {

        Alerta alerta = obtenerPorId(id);

        if ("CERRADA".equalsIgnoreCase(
                alerta.getEstado())) {

            throw new RuntimeException(
                    "No se puede publicar una alerta cerrada"
            );
        }

        if ("PUBLICADA".equalsIgnoreCase(
                alerta.getEstado())) {

            throw new RuntimeException(
                    "La alerta ya se encuentra publicada"
            );
        }

        Timestamp ahora =
                Timestamp.from(Instant.now());

        alerta.setEstado("PUBLICADA");

        alerta.setFechaPublicacion(ahora);

        alerta.setFechaActualizacion(ahora);

        Alerta publicada =
                alertaRepo.save(alerta);

        notificacionService
                .notificarPublicacionAlerta(
                        publicada
                );

        return publicada;
    }

    // =========================================================
    // CERRAR
    // =========================================================

    @Override
    @Transactional
    public Alerta cerrar(Integer id) {

        if (id == null) {
            throw new RuntimeException(
                    "El ID de la alerta es obligatorio"
            );
        }

        Alerta alerta =
                alertaRepo.findById(id)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Alerta no encontrada"
                                )
                        );

        if ("CERRADA".equalsIgnoreCase(
                alerta.getEstado())) {

            throw new RuntimeException(
                    "La alerta ya se encuentra cerrada"
            );
        }

        Timestamp ahora =
                new Timestamp(
                        System.currentTimeMillis()
                );

        alerta.setEstado("CERRADA");
        alerta.setFechaCierre(ahora);
        alerta.setFechaActualizacion(ahora);

        return alertaRepo.save(alerta);
    }

    // =========================================================
    // BUSCAR POR NIVEL
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public List<Alerta> buscarPorSeveridad(
            String severidad) {

        if (severidad == null
                || severidad.isBlank()) {

            return alertaRepo.findAll();
        }

        return alertaRepo.findByNivelIgnoreCase(
                severidad.trim()
        );
    }

    // =========================================================
    // BUSCAR POR ESTADO
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public List<Alerta> buscarPorEstado(
            String estado) {

        if (estado == null
                || estado.isBlank()) {

            return alertaRepo.findAll();
        }

        return alertaRepo.findByEstadoIgnoreCase(
                estado.trim()
        );
    }

    // =========================================================
    // BUSCAR POR TEXTO
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public List<Alerta> buscarPorTexto(
            String texto) {

        if (texto == null
                || texto.isBlank()) {

            return alertaRepo.findAll();
        }

        return alertaRepo.buscarPorTexto(
                texto.trim()
        );
    }

    // =========================================================
    // COMUNIDAD DE LA ALERTA
    // La elegida en el formulario; si no se elige, la más cercana.
    // =========================================================

    private Comunidad resolverComunidad(AlertaRequestDTO dto) {
        if (dto.getIdComunidad() != null) {
            return comunidadRepository.findById(dto.getIdComunidad())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "La comunidad seleccionada no existe"));
        }
        return buscarComunidadMasCercana(dto.getLatitud(), dto.getLongitud());
    }

    // =========================================================
    // BUSCAR COMUNIDAD MÁS CERCANA
    // =========================================================

    private Comunidad buscarComunidadMasCercana(
            Double latitud,
            Double longitud) {

        List<Comunidad> comunidades =
                comunidadRepository
                        .buscarComunidadMasCercana(
                                latitud,
                                longitud
                        );

        if (comunidades == null
                || comunidades.isEmpty()) {

            return null;
        }

        return comunidades.get(0);
    }

    // =========================================================
    // CONSTRUIR POINT
    // =========================================================

    private Point construirPunto(
            Double latitud,
            Double longitud) {

        validarCoordenadas(
                latitud,
                longitud
        );

        Point punto =
                geometryFactory.createPoint(
                        new Coordinate(
                                longitud,
                                latitud
                        )
                );

        punto.setSRID(4326);

        return punto;
    }

    // =========================================================
    // VALIDAR COORDENADAS
    // =========================================================

    private void validarCoordenadas(
            Double latitud,
            Double longitud) {

        if (latitud == null
                || longitud == null) {

            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La ubicación de la alerta es obligatoria"
            );
        }

        if (latitud < -90
                || latitud > 90) {

            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La latitud no es válida"
            );
        }

        if (longitud < -180
                || longitud > 180) {

            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La longitud no es válida"
            );
        }
    }

    // =========================================================
    // VALIDAR DATOS
    // =========================================================

    private void validarDatos(
            String tipoIncendio,
            String nivel,
            String descripcion) {

        if (tipoIncendio == null
                || tipoIncendio.isBlank()) {

            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El tipo de incendio es obligatorio"
            );
        }

        if (nivel == null
                || nivel.isBlank()) {

            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El nivel de la alerta es obligatorio"
            );
        }

        if (descripcion == null
                || descripcion.isBlank()) {

            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La descripción de la alerta es obligatoria"
            );
        }

        // Límites de las columnas de la tabla alerta.
        if (tipoIncendio.trim().length() > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El tipo de incendio no puede superar 100 caracteres");
        }

        if (descripcion.trim().length() > 255) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La descripción no puede superar 255 caracteres");
        }
    }

    // =========================================================
    // NORMALIZAR NIVEL
    // =========================================================

    private String normalizarNivel(
            String nivel) {

        String nivelNormalizado =
                nivel.trim().toUpperCase();

        if (!nivelNormalizado.equals("BAJA")
                && !nivelNormalizado.equals("MEDIA")
                && !nivelNormalizado.equals("ALTA")) {

            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Nivel no válido. "
                            + "Niveles permitidos: "
                            + "BAJA, MEDIA, ALTA"
            );
        }

        return nivelNormalizado;
    }
}