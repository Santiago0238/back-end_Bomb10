package com.taller.proye01.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.taller.proye01.model.AlertaAviso;
import com.taller.proye01.model.AlertaAvisoPK;

/** Relación alerta_aviso: avisos ciudadanos que respaldan una alerta oficial. */
@Repository
public interface AlertaAvisoRepo extends JpaRepository<AlertaAviso, AlertaAvisoPK> {

	@Query("""
			SELECT aa FROM AlertaAviso aa
			JOIN FETCH aa.aviso
			WHERE aa.id.idAlerta = :idAlerta
			ORDER BY aa.fechaAsociacion DESC
			""")
	List<AlertaAviso> listarPorAlerta(@Param("idAlerta") Integer idAlerta);

	@Query("SELECT aa.id.idAlerta FROM AlertaAviso aa WHERE aa.id.idAviso = :idAviso ORDER BY aa.id.idAlerta")
	List<Integer> idsAlertasDeAviso(@Param("idAviso") Integer idAviso);

	// flush/clear: las relaciones ya cargadas en memoria no deben quedar
	// "vivas" apuntando a la alerta o al aviso que se elimina a continuación.
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("DELETE FROM AlertaAviso aa WHERE aa.id.idAlerta = :idAlerta")
	int eliminarPorAlerta(@Param("idAlerta") Integer idAlerta);

	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("DELETE FROM AlertaAviso aa WHERE aa.id.idAviso = :idAviso")
	int eliminarPorAviso(@Param("idAviso") Integer idAviso);
}
