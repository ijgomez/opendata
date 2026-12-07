package org.opendata.madrid.services;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.time.YearMonth;
import java.util.List;

import org.opendata.madrid.domain.EnergyConsumption;
import org.opendata.madrid.enums.EnergyClass;
import org.opendata.madrid.enums.EnergyUnit;
import org.opendata.madrid.enums.SensorType;

import com.opencsv.CSVWriter;

import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.Combinators;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import net.jqwik.api.arbitraries.StringArbitrary;

class EnergyConsumptionPropertyTest {

	private static final byte[] BOM = { (byte) 0xEF, (byte) 0xBB, (byte) 0xBF };

	private final MadridBuildingEnergyDataService service = new MadridBuildingEnergyDataService();

	@Provide
	Arbitrary<YearMonth> periods() {
		return Combinators.combine(
				Arbitraries.integers().between(2020, 2030),
				Arbitraries.integers().between(1, 12))
				.as(YearMonth::of);
	}

	/** Text with accents, separators, double quotes and line breaks; may be empty. */
	@Provide
	Arbitrary<String> texts() {
		StringArbitrary chars = Arbitraries.strings()
				.withChars("abcXYZ019 ,;\"\n\u00e1\u00e9\u00ed\u00f3\u00fa\u00f1\u00d1\u00c1\u00fc")
				.ofMinLength(0).ofMaxLength(15);
		return chars;
	}

	@Provide
	Arbitrary<Integer> buildingIds() {
		return Arbitraries.integers().between(1, 999_999);
	}

	@Provide
	Arbitrary<Integer> optionalCodes() {
		return Arbitraries.integers().between(1, 99).injectNull(0.2);
	}

	@Provide
	Arbitrary<Double> optionalDoubles() {
		return Arbitraries.doubles().between(-1_000_000d, 10_000_000d).injectNull(0.2);
	}

	@Provide
	Arbitrary<SensorType> sensorTypes() {
		return Arbitraries.of(SensorType.class).injectNull(0.1);
	}

	@Provide
	Arbitrary<EnergyClass> energyClasses() {
		return Arbitraries.of(EnergyClass.class).injectNull(0.1);
	}

	@Provide
	Arbitrary<EnergyUnit> energyUnits() {
		return Arbitraries.of(EnergyUnit.class).injectNull(0.1);
	}

	/**
	 * Feature: update-dependencies, Property 10: Ida y vuelta de filas de consumo de energía.
	 *
	 * <p><b>Validates: Requirements 14.1, 14.3, 14.4, 14.5, 14.6, 14.7, 14.8, 14.9, 14.12</b></p>
	 */
	@Property(tries = 100)
	void roundTrip(
			@ForAll("periods") YearMonth period,
			@ForAll("buildingIds") int buildingId,
			@ForAll("texts") String buildingType,
			@ForAll("texts") String buildingName,
			@ForAll("texts") String address,
			@ForAll("texts") String districtName,
			@ForAll("optionalCodes") Integer districtCode,
			@ForAll("texts") String neighbourhoodName,
			@ForAll("optionalCodes") Integer neighbourhoodCode,
			@ForAll("optionalDoubles") Double utmX,
			@ForAll("optionalDoubles") Double utmY,
			@ForAll("optionalDoubles") Double longitude,
			@ForAll("optionalDoubles") Double latitude,
			@ForAll("texts") String sensor,
			@ForAll("sensorTypes") SensorType sensorType,
			@ForAll("energyClasses") EnergyClass energyClass,
			@ForAll("texts") String sensorGroup,
			@ForAll("energyUnits") EnergyUnit unit,
			@ForAll("optionalDoubles") Double consumption,
			@ForAll boolean withBom) throws IOException {
		EnergyConsumption expected = new EnergyConsumption();
		expected.setPeriod(period);
		expected.setBuildingId(buildingId);
		expected.setBuildingType(buildingType);
		expected.setBuildingName(buildingName);
		expected.setAddress(address);
		expected.setDistrictName(districtName);
		expected.setDistrictCode(districtCode);
		expected.setNeighbourhoodName(neighbourhoodName);
		expected.setNeighbourhoodCode(neighbourhoodCode);
		expected.setUtmX(utmX);
		expected.setUtmY(utmY);
		expected.setLongitude(longitude);
		expected.setLatitude(latitude);
		expected.setSensor(sensor);
		expected.setSensorType(sensorType);
		expected.setEnergyClass(energyClass);
		expected.setSensorGroup(sensorGroup);
		expected.setUnit(unit);
		expected.setConsumption(consumption);

		String[] fields = {
				String.valueOf(period.getYear()), String.valueOf(period.getMonthValue()), String.valueOf(buildingId),
				buildingType, buildingName, address, districtName, text(districtCode),
				neighbourhoodName, text(neighbourhoodCode),
				text(utmX), text(utmY), text(longitude), text(latitude),
				sensor, sensorType == null ? "" : sensorType.getCode(),
				energyClass == null ? "" : energyClass.getCode(), sensorGroup,
				unit == null ? "" : unit.getCode(), text(consumption) };

		ByteArrayOutputStream out = new ByteArrayOutputStream();
		if (withBom) {
			out.write(BOM);
		}
		try (Writer w = new OutputStreamWriter(out, StandardCharsets.UTF_8);
				CSVWriter writer = new CSVWriter(w, ';', CSVWriter.DEFAULT_QUOTE_CHARACTER,
						CSVWriter.DEFAULT_ESCAPE_CHARACTER, "\n")) {
			writer.writeNext(fields);
		}

		List<EnergyConsumption> actual = service.readCsv(new ByteArrayInputStream(out.toByteArray()),
				StandardCharsets.UTF_8, ';', false, service::toEnergyConsumption);

		assertEquals(List.of(expected), actual);
	}

