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

class MadridWeatherDataServiceOfflineTest {

	private static final String RESOURCES = "./src/test/resources/";

	private MadridWeatherDataService service;

	@BeforeEach
	void setUp() {
		service = new MadridWeatherDataService();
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
		List<Measure> measures = readCsv("realtime-weather.csv");
		assertNotNull(measures);
		assertFalse(measures.isEmpty());
		assertEquals(5 * 24, measures.size());
		assertEquals("102", measures.get(0).getStation().getCode());
		assertEquals(Magnitude.getByCode(81), measures.get(0).getMagnitude());
		// Decimales con punto
		assertEquals(2.6, measures.get(0).getValue());
		assertEquals(2.4, measures.get(1).getValue());
		assertEquals(MeasureStatus.V, measures.get(0).getStatus());
		// Hora 10 con código N
		assertEquals(MeasureStatus.N, measures.get(9).getStatus());
		// Valor entero de la segunda fila (magnitud 82)
		assertEquals(65.0, measures.get(24).getValue());
	}

	@Test
	void testRealTimeXml() throws Exception {
		List<Measure> measures = readXml("realtime-weather.xml");
		assertNotNull(measures);
		assertEquals(4 * 24, measures.size());
		assertEquals(2.6, measures.get(0).getValue());
		assertEquals(MeasureStatus.V, measures.get(0).getStatus());
		assertEquals(MeasureStatus.N, measures.get(9).getStatus());
		assertEquals(4.3, measures.get(48).getValue());
	}

	@Test
	void testXmlAndCsvAreEquivalent() throws Exception {
		List<Measure> csv = readCsv("realtime-weather.csv");
		List<Measure> xml = readXml("realtime-weather.xml");
		for (int i = 0; i < xml.size(); i++) {
			assertEquals(csv.get(i), xml.get(i));
		}
	}

	@Test
	void testLegacyXml() throws Exception {
		List<Measure> measures = readXml("horario.xml");
		assertNotNull(measures);
		assertFalse(measures.isEmpty());
		assertEquals(1.0, measures.get(0).getValue());
		assertEquals(MeasureStatus.N, measures.get(measures.size() - 1).getStatus());
	}
}
