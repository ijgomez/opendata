package org.opendata.madrid.services;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.TimeZone;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

import org.opendata.madrid.domain.Measure;
import org.opendata.madrid.enums.MeasureStatus;
import org.opendata.madrid.enums.MeasureType;

import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import net.jqwik.api.constraints.IntRange;
import net.jqwik.api.constraints.Size;

class MeasureMappingPropertyTest {

	private static final int[] MAGNITUDES = { 1, 6, 7, 8, 9, 10, 12, 14 };

	/**
	 * Feature: update-dependencies, Property 1: El XML actual y el CSV producen las mismas mediciones.
	 *
	 * <p>Validates: Requirements 6.5, 7.5, 18.1, 18.2, 18.3, 18.4
	 */
	@Property(tries = 100)
	void xmlAndCsvAreEquivalent(
			@ForAll boolean legacy,
			@ForAll @IntRange(min = 1, max = 60) int station,
			@ForAll @IntRange(min = 0, max = 7) int magnitudeIndex,
			@ForAll @IntRange(min = 2015, max = 2035) int year,
			@ForAll @IntRange(min = 1, max = 12) int month,
			@ForAll @IntRange(min = 1, max = 28) int day,
			@ForAll @Size(24) List<@IntRange(min = 0, max = 999) Integer> values,
			@ForAll @Size(24) List<Boolean> valid,
			@ForAll @IntRange(min = 0, max = 3) int extraHeaders,
			@ForAll long seed) throws Exception {

		String[] csv = new String[56];
		csv[0] = "28";
		csv[1] = "079";
		csv[2] = String.valueOf(station);
		csv[3] = String.valueOf(MAGNITUDES[magnitudeIndex]);
		csv[4] = "28079" + String.format("%03d", station) + "_" + csv[3] + "_8";
		csv[5] = String.valueOf(year);
		csv[6] = String.format("%02d", month);
		csv[7] = String.format("%02d", day);
		for (int h = 0; h < 24; h++) {
			csv[8 + 2 * h] = String.valueOf(values.get(h));
			csv[9 + 2 * h] = valid.get(h) ? "V" : "N";
		}

		String[] names = new String[56];
		String[] head = { "PROVINCIA", "MUNICIPIO", "ESTACION", "MAGNITUD", "PUNTO_MUESTREO", "ANO", "MES", "DIA" };
		System.arraycopy(head, 0, names, 0, 8);
		for (int h = 1; h <= 24; h++) {
			names[8 + 2 * (h - 1)] = String.format("H%02d", h);
			names[9 + 2 * (h - 1)] = String.format("V%02d", h);
		}

		List<String> elements = new ArrayList<>();
		for (int i = 0; i < 56; i++) {
			elements.add("<" + names[i] + ">" + csv[i] + "</" + names[i] + ">");
		}
		for (int i = 0; i < extraHeaders; i++) {
			elements.add("<EXTRA" + i + ">ignored</EXTRA" + i + ">");
		}
		Collections.shuffle(elements, new Random(seed));

		String body = String.join("", elements);
		String xml = legacy
				? "<Datos_Horarios><Dato_Horario>" + body + "</Dato_Horario></Datos_Horarios>"
				: "<Result><page>1</page><records><record>" + body + "</record></records></Result>";

		MadridAirQualityDataService service = new MadridAirQualityDataService();
		List<String[]> records = service.readXmlRecords(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
		assertEquals(1, records.size());

		List<Measure> fromXml = service.toMeasures(records);
		List<Measure> fromCsv = service.toMeasures(csv);

		assertEquals(24, fromCsv.size());
		assertEquals(fromCsv, fromXml);
	}

/**
 * Feature: update-dependencies, Property 2: Cada par valor y código produce una medición en su hora.
 *
 * <p>Validates: Requirements 12.3, 12.4, 12.10
 */
@Property(tries = 100)
void hoursAndZone(
@ForAll @IntRange(min = 1, max = 60) int station,
@ForAll @IntRange(min = 0, max = 7) int magnitudeIndex,
@ForAll @IntRange(min = 2015, max = 2035) int year,
@ForAll @IntRange(min = 1, max = 12) int month,
@ForAll @IntRange(min = 1, max = 28) int day,
@ForAll @Size(24) List<@IntRange(min = 0, max = 999) Integer> values,
@ForAll @Size(24) List<Boolean> valid,
@ForAll("zones") String zoneId) {

String[] csv = new String[56];
csv[0] = "28";
csv[1] = "079";
csv[2] = String.valueOf(station);
csv[3] = String.valueOf(MAGNITUDES[magnitudeIndex]);
csv[4] = "28079" + String.format("%03d", station) + "_" + csv[3] + "_8";
csv[5] = String.valueOf(year);
csv[6] = String.format("%02d", month);
csv[7] = String.format("%02d", day);
for (int h = 0; h < 24; h++) {
csv[8 + 2 * h] = String.valueOf(values.get(h));
csv[9 + 2 * h] = valid.get(h) ? "V" : "N";
}

TimeZone previous = TimeZone.getDefault();
try {
TimeZone.setDefault(TimeZone.getTimeZone(zoneId));
List<Measure> measures = new MadridAirQualityDataService().toMeasures(csv);

assertEquals(24, measures.size());
ZoneId madrid = ZoneId.of("Europe/Madrid");
ZonedDateTime midnight = LocalDateTime.of(year, month, day, 0, 0).atZone(madrid);
for (int h = 0; h < 24; h++) {
Measure measure = measures.get(h);
// Hora H(h+1): medianoche en Europe/Madrid + (h+1) horas transcurridas (correcto en cambios de hora).
assertEquals(midnight.plusHours(h + 1).toInstant(), measure.getDateTime().toInstant());
assertEquals(madrid, measure.getDateTime().getZone());
assertEquals(values.get(h).doubleValue(), measure.getValue());
assertEquals(valid.get(h) ? MeasureStatus.V : MeasureStatus.N, measure.getStatus());
}
} finally {
TimeZone.setDefault(previous);
}
}

@Provide
Arbitrary<String> zones() {
return Arbitraries.of("UTC", "America/New_York", "Asia/Tokyo", "Europe/Madrid", "Pacific/Auckland");
}

	/**
	 * Feature: update-dependencies, Property 3: El estado de la medición depende solo del código de validación.
	 *
	 * <p>Validates: Requirements 12.1, 12.2
	 */
	@Property(tries = 100)
	void statusFromValidationCode(@ForAll("validationCodes") String code) {
		List<Measure> measures = new ArrayList<>();
		new MadridAirQualityDataService().buildMeasure(null, MeasureType.HOURLY,
				ZonedDateTime.of(2024, 1, 1, 1, 0, 0, 0, ZoneId.of("Europe/Madrid")), "1", code, measures);

		assertEquals(1, measures.size());
		assertEquals("V".equals(code) ? MeasureStatus.V : MeasureStatus.N, measures.get(0).getStatus());
	}

	/**
	 * Feature: update-dependencies, Property 4: El campo de punto de muestreo no influye en el resultado.
	 *
	 * <p>Validates: Requirements 12.8
	 */
	@Property(tries = 100)
	void samplingPointIgnored(
			@ForAll @IntRange(min = 1, max = 60) int station,
			@ForAll @IntRange(min = 0, max = 7) int magnitudeIndex,
			@ForAll @IntRange(min = 2015, max = 2035) int year,
			@ForAll @IntRange(min = 1, max = 12) int month,
			@ForAll @IntRange(min = 1, max = 28) int day,
			@ForAll @Size(24) List<@IntRange(min = 0, max = 999) Integer> values,
			@ForAll @Size(24) List<Boolean> valid,
			@ForAll("samplingPoints") String samplingPoint) {

		String[] csv = new String[56];
		csv[0] = "28";
		csv[1] = "079";
		csv[2] = String.valueOf(station);
		csv[3] = String.valueOf(MAGNITUDES[magnitudeIndex]);
		csv[4] = "28079" + String.format("%03d", station) + "_" + csv[3] + "_8";
		csv[5] = String.valueOf(year);
		csv[6] = String.format("%02d", month);
		csv[7] = String.format("%02d", day);
		for (int h = 0; h < 24; h++) {
			csv[8 + 2 * h] = String.valueOf(values.get(h));
			csv[9 + 2 * h] = valid.get(h) ? "V" : "N";
		}

		MadridAirQualityDataService service = new MadridAirQualityDataService();
		List<Measure> expected = service.toMeasures(csv);

		String[] other = csv.clone();
		other[4] = samplingPoint;
		List<Measure> actual = service.toMeasures(other);

		assertEquals(24, expected.size());
		assertEquals(expected, actual);
	}

	@Provide
	Arbitrary<String> samplingPoints() {
		Arbitrary<String> formatted = Arbitraries.strings().alpha().numeric().ofMaxLength(8)
				.list().ofMinSize(1).ofMaxSize(3).map(parts -> String.join("_", parts));
		Arbitrary<String> pipe = Arbitraries.strings().numeric().ofMaxLength(10).map(s -> s + "|" + s + ":" + s);
		return Arbitraries.oneOf(Arbitraries.just(""), Arbitraries.strings().ofMaxLength(20), formatted, pipe);
	}

	@Provide
	Arbitrary<String> validationCodes() {
		return Arbitraries.oneOf(
				Arbitraries.of("V", "v", "N", "n", "", " ", " V", "V ", "VV", "\t", "\n"),
				Arbitraries.strings().ofMaxLength(5));
	}
}
