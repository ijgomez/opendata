package org.opendata.madrid.services;



import java.util.List;


import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.opendata.madrid.domain.Measure;
import org.opendata.madrid.exceptions.OpenDataServiceException;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@Tag("live")
class MadridAirQualityDataServiceTest {

	private MadridAirQualityDataService madridAirQualityService;
	
	@BeforeEach
	void init () {
		this.madridAirQualityService = new MadridAirQualityDataService();
	}
	
	@Test
	void testRealTimeCsvData() throws OpenDataServiceException {
		List<Measure> results = madridAirQualityService.readRealTimeCsvData();
		assertNotNull(results);
		assertNotEquals(0, results.size());
		results.stream().forEach(aq -> {
			assertNotNull(aq.getDateTime());
			assertNotNull(aq.getValue());
			assertNotNull(aq.getMagnitude());
			assertNotNull(aq.getStatus());
			assertNotNull(aq.getStation());
		});
	}
	
	@Test
	void testRealTimeXmlData() throws OpenDataServiceException {
		List<Measure> results = madridAirQualityService.readRealTimeXmlData();
		assertNotNull(results);
		assertNotEquals(0, results.size());
		results.stream().forEach(aq -> {
			assertNotNull(aq.getDateTime());
			assertNotNull(aq.getValue());
			assertNotNull(aq.getMagnitude());
			assertNotNull(aq.getStatus());
			assertNotNull(aq.getStation());
		});
	}
	
	@Test
	void testReadHistoricalData() throws OpenDataServiceException {
		List<Measure> results = madridAirQualityService.readHistoricalData(2022);
		assertNotNull(results);
		assertNotEquals(0, results.size());
		results.stream().forEach(aq -> {
			assertNotNull(aq.getDateTime());
			assertNotNull(aq.getValue());
			assertNotNull(aq.getMagnitude());
			assertNotNull(aq.getStatus());
			assertNotNull(aq.getStation());
		});
	}

	@Test
	void testReadAccumulatedCsvData() throws OpenDataServiceException {
		List<Measure> results = madridAirQualityService.readAccumulatedCsvData();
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
		List<Measure> results = madridAirQualityService.readAccumulatedXmlData();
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
