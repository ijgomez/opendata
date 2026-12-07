package org.opendata.madrid.services;

import java.time.Month;
import java.time.Year;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.opendata.madrid.domain.Measure;
import org.opendata.madrid.domain.Station;
import org.opendata.madrid.enums.Magnitude;
import org.opendata.madrid.enums.MeasureStatus;
import org.opendata.madrid.enums.MeasureType;
import org.opendata.madrid.enums.Region;
import org.opendata.madrid.enums.Technique;
import org.opendata.madrid.enums.Town;
import org.opendata.madrid.helpers.DateTimeHelper;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class MadridOpenDataService<E> extends OpenDataService<E> { 

	protected List<Measure> toMeasures(List<String[]> records) {
		List<Measure> measures = new ArrayList<>();
		for (String[] record : records) {
			measures.addAll(this.toMeasures(record));
		}
		return measures;
	}

	protected List<Measure> toMeasures(String[] line) {
		List<Measure> measures = new ArrayList<>();
		
		try {
			Station station = this.buildStation(line[0], line[1], line[2]);

			// line[4] -> punto de muestreo

			if (line.length == (8 + 24 * 2)) {
				// Horaria
				for (int i = 8; i < line.length; i+=2) {
					this.buildMeasure(station, MeasureType.HOURLY, DateTimeHelper.toZonedDateTime(line[5], line[6], line[7], String.valueOf((((i - 8)/2) + 1))), line[i], line[i + 1], Magnitude.getByCode(Integer.parseInt(line[3])), measures);
				}
			} else {
				// Diaria
				for (int i = 7; i < line.length; i+=2) {
					int days = Month.of(Integer.valueOf(line[6])).length(Year.of(Integer.valueOf(line[5])).isLeap());
					if ((((i - 7)/2) + 1) <= days) {
						this.buildMeasure(station, MeasureType.DAILY, DateTimeHelper.toZonedDateTime(line[5], line[6], String.valueOf((((i - 7)/2) + 1))), line[i], line[i + 1], Magnitude.getByCode(Integer.parseInt(line[3])), measures);
					}
				}
			}
			return measures;
		} catch (Exception e) {
			log.error("Invalid CSV Data: {}", e.getMessage());
			log.debug("Data: " + Arrays.toString(line));
		}
		return measures;
	}
	
	protected Station buildStation(String provincia, String municipio, String code) {
		Station station;

		station = new Station();
		station.setRegion(Region.getByCode(Integer.parseInt(provincia)));
		station.setTown(Town.getByCode(Integer.parseInt(municipio)));
		station.setCode(code);

		return station;
	}
	
	protected void buildMeasure(Station station, MeasureType type, ZonedDateTime dateTime, String value, String valid, List<Measure> measures) {
		this.buildMeasure(station, type, dateTime, value, valid, null, null, measures);
	}
	
	protected void buildMeasure(Station station, MeasureType type, ZonedDateTime dateTime, String value, String valid, Magnitude magnitude, List<Measure> measures) {
		this.buildMeasure(station, type, dateTime, value, valid, magnitude, null, measures);
	}

	protected void buildMeasure(Station station, MeasureType type, ZonedDateTime dateTime, String value, String valid, Magnitude magnitude, Technique technique, List<Measure> measures) {
		Measure measure;

		if (value != null && valid != null) {
			measure = new Measure();
			measure.setStation(station);
			measure.setType(type);
			measure.setDateTime(dateTime);
			measure.setValue(Double.valueOf(value));
			measure.setMagnitude(magnitude);
			measure.setTechnique(technique);
			measure.setStatus("V".equals(valid) ? MeasureStatus.V : MeasureStatus.N);
			
			measures.add(measure);
		}
	}
}