	/** A well-formed row with the given building ID. */
	private static String[] validRow(int buildingId, int year, int month, String name) {
		return new String[] {
				String.valueOf(year), String.valueOf(month), String.valueOf(buildingId),
				"type", name, "address", "district", "1", "neighbourhood", "11",
				"1.5", "2.5", "-3.7", "40.4", "sensor", "", "", "group", "", "10.5" };
	}

	@Provide
	Arbitrary<String[]> validRows() {
		return Combinators.combine(buildingIds(), Arbitraries.integers().between(2020, 2030),
				Arbitraries.integers().between(1, 12), texts())
				.as(EnergyConsumptionPropertyTest::validRow);
	}

	@Provide
	Arbitrary<String[]> invalidRows() {
		Arbitrary<String> notInteger = Arbitraries.of("", "abc", "1.5", "x1", "#N/D", "1e3");
		Arbitrary<String[]> shortRows = Combinators.combine(validRows(), Arbitraries.integers().between(1, 19))
				.as((row, n) -> {
					String[] cut = java.util.Arrays.copyOf(row, n);
					if (n == 1) {
						cut[0] = "abc"; // a single blank field would be treated as an empty line
					}
					return cut;
				});
		Arbitrary<String[]> badField = Combinators.combine(validRows(), Arbitraries.integers().between(0, 2), notInteger)
				.as((row, index, bad) -> {
					row[index] = bad;
					return row;
				});
		return Arbitraries.oneOf(shortRows, badField);
	}

	/**
	 * Feature: update-dependencies, Property 13: Las filas de consumo inválidas se omiten sin afectar a las válidas.
	 *
	 * <p><b>Validates: Requirements 14.13</b></p>
	 */
	@Property(tries = 100)
	void invalidRowsSkipped(@ForAll("mixedRows") List<MixedRow> rows) {
		List<EnergyConsumption> expected = new java.util.ArrayList<>();
		List<EnergyConsumption> actual = new java.util.ArrayList<>();
		for (MixedRow row : rows) {
			if (row.valid()) {
				expected.addAll(service.toEnergyConsumption(row.fields()));
			}
			actual.addAll(service.toEnergyConsumption(row.fields()));
		}
		assertEquals(rows.stream().filter(MixedRow::valid).count(), actual.size());
		assertEquals(expected, actual);
	}

	record MixedRow(boolean valid, String[] fields) {
	}

	@Provide
	Arbitrary<List<MixedRow>> mixedRows() {
		Arbitrary<MixedRow> valid = validRows().map(f -> new MixedRow(true, f));
		Arbitrary<MixedRow> invalid = invalidRows().map(f -> new MixedRow(false, f));
		return Arbitraries.oneOf(valid, invalid).list().ofMinSize(0).ofMaxSize(15);
	}

	/**
	 * Feature: update-dependencies, Property 12: Los valores codificados desconocidos no hacen perder la fila.
	 *
	 * <p><b>Validates: Requirements 14.11</b></p>
	 */
	@Property(tries = 100)
	void unknownCodedValueKeepsRow(
			@ForAll("validRows") String[] row,
			@ForAll("codedColumns") int column,
			@ForAll("unknownCodes") String unknown) {
		List<EnergyConsumption> original = service.toEnergyConsumption(row.clone());
		assertEquals(1, original.size());

		String[] modified = row.clone();
		modified[column] = unknown;
		List<EnergyConsumption> actual = service.toEnergyConsumption(modified);

		EnergyConsumption expected = original.get(0);
		switch (column) {
			case 15 -> expected.setSensorType(null);
			case 16 -> expected.setEnergyClass(null);
			default -> expected.setUnit(null);
		}
		assertEquals(List.of(expected), actual);
	}

	/** Column indexes of TIPO, CLASE and UNIDADES. */
	@Provide
	Arbitrary<Integer> codedColumns() {
		return Arbitraries.of(15, 16, 18);
	}

	/** Text that matches no enum code, in any case: the leading '?' is not part of any documented code. */
	@Provide
	Arbitrary<String> unknownCodes() {
		return Arbitraries.strings().alpha().numeric().ofMinLength(0).ofMaxLength(8).map(s -> "?" + s);
	}

	private static String text(Object value) {
		return value == null ? "" : String.valueOf(value);
	}
}
