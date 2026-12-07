package org.opendata.madrid.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.YearMonth;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.opendata.madrid.domain.EnergyConsumption;
import org.opendata.madrid.enums.EnergyClass;
import org.opendata.madrid.enums.EnergyUnit;
import org.opendata.madrid.enums.SensorType;
import org.opendata.madrid.exceptions.OpenDataServiceException;

class MadridBuildingEnergyDataServiceTest {

	private MadridBuildingEnergyDataService service;

	@BeforeEach
	void init() {
		this.service = new MadridBuildingEnergyDataService();
	}

	/**
	 * The fixture has a leading BOM and 7 data records: 6 real rows (the one with
	 * building type #N/D has no building ID, so it is skipped) plus one row crafted
	 * from the real #N/D row with building ID 9999.
	 */
	private List<EnergyConsumption> readFixture() throws IOException {
		try (InputStream in = getClass().getResourceAsStream("/energy-consumption.csv")) {
			assertNotNull(in);
			return service.readCsv(in, StandardCharsets.UTF_8, ';', true, service::toEnergyConsumption);
		}
	}

	@Test
	void testReadFixtureSkipsRowWithoutBuildingId() throws IOException {
		List<EnergyConsumption> results = readFixture();
		assertNotNull(results);
		assertEquals(6, results.size());
	}

	@Test
	void testNegativeConsumptionIsKept() throws IOException {
		EnergyConsumption c = readFixture().get(0);
		assertEquals(YearMonth.of(2020, 3), c.getPeriod());
		assertEquals(Integer.valueOf(209), c.getBuildingId());
		assertEquals("CEIP Pi i Margall", c.getBuildingName());
		assertEquals(Integer.valueOf(1), c.getDistrictCode());
		assertEquals(Double.valueOf(440230.55), c.getUtmX());
		assertEquals(Double.valueOf(-3.7046107649803), c.getLongitude());
		assertEquals(SensorType.EXTERNAL, c.getSensorType());
		assertEquals(EnergyClass.REACTIVE, c.getEnergyClass());
		assertEquals(EnergyUnit.KVARH, c.getUnit());
		assertEquals(Double.valueOf(-1082), c.getConsumption());
	}

	@Test
	void testEmptyConsumptionIsKeptAsNull() throws IOException {
		EnergyConsumption c = readFixture().get(1);
		assertEquals(Integer.valueOf(772), c.getBuildingId());
		assertNull(c.getConsumption());
		assertEquals(EnergyUnit.KWH, c.getUnit());
	}

	@Test
	void testExternoAndKVArhMapIgnoringCase() throws IOException {
		EnergyConsumption c = readFixture().get(2);
		assertEquals(Integer.valueOf(2520), c.getBuildingId());
		assertEquals(SensorType.EXTERNAL, c.getSensorType());
		assertEquals(EnergyClass.REACTIVE, c.getEnergyClass());
		assertEquals(EnergyUnit.KVARH, c.getUnit());
		// trailing space in the real latitude value
		assertEquals(Double.valueOf(40.394734071819954), c.getLatitude());
		assertEquals(Double.valueOf(79.19999695), c.getConsumption());
	}

	@Test
	void testAddressWithLineBreakIsSingleRecord() throws IOException {
		EnergyConsumption c = readFixture().get(3);
		assertEquals(Integer.valueOf(0), c.getBuildingId());
		assertEquals("\nPASEO  PUERTA DEL ANGEL,  7  28011  MADRID ", c.getAddress());
		assertEquals("MONCLOA - ARAVACA", c.getDistrictName());
		assertEquals(EnergyClass.ACTIVE, c.getEnergyClass());
		assertEquals(Double.valueOf(82840.00781), c.getConsumption());
	}

	@Test
	void testNotAvailableBuildingTypeIsKeptAsText() throws IOException {
		EnergyConsumption c = readFixture().get(4);
		assertEquals(Integer.valueOf(9999), c.getBuildingId());
		assertEquals("#N/D", c.getBuildingType());
		assertEquals("#N/D", c.getBuildingName());
		assertNull(c.getDistrictCode());
		assertNull(c.getUtmX());
		assertNull(c.getLatitude());
		assertEquals(EnergyClass.GAS, c.getEnergyClass());
		assertEquals(Double.valueOf(10346.60254), c.getConsumption());
	}

	@Test
	@Tag("live")
	void testReadMonthlyDataLive() throws OpenDataServiceException {
		List<EnergyConsumption> results = service.readMonthlyData();
		assertNotNull(results);
		assertFalse(results.isEmpty());
		for (EnergyConsumption c : results) {
			assertNotNull(c.getPeriod());
			assertNotNull(c.getBuildingId());
			assertNotNull(c.getSensor());
		}
	}

	@Test
	void testUnknownUnitZeroLeavesUnitEmpty() throws IOException {
		EnergyConsumption c = readFixture().get(5);
		assertEquals(YearMonth.of(2026, 2), c.getPeriod());
		assertEquals(Integer.valueOf(1131), c.getBuildingId());
		assertNull(c.getUnit());
		assertEquals(SensorType.EXTERNAL, c.getSensorType());
		assertEquals(Double.valueOf(361397), c.getConsumption());
	}
}
