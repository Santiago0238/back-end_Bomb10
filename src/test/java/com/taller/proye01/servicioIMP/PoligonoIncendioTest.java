package com.taller.proye01.servicioIMP;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.MultiPolygon;
import org.locationtech.jts.geom.PrecisionModel;

import com.taller.proye01.model.FocoCalor;

class PoligonoIncendioTest {

	private static final GeometryFactory FABRICA = new GeometryFactory(new PrecisionModel(), 4326);

	private static FocoCalor foco(double lon, double lat) {
		FocoCalor foco = new FocoCalor();
		foco.setPunto(FABRICA.createPoint(new Coordinate(lon, lat)));
		return foco;
	}

	@Test
	void tresFocosDanElPoligonoEnvolvente() {
		MultiPolygon poligono = PoligonoIncendio.desdeFocos(List.of(
				foco(-64.80, -21.56), foco(-64.78, -21.56), foco(-64.79, -21.54), foco(-64.79, -21.555)));

		assertEquals(4326, poligono.getSRID());
		// El foco interior no agrega vértices: triángulo cerrado = 4 coordenadas.
		assertEquals(4, poligono.getNumPoints());
		assertEquals(0.0002, poligono.getArea(), 1e-9);
	}

	@Test
	void unFocoOFocosAlineadosDanUnAreaQueLosContiene() {
		MultiPolygon uno = PoligonoIncendio.desdeFocos(List.of(foco(-64.80, -21.56)));
		assertTrue(uno.getArea() > 0);
		assertTrue(uno.contains(FABRICA.createPoint(new Coordinate(-64.80, -21.56))));

		MultiPolygon linea = PoligonoIncendio.desdeFocos(List.of(foco(-64.80, -21.56), foco(-64.79, -21.56)));
		assertTrue(linea.getArea() > 0);
		assertTrue(linea.contains(FABRICA.createPoint(new Coordinate(-64.795, -21.56))));
	}

	@Test
	void sinUbicacionNoHayPoligono() {
		assertNull(PoligonoIncendio.desdeFocos(List.of(new FocoCalor())));
		assertNull(PoligonoIncendio.desdeFocos(List.of()));
	}
}
