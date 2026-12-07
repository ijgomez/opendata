package org.opendata.madrid.services;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import java.util.List;
import java.util.concurrent.Callable;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.opendata.madrid.domain.Measure;
import org.opendata.madrid.exceptions.OpenDataServiceException;

@Tag("live")
class MadridWeatherDataServiceTest {
	
	private MadridWeatherDataService madridWeatherDataService;
	
	@BeforeEach
	void init () {
		this.madridWeatherDataService = new MadridWeatherDataService();
	}

	@Test
	void testReadRealTimeCsvData() throws OpenDataServiceException {
		List<Measure> results = madridWeatherDataService.readRealTimeCsvData();
		assertNotNull(results);
		assertNotEquals(0, results.size());
		results.stream().forEach(w -> {
			assertNotNull(w.getDateTime());
			assertNotNull(w.getValue());
			assertNotNull(w.getMagnitude());
			assertNotNull(w.getStatus());
			assertNotNull(w.getStation());
		});
	}

	@Test
	void testReadRealTimeXmlData() throws OpenDataServiceException {
		List<Measure> results = madridWeatherDataService.readRealTimeXmlData();
		assertNotNull(results);
		assertNotEquals(0, results.size());
		results.stream().forEach(w -> {
			assertNotNull(w.getDateTime());
			assertNotNull(w.getValue());
			assertNotNull(w.getMagnitude());
			assertNotNull(w.getStatus());
			assertNotNull(w.getStation());
		});
	}

	/**
	 * Los ficheros historicos manuales (300351 y 300352) ya no estan publicados en el portal (HTTP 404).
	 * Si el portal responde 404 se omite la prueba en lugar de fallar por un cambio de origen.
	 */
	private static List<Measure> readOrSkipIfGone(Callable<List<Measure>> reader) throws OpenDataServiceException {
		try {
			return reader.call();
		} catch (OpenDataServiceException e) {
			assumeFalse(String.valueOf(e.getMessage()).contains("404"), "Historical file no longer published: " + e.getMessage());
			throw e;
		} catch (Exception e) {
			throw new IllegalStateException(e);
		}
	}
	@Test
	void testReadHistoricalHourlyData() throws OpenDataServiceException {
		List<Measure> results;
		
		int[] years = {2019, 2020, 2021, 2022};
		
		for (int y : years) {
			
			int[] months = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12};
			
			for (int m : months) {
				results = readOrSkipIfGone(() -> this.madridWeatherDataService.readHistoricalHourlyData(y, m));
				assertNotNull(results);
				assertNotEquals(0, results.size());
				results.stream().forEach(w -> {
					assertNotNull(w.getDateTime());
					assertNotNull(w.getValue());
					assertNotNull(w.getMagnitude());
					assertNotNull(w.getStatus());
					assertNotNull(w.getStation());
				});
			}
			
		}
		
	}

	@Test
	void testReadHistoricalDailyData() throws OpenDataServiceException {
		List<Measure> results;
		
		int[] years = {2019, 2020, 2021, 2022};
		
		for (int y : years) {
			results = readOrSkipIfGone(() -> this.madridWeatherDataService.readHistoricalDailyData(y));
			assertNotNull(results);
			assertNotEquals(0, results.size());
			results.stream().forEach(w -> {
				assertNotNull(w.getDateTime());
				assertNotNull(w.getValue());
				assertNotNull(w.getMagnitude());
				assertNotNull(w.getStatus());
				assertNotNull(w.getStation());
			});
		}
		
	}

	@Test
	void testReadAccumulatedCsvData() throws OpenDataServiceException {
		List<Measure> results = madridWeatherDataService.readAccumulatedCsvData();
		assertNotNull(results);
		assertNotEquals(0, results.size());
		results.stream().forEach(m -> {
			assertNotNull(m.getDateTime());
			assertNotNull(m.getValue());
			assertNotNull(m.getMagnitude());
			assertNotNull(m.getStatus());
			assertNotNull(m.getStation());
		});
	}
	@Test
	void testReadAccumulatedXmlData() throws OpenDataServiceException {
		List<Measure> results = madridWeatherDataService.readAccumulatedXmlData();
		assertNotNull(results);
		assertNotEquals(0, results.size());
		results.stream().forEach(m -> {
			assertNotNull(m.getDateTime());
			assertNotNull(m.getValue());
			assertNotNull(m.getMagnitude());
			assertNotNull(m.getStatus());
			assertNotNull(m.getStation());
		});
	}
}
