package com.taller.proye01.servicioIMP;

import java.util.Collection;
import java.util.Objects;

import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.MultiPolygon;
import org.locationtech.jts.geom.Polygon;
import org.locationtech.jts.geom.PrecisionModel;

import com.taller.proye01.model.FocoCalor;

/**
 * Polígono del área afectada de un incendio a partir de sus focos de calor.
 *
 * Es el polígono envolvente (convex hull) de los focos, el mismo criterio con
 * el que el front-end calcula la superficie afectada (geometriaService.js). Con
 * 1 o 2 focos, o focos alineados, el envolvente sería un punto o una línea: se
 * usa entonces el área de detección del satélite alrededor de los focos.
 */
final class PoligonoIncendio {

	/**
	 * ~200 m en grados (la mitad del píxel VIIRS de 375 m), para que un foco
	 * aislado tenga un área visible.
	 */
	static final double RADIO_FOCO_GRADOS = 0.0018;

	private static final GeometryFactory FABRICA = new GeometryFactory(new PrecisionModel(), 4326);

	private PoligonoIncendio() {
	}

	/** Devuelve null si ningún foco tiene ubicación. */
	static MultiPolygon desdeFocos(Collection<FocoCalor> focos) {
		if (focos == null) return null;

		Coordinate[] puntos = focos.stream()
				.map(FocoCalor::getPunto)
				.filter(Objects::nonNull)
				.filter(p -> !p.isEmpty())
				.map(p -> new Coordinate(p.getX(), p.getY()))
				.distinct()
				.toArray(Coordinate[]::new);

		if (puntos.length == 0) return null;

		Geometry envolvente = FABRICA.createMultiPointFromCoords(puntos).convexHull();
		if (!(envolvente instanceof Polygon)) {
			envolvente = envolvente.buffer(RADIO_FOCO_GRADOS).convexHull();
		}

		MultiPolygon poligono = FABRICA.createMultiPolygon(new Polygon[] { (Polygon) envolvente });
		poligono.setSRID(4326);
		return poligono;
	}
}
