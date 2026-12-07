package org.opendata.madrid.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.opendata.madrid.domain.Episode;

class MadridAirQualityEpisodeServiceTest {

	private MadridAirQualityEpisodeService service;

	@BeforeEach
	void init() {
		this.service = new MadridAirQualityEpisodeService();
	}

	private List<Episode> readNo2() throws IOException {
		try (InputStream in = getClass().getResourceAsStream("/episodes-no2.csv")) {
			assertNotNull(in);
			return service.readCsv(in, StandardCharsets.ISO_8859_1, ';', true, service::toNo2Episodes);
		}
	}

	private List<Episode> readOzone() throws IOException {
		try (InputStream in = getClass().getResourceAsStream("/episodes-ozone.csv")) {
			assertNotNull(in);
			return service.readCsv(in, StandardCharsets.ISO_8859_1, ';', true, service::toOzoneEpisodes);
		}
	}

	@Test
	void testNo2Episodes() throws IOException {
		List<Episode> results = readNo2();
		assertNotNull(results);
		assertEquals(5, results.size());

		Episode first = results.get(0);
		assertEquals(Integer.valueOf(1), first.getEpisode());
		assertEquals(11, first.getStart().getDayOfMonth());
		assertEquals(6, first.getStart().getHour());
		assertEquals(12, first.getEnd().getDayOfMonth());
		assertEquals(59, first.getEnd().getMinute());
		assertEquals("1", first.getScenario());
		assertEquals("INFORMATIVAS Y RECOMENDACIÓN", first.getMeasure());
		assertEquals("TODA LA CIUDAD", first.getGeographicScope());
		assertEquals("", first.getProtocol());
		assertFalse(first.isCategoryA());
		assertFalse(first.isCategoryB());
		assertFalse(first.isCategoryC());
		assertFalse(first.isCategoryEco());
		assertFalse(first.isCategoryZero());

		assertEquals("PROMOCIÓN TRANSPORTE PÚBLICO", results.get(1).getMeasure());

		Episode third = results.get(2);
		assertEquals("REDUCCIÓN VELOCIDAD A 70 KM/H", third.getMeasure());
		assertEquals("M30 Y ACCESOS", third.getGeographicScope());
		assertTrue(third.isCategoryA());
		assertTrue(third.isCategoryB());
		assertTrue(third.isCategoryC());
		assertTrue(third.isCategoryEco());
		assertTrue(third.isCategoryZero());

		assertEquals("2", results.get(3).getScenario());
	}

	@Test
	void testOzoneEpisodes() throws IOException {
		List<Episode> results = readOzone();
		assertNotNull(results);
		assertEquals(4, results.size());

		Episode first = results.get(0);
		assertEquals(Integer.valueOf(1), first.getEpisode());
		assertEquals(18, first.getStart().getHour());
		assertEquals(20, first.getEnd().getHour());
		assertEquals("OZONO", first.getProtocol());
		assertEquals("INFORMACIÓN A LA POBLACIÓN", first.getScenario());
		assertEquals("COMUNICACIÓN A PERSONAS, DEPARTAMENTOS Y ORGANISMOS", first.getMeasure());
		assertEquals("", first.getGeographicScope());

		assertEquals("RECOMENDACIONES SECTORES VULNERABLES (PÁGINA WEB, PANELES, SMS, APP \"AIRE DE MADRID\")",
				results.get(1).getMeasure());
		assertEquals(Integer.valueOf(2), results.get(2).getEpisode());
		assertEquals(7, results.get(3).getStart().getDayOfMonth());
	}

	@Test
	void testOzoneWithoutProtocolAndInvalidLines() {
		String[] sevenFields = { "03/07/2013", "18:00", "03/07/2013", "20:00", "1", "ESCENARIO", "MEDIDA" };
		List<Episode> results = service.toOzoneEpisodes(sevenFields);
		assertEquals(1, results.size());
		assertEquals("", results.get(0).getProtocol());
		assertEquals("ESCENARIO", results.get(0).getScenario());
		assertEquals("MEDIDA", results.get(0).getMeasure());

		assertEquals(0, service.toOzoneEpisodes(new String[] { "a", "b" }).size());
		assertEquals(0, service.toNo2Episodes(new String[] { "x", "", "", "" }).size());
		assertEquals(0, service.toNo2Episodes(new String[] { "" }).size());
	}
}
