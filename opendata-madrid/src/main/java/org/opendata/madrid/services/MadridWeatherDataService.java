package org.opendata.madrid.services;

import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

import org.opendata.madrid.domain.Measure;
import org.opendata.madrid.exceptions.OpenDataServiceException;

public class MadridWeatherDataService extends MadridOpenDataService<Measure> {
	
	private static final String REAL_TIME_DATASET = "300392-0-meteorologia-tiempo-real";

	private static final String ACCUMULATED_DATASET = "300754-0-meteorologia-tiempo-real-acumula";

	public List<Measure> readRealTimeCsvData() throws OpenDataServiceException {
		return super.downloadCsvData(resolveResourceUrl(REAL_TIME_DATASET, "CSV"), StandardCharsets.UTF_8, ';', true, this::toMeasures);
	}

	public List<Measure> readRealTimeXmlData() throws OpenDataServiceException {
		return toMeasures(super.downloadXmlRecords(resolveResourceUrl(REAL_TIME_DATASET, "XML")));
	}

	public List<Measure> readAccumulatedCsvData() throws OpenDataServiceException {
		return super.downloadCsvData(resolveResourceUrl(ACCUMULATED_DATASET, "CSV"), StandardCharsets.UTF_8, ';', true, this::toMeasures);
	}

	public List<Measure> readAccumulatedXmlData() throws OpenDataServiceException {
		return toMeasures(super.downloadXmlRecords(resolveResourceUrl(ACCUMULATED_DATASET, "XML")));
	}

	public List<Measure> readHistoricalHourlyData(int year, int month) throws OpenDataServiceException {
		String url;
		ZonedDateTime dateTime;
		String m;
		String y;
		
		dateTime = ZonedDateTime.of(year, month, 1, 0, 0, 0, 0, ZoneId.systemDefault());

		m = dateTime.getMonth().getDisplayName(TextStyle.SHORT, Locale.getDefault()).substring(0, 3);
		
		y = dateTime.format(DateTimeFormatter.ofPattern("yy"));
		
		url = "https://datos.madrid.es/egobfiles/MANUAL/300352/" + m + "_meteo" + y + ".csv";

		return super.downloadCsvData(url, ';', true, this::toMeasures);
	}
	
	public List<Measure> readHistoricalDailyData(int year) throws OpenDataServiceException {
		String url;

		if (year == 2019) {
			url = "https://datos.madrid.es/egobfiles/MANUAL/300351/meteo19.csv";
		} else if (year == 2020) {
			url = "https://datos.madrid.es/egobfiles/MANUAL/300351/meteo20.csv";
		} else if (year == 2021) {
			url = "https://datos.madrid.es/egobfiles/MANUAL/300351/meteo21.csv";
		} else if (year == 2022) {
			url = "https://datos.madrid.es/egobfiles/MANUAL/300351/meteo22.csv";
		} else {
			throw new OpenDataServiceException("Invalid year", null);
		}
		return super.downloadCsvData(url, ';', true, this::toMeasures);
	}
	
	
}
