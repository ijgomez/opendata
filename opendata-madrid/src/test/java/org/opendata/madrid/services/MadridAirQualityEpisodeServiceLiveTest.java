package org.opendata.madrid.services;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.opendata.madrid.domain.Episode;
import org.opendata.madrid.exceptions.OpenDataServiceException;

@Tag("live")
class MadridAirQualityEpisodeServiceLiveTest {

private MadridAirQualityEpisodeService episodeService;

@BeforeEach
void init() {
this.episodeService = new MadridAirQualityEpisodeService();
}

@Test
void testReadNo2Episodes() throws OpenDataServiceException {
List<Episode> results = episodeService.readNo2Episodes();
assertNotNull(results);
assertFalse(results.isEmpty());
}

@Test
void testReadOzoneEpisodes() throws OpenDataServiceException {
List<Episode> results = episodeService.readOzoneEpisodes();
assertNotNull(results);
assertFalse(results.isEmpty());
}
}
