package org.opendata.madrid.services;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.opendata.madrid.domain.Station;
import org.opendata.madrid.exceptions.OpenDataServiceException;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@Tag("live")
public class MadridWeatherStationServiceTest {

	private MadridWeatherStationService madridWeatherStationService;
	
	@BeforeEach
	public void init () {
		this.madridWeatherStationService = new MadridWeatherStationService();
	}
	@Test
	public void testReadStationCsvData() throws OpenDataServiceException {
		List<Station> results = madridWeatherStationService.readStationCsvData();
		assertNotNull(results);
		assertNotEquals(0, results.size());
	}

}
