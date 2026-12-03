package com.taller.proye01.servicioIMP;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import com.taller.proye01.repository.AlertaRepo;

/**
 * Al arrancar, asigna la comunidad más cercana a las alertas registradas antes
 * de que existiera la columna alerta.id_comunidad. Solo toca las que no tienen
 * comunidad, así que volver a ejecutarse no cambia nada.
 */
@Component
public class CompletarComunidadAlertas implements ApplicationRunner {

	private static final Logger LOG = LoggerFactory.getLogger(CompletarComunidadAlertas.class);

	private final AlertaRepo alertaRepo;

	public CompletarComunidadAlertas(AlertaRepo alertaRepo) {
		this.alertaRepo = alertaRepo;
	}

	@Override
	public void run(ApplicationArguments args) {
		try {
			int completadas = alertaRepo.asignarComunidadMasCercana();
			if (completadas > 0) {
				LOG.info("Alertas completadas con su comunidad más cercana: {}", completadas);
			}
		} catch (RuntimeException e) {
			LOG.warn("No se pudo completar la comunidad de las alertas: {}", e.getMessage());
		}
	}
}
