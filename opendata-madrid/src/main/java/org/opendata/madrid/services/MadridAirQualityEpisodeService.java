package org.opendata.madrid.services;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.opendata.madrid.domain.Episode;
import org.opendata.madrid.exceptions.OpenDataServiceException;
import org.opendata.madrid.helpers.DateTimeHelper;

import lombok.extern.slf4j.Slf4j;

/**
 * Reads the air quality pollution episodes (NO2 and ozone) of Madrid.
 */
@Slf4j
public class MadridAirQualityEpisodeService extends MadridOpenDataService<Episode> {

	private static final String NO2_DATASET = "300403-0-calidad-aire-episodios-no2";
	private static final String OZONE_DATASET = "300402-0-calidad-aire-episodios-ozono";
	private static final String CSV = "CSV";

	/**
	 * Reads the NO2 episodes: CSV in ISO-8859-1, ';' separator, header skipped.
	 * @throws OpenDataServiceException if the download fails
	 */
	public List<Episode> readNo2Episodes() throws OpenDataServiceException {
		String url = resolveResourceUrl(NO2_DATASET, CSV);
		return downloadCsvData(url, StandardCharsets.ISO_8859_1, ';', true, this::toNo2Episodes);
	}

	/**
	 * Reads the ozone episodes: CSV in ISO-8859-1, ';' separator, header skipped.
	 * @throws OpenDataServiceException if the download fails
	 */
	public List<Episode> readOzoneEpisodes() throws OpenDataServiceException {
		String url = resolveResourceUrl(OZONE_DATASET, CSV);
		return downloadCsvData(url, StandardCharsets.ISO_8859_1, ';', true, this::toOzoneEpisodes);
	}

	/**
	 * Fields: start date, start time, end date, end time, episode, scenario, measure,
	 * geographic scope, categories A, B, C, ECO, CERO.
	 */
	List<Episode> toNo2Episodes(String[] line) {
		List<Episode> episodes = new ArrayList<>();
		if (isEmpty(line)) {
			return episodes;
		}
		try {
			if (line.length < 13) {
				throw new IllegalArgumentException("Expected 13 fields but found " + line.length);
			}
			Episode episode = buildEpisode(line);
			episode.setScenario(line[5].trim());
			episode.setMeasure(line[6].trim());
			episode.setGeographicScope(line[7].trim());
			episode.setCategoryA(isMarked(line[8]));
			episode.setCategoryB(isMarked(line[9]));
			episode.setCategoryC(isMarked(line[10]));
			episode.setCategoryEco(isMarked(line[11]));
			episode.setCategoryZero(isMarked(line[12]));
			episodes.add(episode);
		} catch (Exception e) {
			log.error("Invalid NO2 episode line: {}", e.getMessage());
			log.debug("Data: {}", Arrays.toString(line));
		}
		return episodes;
	}

	/**
	 * 8 fields: start date, start time, end date, end time, episode, protocol, scenario, measure.
	 * 7 fields: the same without protocol.
	 */
	List<Episode> toOzoneEpisodes(String[] line) {
		List<Episode> episodes = new ArrayList<>();
		if (isEmpty(line)) {
			return episodes;
		}
		try {
			Episode episode;
			if (line.length >= 8) {
				episode = buildEpisode(line);
				episode.setProtocol(line[5].trim());
				episode.setScenario(line[6].trim());
				episode.setMeasure(line[7].trim());
			} else if (line.length == 7) {
				episode = buildEpisode(line);
				episode.setProtocol("");
				episode.setScenario(line[5].trim());
				episode.setMeasure(line[6].trim());
			} else {
				throw new IllegalArgumentException("Expected 7 or 8 fields but found " + line.length);
			}
			episode.setGeographicScope("");
			episodes.add(episode);
		} catch (Exception e) {
			log.error("Invalid ozone episode line: {}", e.getMessage());
			log.debug("Data: {}", Arrays.toString(line));
		}
		return episodes;
	}

	private Episode buildEpisode(String[] line) {
		Episode episode = new Episode();
		episode.setStart(DateTimeHelper.toZonedDateTime(line[0].trim(), line[1].trim()));
		episode.setEnd(DateTimeHelper.toZonedDateTime(line[2].trim(), line[3].trim()));
		episode.setEpisode(Integer.valueOf(line[4].trim()));
		episode.setProtocol("");
		episode.setGeographicScope("");
		return episode;
	}

	private boolean isMarked(String value) {
		return value != null && "1".equals(value.trim());
	}

	private boolean isEmpty(String[] line) {
		if (line == null) {
			return true;
		}
		for (String field : line) {
			if (field != null && !field.isBlank()) {
				return false;
			}
		}
		return true;
	}
}
