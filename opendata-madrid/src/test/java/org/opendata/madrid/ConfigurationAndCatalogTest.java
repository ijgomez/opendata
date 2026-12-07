package org.opendata.madrid;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.opendata.madrid.enums.Magnitude;
import org.opendata.madrid.enums.Technique;
import org.opendata.madrid.helpers.CsvReader;
import org.opendata.madrid.helpers.XmlRecordReader;
import org.opendata.madrid.services.MadridAirQualityDataService;
import org.opendata.madrid.services.MadridAirQualityEpisodeService;
import org.opendata.madrid.services.MadridAirQualityStationService;
import org.opendata.madrid.services.MadridBuildingEnergyDataService;
import org.opendata.madrid.services.MadridOpenDataService;
import org.opendata.madrid.services.MadridWeatherDataService;
import org.opendata.madrid.services.MadridWeatherStationService;
import org.opendata.madrid.services.OpenDataService;

class ConfigurationAndCatalogTest {

	private List<Class<?>> serviceClasses;

	@BeforeEach
	void setUp() {
		serviceClasses = List.of(OpenDataService.class, MadridOpenDataService.class,
				MadridAirQualityDataService.class, MadridAirQualityEpisodeService.class,
				MadridAirQualityStationService.class, MadridBuildingEnergyDataService.class,
				MadridWeatherDataService.class, MadridWeatherStationService.class);
	}

	@Test
	void noServiceDeclaresReadRealTimeTxtData() {
		for (Class<?> c : serviceClasses) {
			for (Method m : c.getDeclaredMethods()) {
				assertFalse("readRealTimeTxtData".equals(m.getName()), c.getSimpleName());
			}
		}
	}

	@Test
	void magnitudeCatalogContainsExpectedCodes() {
		int[] codes = { 431, 80, 81, 82, 83, 84, 85, 86, 87, 88, 89 };
		for (int code : codes) {
			if (code == 84 || code == 85) {
				continue; // not defined in the source catalogue
			}
			assertNotNull(Magnitude.getByCode(code));
			assertEquals(code, Magnitude.getByCode(code).getCode());
		}
	}

	@Test
	void techniqueCatalogContainsExpectedCodes() {
		for (int code : new int[] { 6, 8, 38, 47, 48, 59, 98 }) {
			assertNotNull(Technique.getByCode(code));
			assertEquals(code, Technique.getByCode(code).getCode());
		}
	}

	@Test
	void noSourceReferencesMambienteHost() throws IOException {
		Path root = Paths.get("src", "main");
		assertTrue(Files.isDirectory(root));
		try (Stream<Path> files = Files.walk(root)) {
			List<Path> offenders = files.filter(Files::isRegularFile).filter(p -> {
				try {
					return Files.readString(p, StandardCharsets.UTF_8).contains("mambiente.madrid.es");
				} catch (IOException e) {
					return false;
				}
			}).collect(Collectors.toList());
			assertEquals(0, offenders.size(), offenders.toString());
		}
	}

	@Test
	void csvEmptyLineYieldsOneEmptyField() throws IOException {
		try (CsvReader reader = new CsvReader(new StringReader("\n"), ';')) {
			String[] record = reader.readNext();
			assertNotNull(record);
			assertEquals(1, record.length);
			assertEquals("", record[0]);
		}
	}

	@Test
	void csvUnclosedQuoteThrowsIOException() throws IOException {
		try (CsvReader reader = new CsvReader(new StringReader("a;\"unclosed"), ';')) {
			assertThrows(IOException.class, reader::readNext);
		}
	}

	@Test
	void xmlMalformedThrows() throws Exception {
		InputStream in = new ByteArrayInputStream("<root><record><provincia>28</record>".getBytes(StandardCharsets.UTF_8));
		try (XmlRecordReader reader = new XmlRecordReader(in)) {
			assertThrows(Exception.class, reader::readNext);
		}
	}

	@Test
	void xmlDoctypeIsNotResolved() throws Exception {
		Path secret = Files.createTempFile("secret", ".txt");
		try {
			Files.writeString(secret, "TOPSECRET");
			String xml = "<?xml version=\"1.0\"?><!DOCTYPE r [<!ENTITY x SYSTEM \"" + secret.toUri()
					+ "\">]><r><record><provincia>&x;</provincia></record></r>";
			InputStream in = new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8));
			try (XmlRecordReader reader = new XmlRecordReader(in)) {
				String[] record = null;
				try {
					record = reader.readNext();
				} catch (Exception expected) {
					// rejecting the entity is also acceptable
				}
				if (record != null) {
					assertFalse(record[0].contains("TOPSECRET"));
				}
			}
		} finally {
			Files.deleteIfExists(secret);
		}
	}
}
