package org.opendata.madrid.services;

import java.nio.charset.StandardCharsets;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.List;

import org.opendata.madrid.domain.EnergyConsumption;
import org.opendata.madrid.enums.EnergyClass;
import org.opendata.madrid.enums.EnergyUnit;
import org.opendata.madrid.enums.SensorType;
import org.opendata.madrid.exceptions.OpenDataServiceException;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class MadridBuildingEnergyDataService extends MadridOpenDataService<EnergyConsumption> {

	private static final String DATASET = "300430-0-consumo-energia-edificios";

	private static final String NOT_AVAILABLE = "#N/D";

	private static final int FIELDS = 20;

	/**
	 * Reads the monthly energy consumption of municipal buildings (CSV, UTF-8, ';').
	 * @throws OpenDataServiceException if the download or parsing fails
	 */
	public List<EnergyConsumption> readMonthlyData() throws OpenDataServiceException {
		return downloadCsvData(resolveResourceUrl(DATASET, "CSV"), StandardCharsets.UTF_8, ';', true, this::toEnergyConsumption);
	}

	List<EnergyConsumption> toEnergyConsumption(String[] line) {
		if (line == null || line.length == 0 || (line.length == 1 && line[0].isBlank())) {
			return List.of();
		}
		if (line.length < FIELDS) {
			log.error("Invalid energy CSV data: {} fields, expected {}", line.length, FIELDS);
			log.debug("Data: {}", Arrays.toString(line));
			return List.of();
		}
		EnergyConsumption c = new EnergyConsumption();
		try {
			int year = Integer.parseInt(line[0].trim());
			int month = Integer.parseInt(line[1].trim());
			c.setPeriod(YearMonth.of(year, month));
			c.setBuildingId(Integer.valueOf(line[2].trim()));
		} catch (RuntimeException e) {
			log.error("Invalid energy CSV data: {}", e.getMessage());
			log.debug("Data: {}", Arrays.toString(line));
			return List.of();
		}
		c.setBuildingType(line[3]);
		c.setBuildingName(line[4]);
		c.setAddress(line[5]);
		c.setDistrictName(line[6]);
		c.setDistrictCode(optionalInteger(line[7], "DISTRITO"));
		c.setNeighbourhoodName(line[8]);
		c.setNeighbourhoodCode(optionalInteger(line[9], "BARRIO"));
		c.setUtmX(optionalDouble(line[10], "UTMX"));
		c.setUtmY(optionalDouble(line[11], "UTMY"));
		c.setLongitude(optionalDouble(line[12], "LONGITUD"));
		c.setLatitude(optionalDouble(line[13], "LATITUD"));
		c.setSensor(line[14]);
		c.setSensorType(codedValue(line[15], "TIPO", SensorType::getByCode));
		c.setEnergyClass(codedValue(line[16], "CLASE", EnergyClass::getByCode));
		c.setSensorGroup(line[17]);
		c.setUnit(codedValue(line[18], "UNIDADES", EnergyUnit::getByCode));
		c.setConsumption(optionalDouble(line[19], "CONSUMO"));
		return List.of(c);
	}

	private static <T> T codedValue(String value, String field, java.util.function.Function<String, T> lookup) {
		String text = value == null ? "" : value.trim();
		try {
			return lookup.apply(text);
		} catch (IllegalArgumentException e) {
			log.warn("Unknown {} value '{}'", field, text);
			return null;
		}
	}

	private static Double optionalDouble(String value, String field) {
		String text = value == null ? "" : value.trim();
		if (text.isEmpty() || NOT_AVAILABLE.equals(text)) {
			return null;
		}
		try {
			return Double.valueOf(text);
		} catch (NumberFormatException e) {
			log.warn("Non numeric {} value '{}'", field, text);
			return null;
		}
	}

	private static Integer optionalInteger(String value, String field) {
		String text = value == null ? "" : value.trim();
		if (text.isEmpty() || NOT_AVAILABLE.equals(text)) {
			return null;
		}
		try {
			return Integer.valueOf(text);
		} catch (NumberFormatException e) {
			log.warn("Non numeric {} value '{}'", field, text);
			return null;
		}
	}
}
