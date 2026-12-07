package org.opendata.madrid.services;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.opendata.madrid.domain.Measure;
import org.opendata.madrid.exceptions.OpenDataServiceException;

public class MadridAirQualityDataService extends MadridOpenDataService<Measure> {

	static final String REAL_TIME_DATASET_ID = "212531-0-calidad-aire-tiempo-real";
	static final String ACCUMULATED_DATASET_ID = "300755-0-calidad-aire-tiempo-real-acumula";

	public List<Measure> readRealTimeCsvData() throws OpenDataServiceException {
		return super.downloadCsvData(resolveResourceUrl(REAL_TIME_DATASET_ID, "CSV"), StandardCharsets.UTF_8, ';', true, this::toMeasures);
	}

	public List<Measure> readRealTimeXmlData() throws OpenDataServiceException {
		return toMeasures(super.downloadXmlRecords(resolveResourceUrl(REAL_TIME_DATASET_ID, "XML")));
	}

	public List<Measure> readAccumulatedCsvData() throws OpenDataServiceException {
		return super.downloadCsvData(resolveResourceUrl(ACCUMULATED_DATASET_ID, "CSV"), StandardCharsets.UTF_8, ';', true, this::toMeasures);
	}

	public List<Measure> readAccumulatedXmlData() throws OpenDataServiceException {
		return toMeasures(super.downloadXmlRecords(resolveResourceUrl(ACCUMULATED_DATASET_ID, "XML")));
	}

	public List<Measure> readHistoricalData(int year) throws OpenDataServiceException {
		String url;

		if (year == 2020) {
			url = "https://datos.madrid.es/egob/catalogo/201200-10306316-calidad-aire-horario.zip";
		} else if (year == 2021) {
			url = "https://datos.madrid.es/egob/catalogo/201200-10306317-calidad-aire-horario.zip";
		} else if (year == 2022) {
			url = "https://datos.madrid.es/egob/catalogo/201200-10306318-calidad-aire-horario.zip";
		} else {
			throw new OpenDataServiceException("Invalid year", null);
		}
		return super.downloadZipData(url, ';', true, this::toMeasures);

	}
	
}
