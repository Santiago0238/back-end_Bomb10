package com.taller.proye01.model;

import java.sql.Timestamp;
import java.util.List;

import org.locationtech.jts.geom.Point;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "alerta")
public class Alerta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_usuario")
    @JsonIgnoreProperties({
        "hibernateLazyInitializer",
        "handler",
        "contra"
    })
    private Usuario usuario;

 
    // Comunidad afectada: la elegida en el formulario o, si no se elige,
    // la más cercana a la ubicación de la alerta.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_comunidad")
    @JsonIgnoreProperties({
        "hibernateLazyInitializer",
        "handler",
        "ubicacion",
        "zonaRiesgo"
    })
    private Comunidad comunidad;

    @Column(name = "tipo_incendio", length = 100)
    private String tipoIncendio;

      
    @Column(name = "nivel", length = 20)
    private String nivel;

    @Column(name = "estado", length = 20)
    private String estado;

    @Column(name = "descripcion", length = 255)
    private String descripcion;

    @Column(name = "fecha_emision")
    private Timestamp fechaEmision;

    @Column(name = "fecha_actualizacion")
    private Timestamp fechaActualizacion;

    @Column(name = "fecha_publicacion")
    private Timestamp fechaPublicacion;

    @Column(name = "fecha_cierre")
    private Timestamp fechaCierre;

    @Column(
        name = "punto_ubicacion",
        columnDefinition = "geometry(Point,4326)"
    )
    @JsonIgnoreProperties({
        "envelope",
        "boundary",
        "boundaryDimension",
        "envelopeInternal",
        "factory",
        "precisionModel"
    })
    private Point puntoUbicacion;
    
    @OneToMany(mappedBy = "alerta", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Notificacion> notificaciones;
}