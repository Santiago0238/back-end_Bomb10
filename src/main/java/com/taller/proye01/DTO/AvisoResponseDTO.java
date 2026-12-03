package com.taller.proye01.DTO;

import java.sql.Timestamp;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AvisoResponseDTO {

    private Integer id;

    private String referenciaGeografica;

    private String descripcion;

    private String telefonoContacto;

    private Double latitud;

    private Double longitud;

    private String nivelConfianza;

    private String estado;

    private Timestamp fechaRegistro;

    // Alertas a las que respalda este aviso (tabla alerta_aviso).
    private java.util.List<Integer> idsAlertas;
}