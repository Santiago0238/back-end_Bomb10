package com.taller.proye01.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.taller.proye01.model.Alerta;

@Repository
public interface AlertaRepo extends JpaRepository<Alerta, Integer> {

	List<Alerta> findByEstadoIgnoreCase(String estado);

	List<Alerta> findByNivelIgnoreCase(String nivel);

	@Query("""
			    SELECT a
			    FROM Alerta a
			    WHERE LOWER(a.descripcion)
			        LIKE LOWER(CONCAT('%', :texto, '%'))
			    OR LOWER(a.tipoIncendio)
			        LIKE LOWER(CONCAT('%', :texto, '%'))
			    ORDER BY a.fechaEmision DESC
			""")
	List<Alerta> buscarPorTexto(@Param("texto") String texto);

	@Query("""
			    SELECT a
			    FROM Alerta a
			    WHERE LOWER(a.estado) = 'cerrada'
			    ORDER BY a.fechaCierre DESC
			""")
	List<Alerta> listarHistorial();

	@Query("""
			    SELECT a
			    FROM Alerta a
			    WHERE LOWER(a.estado) = 'activa'
			    ORDER BY a.fechaEmision DESC
			""")
	List<Alerta> listarActivas();

	// Al eliminar una comunidad, sus alertas quedan sin comunidad (no se borran).
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("UPDATE Alerta a SET a.comunidad = NULL WHERE a.comunidad.id = :idComunidad")
	int quitarComunidad(@Param("idComunidad") Integer idComunidad);

	// Alertas antiguas sin comunidad: se asigna la más cercana a su ubicación.
	// Transacción propia: si falla no afecta al arranque (ver CompletarComunidadAlertas).
	@Transactional
	@Modifying
	@Query(value = """
			UPDATE alerta a
			SET id_comunidad = (
			    SELECT c.id FROM comunidad c
			    WHERE c.ubicacion IS NOT NULL
			    ORDER BY ST_DistanceSphere(c.ubicacion, a.punto_ubicacion)
			    LIMIT 1)
			WHERE a.id_comunidad IS NULL AND a.punto_ubicacion IS NOT NULL
			""", nativeQuery = true)
	int asignarComunidadMasCercana();
}