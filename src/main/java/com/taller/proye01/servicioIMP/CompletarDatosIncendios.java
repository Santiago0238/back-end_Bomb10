package com.taller.proye01.servicioIMP;

import java.sql.Timestamp;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.taller.proye01.model.FocoCalor;
import com.taller.proye01.model.Incendio;
import com.taller.proye01.repository.FocoCalorRepo;
import com.taller.proye01.repository.IncendioRepo;

/**
 * Al arrancar, completa los incendios registrados antes de que se guardaran la
 * fecha de registro y el polígono:
 * - fecha_registro NULL  -> fecha de inicio del incendio (o la fecha actual).
 * - poligono NULL        -> envolvente de sus focos asociados (si tiene focos).
 * Solo toca lo que falta, así que volver a ejecutarse no cambia nada.
 */
@Component
public class CompletarDatosIncendios implements ApplicationRunner {

	private static final Logger LOG = LoggerFactory.getLogger(CompletarDatosIncendios.class);

	private final IncendioRepo incendioRepository;
	private final FocoCalorRepo focoCalorRepository;

	public CompletarDatosIncendios(IncendioRepo incendioRepository, FocoCalorRepo focoCalorRepository) {
		this.incendioRepository = incendioRepository;
		this.focoCalorRepository = focoCalorRepository;
	}

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		int fechas = 0;
		int poligonos = 0;

		for (Incendio incendio : incendioRepository.findAll()) {
			boolean cambio = false;

			if (incendio.getFechaRegistro() == null) {
				Timestamp fecha = incendio.getFechaInicio() != null
						? incendio.getFechaInicio()
						: new Timestamp(System.currentTimeMillis());
				// La columna no es actualizable desde JPA: se usa una consulta directa.
				incendioRepository.asignarFechaRegistro(incendio.getId(), fecha);
				fechas++;
			}

			if (incendio.getPoligono() == null) {
				List<FocoCalor> focos = focoCalorRepository.listarPorIncendio(incendio.getId());
				if (!focos.isEmpty()) {
					incendio.setPoligono(PoligonoIncendio.desdeFocos(focos));
					cambio = true;
					poligonos++;
				}
			}

			if (cambio) incendioRepository.save(incendio);
		}

		if (fechas > 0 || poligonos > 0) {
			LOG.info("Incendios completados: {} con fecha de registro, {} con polígono", fechas, poligonos);
		}
	}
}
