package com.taller.proye01.servicioIMP;

import java.util.ArrayList;
import java.util.List;

import org.locationtech.jts.geom.Point;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.taller.proye01.DTO.ComunidadInformeDTO;
import com.taller.proye01.DTO.InformeAlertaDTO;
import com.taller.proye01.DTO.ZonaRiesgoInformeDTO;
import com.taller.proye01.model.Alerta;
import com.taller.proye01.model.Comunidad;
import com.taller.proye01.model.ZonaRiesgo;
import com.taller.proye01.repository.AlertaRepo;
import com.taller.proye01.repository.comunidadRepo;
import com.taller.proye01.repository.ZonaDeRiesgoRepo;
import com.taller.proye01.servicio.InformeAlertaService;

@Service
public class InformeAlertaServiceIMP implements InformeAlertaService {

    private final AlertaRepo alertaRepo;
    private final comunidadRepo comunidadRepo;
    private final ZonaDeRiesgoRepo zonaRiesgoRepo;

    public InformeAlertaServiceIMP(
            AlertaRepo alertaRepo,
            comunidadRepo comunidadRepo,
            ZonaDeRiesgoRepo zonaRiesgoRepo) {

        this.alertaRepo = alertaRepo;
        this.comunidadRepo = comunidadRepo;
        this.zonaRiesgoRepo = zonaRiesgoRepo;
    }

    @Override
    @Transactional(readOnly = true)
    public InformeAlertaDTO generarInforme(Integer idAlerta) {

        if (idAlerta == null) {
            throw new RuntimeException(
                    "El ID de la alerta es obligatorio");
        }

        Alerta alerta = alertaRepo.findById(idAlerta)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Alerta no encontrada"));

        Point punto = alerta.getPuntoUbicacion();

        if (punto == null) {
            throw new RuntimeException(
                    "La alerta no tiene ubicación registrada");
        }

        Double longitud = punto.getX();
        Double latitud = punto.getY();

        // =====================================================
        // COMUNIDAD MÁS CERCANA
        // =====================================================

        

        

        ComunidadInformeDTO comunidadDTO = null;

        Comunidad comunidad = alerta.getComunidad();
        if (comunidad != null) {
            comunidadDTO = new ComunidadInformeDTO(
                    comunidad.getId(),
                    comunidad.getNombre(),
                    comunidadRepo.calcularDistancia(comunidad.getId(), latitud, longitud));
        }

       

        List<ZonaRiesgo> zonas =
                zonaRiesgoRepo.buscarZonasCercanas(
                        latitud,
                        longitud,
                        5000.0);

        List<ZonaRiesgoInformeDTO> zonasDTO =
                new ArrayList<>();

        for (ZonaRiesgo zona : zonas) {

            Double distancia =
                    zonaRiesgoRepo.calcularDistanciaZona(
                            zona.getId(),
                            latitud,
                            longitud);

            ZonaRiesgoInformeDTO dto =
                    new ZonaRiesgoInformeDTO(
                            zona.getId(),
                            zona.getNombre(),
                            zona.getNivelRiesgo(),
                            distancia);

            zonasDTO.add(dto);
        }

        // =====================================================
        // IMAGEN SATELITAL
        // =====================================================

        String imagenSatelital =
                generarReferenciaSatelital(
                        latitud,
                        longitud);

        // =====================================================
        // ARMAR INFORME
        // =====================================================

        InformeAlertaDTO informe =
                new InformeAlertaDTO();

        informe.setIdAlerta(
                alerta.getId());

        informe.setTipoIncendio(
                alerta.getTipoIncendio());

        informe.setNivel(
                alerta.getNivel());

        informe.setEstado(
                alerta.getEstado());

        informe.setDescripcion(
                alerta.getDescripcion());

        informe.setFechaEmision(
                alerta.getFechaEmision());

        informe.setLatitud(
                latitud);

        informe.setLongitud(
                longitud);

        informe.setComunidad(
                comunidadDTO);

        informe.setImagenSatelital(
                imagenSatelital);

        informe.setZonasRiesgoCercanas(
                zonasDTO);

        return informe;
    }

    // =========================================================
    // REFERENCIA PARA IMAGEN SATELITAL
    // =========================================================

    private String generarReferenciaSatelital(
            Double latitud,
            Double longitud) {

        return "/api/satelite?lat="
                + latitud
                + "&lon="
                + longitud;
    }
}