package org.opendata.madrid.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.opendata.madrid.domain.Measure;
import org.opendata.madrid.enums.Magnitude;
import org.opendata.madrid.enums.MeasureStatus;

class MadridAirQualityDataServiceOfflineTest {

	private static final String RESOURCES = "./src/test/resources/";

	private MadridAirQualityDataService service;

	@BeforeEach
	void setUp() {
		service = new MadridAirQualityDataService();
	}

	private List<Measure> readCsv(String file) throws Exception {
		try (InputStream is = new FileInputStream(RESOURCES + file)) {
			return service.readCsv(is, StandardCharsets.UTF_8, ';', true, (String[] line) -> service.toMeasures(line));
		}
	}

	private List<Measure> readXml(String file) throws Exception {
		try (InputStream is = new FileInputStream(RESOURCES + file)) {
			return service.toMeasures(service.readXmlRecords(is));
		}
	}

	@Test
	void testRealTimeCsv() throws Exception {
		List<Measure> measures = readCsv("realtime-air.csv");
		assertNotNull(measures);
		assertEquals(5 * 24, measures.size());
		// BOM ignorado: la primera fila se lee bien
		assertEquals("11", measures.get(0).getStation().getCode());
		assertEquals(Magnitude.getByCode(12), measures.get(0).getMagnitude());
		assertEquals(6.0, measures.get(0).getValue());
		assertEquals(MeasureStatus.V, measures.get(0).getStatus());
		// Hora 10 con código N
		assertEquals(MeasureStatus.N, measures.get(9).getStatus());
		// Decimales con punto (fila 2, magnitud 20)
		assertEquals(0.3, measures.get(24).getValue());
		assertEquals(0.2, measures.get(48).getValue());
	}

	@Test
	void testAccumulatedCsv() throws Exception {
		List<Measure> measures = readCsv("accumulated-air.csv");
		assertNotNull(measures);
		assertEquals(5 * 24, measures.size());
		assertEquals(16.0, measures.get(0).getValue());
		assertEquals(MeasureStatus.V, measures.get(0).getStatus());
		// Quinta fila, hora 11: código N
		assertEquals(MeasureStatus.N, measures.get(4 * 24 + 10).getStatus());
	}

	@Test
	void testRealTimeXml() throws Exception {
		List<Measure> measures = readXml("realtime-air.xml");
		assertNotNull(measures);
		assertFalse(measures.isEmpty());
		assertEquals(4 * 24, measures.size());
		assertEquals(6.0, measures.get(0).getValue());
		assertEquals(MeasureStatus.V, measures.get(0).getStatus());
		assertEquals(MeasureStatus.N, measures.get(9).getStatus());
		assertEquals(0.3, measures.get(24).getValue());
	}

	@Test
	void testAccumulatedXml() throws Exception {
		List<Measure> measures = readXml("accumulated-air.xml");
		assertNotNull(measures);
		assertEquals(5 * 24, measures.size());
		assertEquals(16.0, measures.get(0).getValue());
		assertEquals(MeasureStatus.N, measures.get(4 * 24 + 10).getStatus());
	}

	@Test
	void testXmlAndCsvAreEquivalent() throws Exception {
		List<Measure> csv = readCsv("realtime-air.csv");
		List<Measure> xml = readXml("realtime-air.xml");
		for (int i = 0; i < xml.size(); i++) {
			assertEquals(csv.get(i), xml.get(i));
		}
	}

	@Test
	void testLegacyXml() throws Exception {
		List<Measure> measures = readXml("horario.xml");
		assertNotNull(measures);
		assertEquals(3168, measures.size());
		assertEquals(1.0, measures.get(0).getValue());
		assertEquals(MeasureStatus.V, measures.get(0).getStatus());
		assertEquals(MeasureStatus.N, measures.get(measures.size() - 1).getStatus());
	}
}
