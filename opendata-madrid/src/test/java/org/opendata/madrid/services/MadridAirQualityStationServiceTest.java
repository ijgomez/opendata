package org.opendata.madrid.services;


import java.util.List;


import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.opendata.madrid.domain.Station;
import org.opendata.madrid.exceptions.OpenDataServiceException;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class MadridAirQualityStationServiceTest {

	private MadridAirQualityStationService madridAirQualityStationService;
	
	@BeforeEach
	public void init () {
		this.madridAirQualityStationService = new MadridAirQualityStationService();
	}
	
	@Test
	public void testReadStationCsvData() throws OpenDataServiceException {
		List<Station> results = madridAirQualityStationService.readStationCsvData();
		assertNotNull(results);
		assertNotEquals(0, results.size());
	}

}
