package com.taller.proye01.servicioIMP;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.taller.proye01.model.Modulo;
import com.taller.proye01.model.Rol;
import com.taller.proye01.model.RolModulo;
import com.taller.proye01.model.RolModuloPK;
import com.taller.proye01.repository.ModuloRepo;
import com.taller.proye01.repository.RolModuloRepo;
import com.taller.proye01.repository.RolRepo;
import com.taller.proye01.repository.UsuarioRepo;
import com.taller.proye01.servicio.RolService;

@Service
public class RolServiceImpl implements RolService {

    private final RolRepo rolRepository;
    private final UsuarioRepo usuarioRepo;
    private final ModuloRepo moduloRepo;
    private final RolModuloRepo rolModuloRepo;

    public RolServiceImpl(
            RolRepo rolRepository,
            UsuarioRepo usuarioRepo,
            ModuloRepo moduloRepo,
            RolModuloRepo rolModuloRepo) {

        this.rolRepository = rolRepository;
        this.usuarioRepo = usuarioRepo;
        this.moduloRepo = moduloRepo;
        this.rolModuloRepo = rolModuloRepo;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Rol> listar() {
        return rolRepository.listarConModulos();
    }

    @Override
    @Transactional(readOnly = true)
    public Rol buscarPorId(Integer id) {
        return buscarRol(id);
    }

    @Override
    @Transactional
    public Rol guardar(Rol rol) {
        if (rol == null) {
            throw error(
                HttpStatus.BAD_REQUEST,
                "Los datos del rol son obligatorios"
            );
        }

        String nombre = normalizarNombre(rol.getNombre());
        validarNombreDisponible(nombre, null);

        Set<Integer> ids = new LinkedHashSet<>();

        if (rol.getRolModulos() != null) {
            for (RolModulo relacion : rol.getRolModulos()) {
                if (relacion == null || relacion.getModulo() == null) {
                    throw error(
                        HttpStatus.BAD_REQUEST,
                        "Cada asociación debe incluir un módulo"
                    );
                }

                ids.add(convertirIdModulo(relacion.getModulo().getId()));
            }
        }

        List<Modulo> modulos = buscarModulos(ids);

        Rol nuevo = new Rol();
        nuevo.setNombre(nombre);

        // Primero se genera el id del rol.
        Rol guardado = rolRepository.saveAndFlush(nuevo);

        reemplazarModulos(guardado, modulos);

        return guardado;
    }

    @Override
    @Transactional
    public Rol actualizar(Integer id, Rol rol) {
        if (rol == null) {
            throw error(
                HttpStatus.BAD_REQUEST,
                "Los datos del rol son obligatorios"
            );
        }

        Rol existente = buscarRol(id);
        String nombre = normalizarNombre(rol.getNombre());

        validarNombreDisponible(nombre, id);

        existente.setNombre(nombre);

        // Esta variante actualiza el nombre y conserva los módulos.
        return rolRepository.saveAndFlush(existente);
    }

    @Override
    @Transactional
    public void eliminar(Integer id) {
        Rol existente = buscarRol(id);

        Long cantidadUsuarios = usuarioRepo.contarPorRol(id);

        if (cantidadUsuarios != null && cantidadUsuarios > 0) {
            throw error(
                HttpStatus.CONFLICT,
                "No se puede eliminar el rol porque tiene usuarios asignados"
            );
        }

        // Elimina primero las asociaciones de la tabla intermedia.
        reemplazarModulos(existente, List.of());

        rolRepository.delete(existente);
        rolRepository.flush();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Map<String, Object>> listarConModulos() {
        return rolRepository.listarConModulos()
                .stream()
                .map(this::convertirARespuesta)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> obtenerPorId(Integer id) {
        return convertirARespuesta(buscarRol(id));
    }

    @Override
    @Transactional
    public Map<String, Object> registrar(Map<String, Object> payload) {
        validarPayload(payload);

        String nombre = normalizarNombre(payload.get("nombre"));
        validarNombreDisponible(nombre, null);

        List<Modulo> modulos = payload.containsKey("modulosIds")
                ? resolverModulos(payload.get("modulosIds"))
                : List.of();

        Rol nuevo = new Rol();
        nuevo.setNombre(nombre);

        Rol guardado = rolRepository.saveAndFlush(nuevo);

        reemplazarModulos(guardado, modulos);

        Map<String, Object> respuesta = convertirARespuesta(guardado);
        respuesta.put("mensaje", "Rol registrado correctamente");

        return respuesta;
    }

    @Override
    @Transactional
    public Map<String, Object> actualizar(
            Integer id,
            Map<String, Object> payload) {

        validarPayload(payload);

        Rol existente = buscarRol(id);

        String nombre = normalizarNombre(payload.get("nombre"));
        validarNombreDisponible(nombre, id);

        existente.setNombre(nombre);

        // Omitir modulosIds conserva las asociaciones.
        // Enviar [] elimina todas las asociaciones.
        if (payload.containsKey("modulosIds")) {
            List<Modulo> modulos = resolverModulos(
                payload.get("modulosIds")
            );

            reemplazarModulos(existente, modulos);
        }

        rolRepository.saveAndFlush(existente);

        Map<String, Object> respuesta = convertirARespuesta(existente);
        respuesta.put("mensaje", "Rol actualizado correctamente");

        return respuesta;
    }

    @Override
    @Transactional
    public Map<String, Object> asignarModulos(
            Integer id,
            Map<String, Object> payload) {

        validarPayload(payload);

        if (!payload.containsKey("modulosIds")) {
            throw error(
                HttpStatus.BAD_REQUEST,
                "Debe enviar el campo modulosIds"
            );
        }

        Rol existente = buscarRol(id);

        List<Modulo> modulos = resolverModulos(
            payload.get("modulosIds")
        );

        reemplazarModulos(existente, modulos);

        Map<String, Object> respuesta = convertirARespuesta(existente);

        respuesta.put(
            "mensaje",
            "Módulos del rol actualizados correctamente"
        );

        return respuesta;
    }

    private Rol buscarRol(Integer id) {
        if (id == null || id <= 0) {
            throw error(
                HttpStatus.BAD_REQUEST,
                "El id del rol debe ser un entero positivo"
            );
        }

        return rolRepository.obtenerConModulos(id)
                .orElseThrow(() -> error(
                    HttpStatus.NOT_FOUND,
                    "Rol no encontrado"
                ));
    }

    private void validarPayload(Map<String, Object> payload) {
        if (payload == null) {
            throw error(
                HttpStatus.BAD_REQUEST,
                "El cuerpo de la solicitud es obligatorio"
            );
        }
    }

    private String normalizarNombre(Object valor) {
        if (!(valor instanceof String texto)) {
            throw error(
                HttpStatus.BAD_REQUEST,
                "El nombre del rol es obligatorio y debe ser texto"
            );
        }

        String nombre = texto.trim().toUpperCase(Locale.ROOT);

        if (nombre.isEmpty() || nombre.length() > 50) {
            throw error(
                HttpStatus.BAD_REQUEST,
                "El nombre del rol debe tener entre 1 y 50 caracteres"
            );
        }

        return nombre;
    }

    private void validarNombreDisponible(String nombre, Integer id) {
        boolean duplicado = id == null
                ? rolRepository.existsByNombreIgnoreCase(nombre)
                : rolRepository.existsByNombreIgnoreCaseAndIdNot(
                    nombre,
                    id
                );

        if (duplicado) {
            throw error(
                HttpStatus.CONFLICT,
                "Ya existe un rol con ese nombre"
            );
        }
    }

    private List<Modulo> resolverModulos(Object valor) {
        if (!(valor instanceof List<?> lista)) {
            throw error(
                HttpStatus.BAD_REQUEST,
                "modulosIds debe ser una lista de identificadores"
            );
        }

        Set<Integer> ids = new LinkedHashSet<>();

        for (Object elemento : lista) {
            ids.add(convertirIdModulo(elemento));
        }

        return buscarModulos(ids);
    }

    private List<Modulo> buscarModulos(Set<Integer> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }

        List<Modulo> encontrados = moduloRepo.findAllById(ids);

        Map<Integer, Modulo> porId = new LinkedHashMap<>();

        for (Modulo modulo : encontrados) {
            porId.put(modulo.getId(), modulo);
        }

        List<Modulo> resultado = new ArrayList<>();

        for (Integer id : ids) {
            Modulo modulo = porId.get(id);

            if (modulo == null) {
                throw error(
                    HttpStatus.BAD_REQUEST,
                    "No existe el módulo con id " + id
                );
            }

            resultado.add(modulo);
        }

        return resultado;
    }

    private Integer convertirIdModulo(Object valor) {
        if (!(valor instanceof Number) && !(valor instanceof String)) {
            throw error(
                HttpStatus.BAD_REQUEST,
                "Cada id de módulo debe ser un entero positivo"
            );
        }

        try {
            int id = new BigDecimal(
                valor.toString().trim()
            ).intValueExact();

            if (id <= 0) {
                throw new NumberFormatException();
            }

            return id;
        } catch (NumberFormatException | ArithmeticException ex) {
            throw error(
                HttpStatus.BAD_REQUEST,
                "Cada id de módulo debe ser un entero positivo"
            );
        }
    }

    private void reemplazarModulos(Rol rol, List<Modulo> modulos) {
        Set<Integer> idsSeleccionados = new LinkedHashSet<>();

        for (Modulo modulo : modulos) {
            idsSeleccionados.add(modulo.getId());
        }

        if (rol.getRolModulos() == null) {
            rol.setRolModulos(new LinkedHashSet<>());
        }

        // Copia para poder modificar la colección original.
        List<RolModulo> actuales = new ArrayList<>(
            rol.getRolModulos()
        );

        Set<Integer> idsConservados = new LinkedHashSet<>();

        for (RolModulo relacion : actuales) {
            Integer idModulo = relacion.getModulo().getId();

            if (idsSeleccionados.contains(idModulo)) {
                idsConservados.add(idModulo);
            } else {
                rol.getRolModulos().remove(relacion);
                rolModuloRepo.delete(relacion);
            }
        }

        // Inserta únicamente las asociaciones que todavía no existen.
        for (Modulo modulo : modulos) {
            if (idsConservados.contains(modulo.getId())) {
                continue;
            }

            RolModulo relacion = new RolModulo();

            relacion.setId(
                new RolModuloPK(rol.getId(), modulo.getId())
            );

            relacion.setRol(rol);
            relacion.setModulo(modulo);

            RolModulo guardada = rolModuloRepo.save(relacion);

            rol.getRolModulos().add(guardada);
        }

        rolModuloRepo.flush();
    }

    private Map<String, Object> convertirARespuesta(Rol rol) {
        Map<String, Object> respuesta = new LinkedHashMap<>();

        respuesta.put("id", rol.getId());
        respuesta.put("nombre", rol.getNombre());

        List<Modulo> modulos = rol.getRolModulos()
                .stream()
                .map(RolModulo::getModulo)
                .sorted((a, b) -> a.getId().compareTo(b.getId()))
                .toList();

        respuesta.put(
            "modulosIds",
            modulos.stream()
                .map(Modulo::getId)
                .toList()
        );

        respuesta.put(
            "modulos",
            modulos.stream()
                .map(this::convertirModuloARespuesta)
                .toList()
        );

        respuesta.put(
            "codigosModulos",
            modulos.stream()
                .map(Modulo::getCodigo)
                .toList()
        );

        return respuesta;
    }

    private Map<String, Object> convertirModuloARespuesta(Modulo modulo) {
        Map<String, Object> respuesta = new LinkedHashMap<>();

        respuesta.put("id", modulo.getId());
        respuesta.put("codigo", modulo.getCodigo());
        respuesta.put("nombre", modulo.getNombre());

        return respuesta;
    }

    private ResponseStatusException error(
            HttpStatus estado,
            String mensaje) {

        return new ResponseStatusException(estado, mensaje);
    }
}