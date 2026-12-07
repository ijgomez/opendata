package org.opendata.madrid.services;


import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.opendata.madrid.domain.Station;
import org.opendata.madrid.exceptions.OpenDataServiceException;

@Tag("live")
class MadridAirQualityStationServiceTest {

	private MadridAirQualityStationService madridAirQualityStationService;
	
	@BeforeEach
	void init () {
		this.madridAirQualityStationService = new MadridAirQualityStationService();
	}
	
	@Test
	void testReadStationCsvData() throws OpenDataServiceException {
		List<Station> results = madridAirQualityStationService.readStationCsvData();
		assertNotNull(results);
		assertNotEquals(0, results.size());
		assertEquals(24, results.size());
	}

}
