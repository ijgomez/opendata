package org.opendata.madrid.services;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.FileInputStream;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.opendata.madrid.domain.Measure;
import org.opendata.madrid.enums.Magnitude;
import org.opendata.madrid.enums.MeasureStatus;
import org.opendata.madrid.enums.MeasureType;
import org.opendata.madrid.enums.Region;
import org.opendata.madrid.enums.Town;

/**
 * Pruebas de caracterización: fijan el comportamiento actual de la conversión
 * a {@link Measure} con constantes literales. No deben cambiar al actualizar dependencias.
 */
class CharacterizationTest {

	// horario.xml
	private static final int XML_RECORDS = 132;
	private static final int XML_MEASURES = 3168;
	private static final LocalDateTime XML_FIRST_DATE_TIME = LocalDateTime.of(2023, 1, 9, 1, 0);
	private static final LocalDateTime XML_LAST_DATE_TIME = LocalDateTime.of(2023, 1, 10, 0, 0);
	private static final double XML_FIRST_VALUE = 1.0;
	private static final double XML_LAST_VALUE = 0.0;
	private static final MeasureStatus XML_FIRST_STATUS = MeasureStatus.V;
	private static final MeasureStatus XML_LAST_STATUS = MeasureStatus.N;
	private static final double XML_VALUE_SUM = 36844.2;
	private static final int XML_VALID_COUNT = 2444;
	private static final int XML_INVALID_COUNT = 724;

	// Línea CSV de 56 campos: la hora h (1..24) tiene valor h * 1.5, válido si h es impar
	private static final int CSV_MEASURES = 24;
	private static final double CSV_VALUE_SUM = 450.0;
	private static final int CSV_VALID_COUNT = 12;
	private static final int CSV_INVALID_COUNT = 12;
	private static final LocalDateTime CSV_FIRST_DATE_TIME = LocalDateTime.of(2023, 1, 9, 1, 0);
	private static final LocalDateTime CSV_LAST_DATE_TIME = LocalDateTime.of(2023, 1, 10, 0, 0);

	private MadridOpenDataService<Object> service;

	@BeforeEach
	void setUp() {
		service = new MadridOpenDataService<>();
	}

	@Test
	void testXmlToMeasures() throws Exception {
		List<String[]> records;
		try (InputStream is = new FileInputStream("./src/test/resources/horario.xml")) {
			records = service.readXmlRecords(is);
		}
		assertEquals(XML_RECORDS, records.size());

		List<Measure> measures = service.toMeasures(records);

		assertEquals(XML_MEASURES, measures.size());

		Measure first = measures.get(0);
		Measure last = measures.get(measures.size() - 1);
		assertEquals(XML_FIRST_DATE_TIME, first.getDateTime().toLocalDateTime());
		assertEquals(XML_LAST_DATE_TIME, last.getDateTime().toLocalDateTime());
		assertEquals(XML_FIRST_VALUE, first.getValue());
		assertEquals(XML_LAST_VALUE, last.getValue());
		assertEquals(XML_FIRST_STATUS, first.getStatus());
		assertEquals(XML_LAST_STATUS, last.getStatus());
		assertEquals(MeasureType.HOURLY, first.getType());
		assertEquals(Magnitude.DIOXIDO_AZUFRE, first.getMagnitude());
		assertEquals(Magnitude.OZONO, last.getMagnitude());
		assertEquals("004", first.getStation().getCode());
		assertEquals("060", last.getStation().getCode());

		double sum = 0;
		int valid = 0;
		int invalid = 0;
		for (Measure measure : measures) {
			sum += measure.getValue();
			if (measure.getStatus() == MeasureStatus.V) {
				valid++;
			} else {
				invalid++;
			}
		}
		assertEquals(XML_VALUE_SUM, sum, 0.001);
		assertEquals(XML_VALID_COUNT, valid);
		assertEquals(XML_INVALID_COUNT, invalid);
	}

	@Test
	void testCsvLineToMeasures() {
		String[] line = new String[8 + 24 * 2];
		line[0] = "28";
		line[1] = "079";
		line[2] = "004";
		line[3] = "1";
		line[4] = "28079004_1_38";
		line[5] = "2023";
		line[6] = "01";
		line[7] = "09";
		for (int hour = 1; hour <= 24; hour++) {
			line[8 + (hour - 1) * 2] = String.valueOf(hour * 1.5);
			line[9 + (hour - 1) * 2] = (hour % 2 == 1) ? "V" : "N";
		}
		assertEquals(56, line.length);

		List<Measure> measures = service.toMeasures(line);

		assertEquals(CSV_MEASURES, measures.size());
		Measure first = measures.get(0);
		Measure last = measures.get(measures.size() - 1);
		assertEquals(CSV_FIRST_DATE_TIME, first.getDateTime().toLocalDateTime());
		assertEquals(CSV_LAST_DATE_TIME, last.getDateTime().toLocalDateTime());
		assertEquals(1.5, first.getValue());
		assertEquals(36.0, last.getValue());
		assertEquals(MeasureStatus.V, first.getStatus());
		assertEquals(MeasureStatus.N, last.getStatus());
		assertEquals(MeasureType.HOURLY, first.getType());
		assertEquals(Magnitude.DIOXIDO_AZUFRE, first.getMagnitude());
		assertEquals(Region.MADRID, first.getStation().getRegion());
		assertEquals(Town.MADRID, first.getStation().getTown());
		assertEquals("004", first.getStation().getCode());

		double sum = 0;
		int valid = 0;
		int invalid = 0;
		for (Measure measure : measures) {
			sum += measure.getValue();
			if (measure.getStatus() == MeasureStatus.V) {
				valid++;
			} else {
				invalid++;
			}
		}
		assertEquals(CSV_VALUE_SUM, sum, 0.001);
		assertEquals(CSV_VALID_COUNT, valid);
		assertEquals(CSV_INVALID_COUNT, invalid);
	}
}
