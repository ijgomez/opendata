package org.opendata.madrid.services;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.opendata.madrid.domain.Episode;

import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.Combinators;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;

class EpisodePropertyTest {

	private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
	private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("H:mm");

	private final MadridAirQualityEpisodeService service = new MadridAirQualityEpisodeService();

	@Provide
	Arbitrary<LocalDateTime> dateTimes() {
		return Combinators.combine(
				Arbitraries.integers().between(2018, 2030),
				Arbitraries.integers().between(1, 12),
				Arbitraries.integers().between(1, 28),
				Arbitraries.integers().between(0, 23),
				Arbitraries.integers().between(0, 59))
				.as(LocalDateTime::of);
	}

	@Provide
	Arbitrary<String> texts() {
		Arbitrary<String> inner = Arbitraries.strings()
				.withChars("abcXYZ019 ;\"\u00e1\u00e9\u00ed\u00f3\u00fa\u00f1\u00d1\u00c1\u00fc")
				.ofMinLength(1).ofMaxLength(12);
		return inner.map(String::trim).filter(s -> !s.isEmpty());
	}

	@Provide
	Arbitrary<String> scenarios() {
		return Arbitraries.of("1", "2", "3", "4", "ALERTA");
	}

	/**
	 * Feature: update-dependencies, Property 7: Ida y vuelta de episodios de NO2.
	 *
	 * <p><b>Validates: Requirements 10.1, 10.2, 10.4, 10.5, 10.6, 10.7</b></p>
	 */
	@Property(tries = 100)
	void no2RoundTrip(
			@ForAll("dateTimes") LocalDateTime start,
			@ForAll("dateTimes") LocalDateTime end,
			@ForAll("scenarios") String scenario,
			@ForAll("texts") String measure,
			@ForAll("texts") String scope,
			@ForAll boolean a,
			@ForAll boolean b,
			@ForAll boolean c,
			@ForAll boolean eco,
			@ForAll boolean zero,
			@ForAll("episodeNumbers") int number) throws IOException {
		Episode expected = new Episode();
		expected.setStart(start.atZone(MADRID));
		expected.setEnd(end.atZone(MADRID));
		expected.setEpisode(number);
		expected.setProtocol("");
		expected.setScenario(scenario);
		expected.setMeasure(measure);
		expected.setGeographicScope(scope);
		expected.setCategoryA(a);
		expected.setCategoryB(b);
		expected.setCategoryC(c);
		expected.setCategoryEco(eco);
		expected.setCategoryZero(zero);

		String[] fields = {
				DATE.format(start), TIME.format(start), DATE.format(end), TIME.format(end),
				String.valueOf(number), scenario, measure, scope,
				a ? "1" : "", b ? "1" : "", c ? "1" : "", eco ? "1" : "", zero ? "1" : "" };
		byte[] data = (toCsvLine(fields) + "\n").getBytes(StandardCharsets.ISO_8859_1);

		List<Episode> actual = service.readCsv(new ByteArrayInputStream(data), StandardCharsets.ISO_8859_1, ';', false,
				service::toNo2Episodes);

		assertEquals(List.of(expected), actual);
	}

	@Provide
	Arbitrary<String> ozoneScenarios() {
		return Arbitraries.of("INFORMACI\u00d3N A LA POBLACI\u00d3N", "ALERTA");
	}

	/**
	 * Feature: update-dependencies, Property 8: Ida y vuelta de episodios de ozono.
	 *
	 * <p><b>Validates: Requirements 11.1, 11.2, 11.4, 11.5, 11.6, 11.7</b></p>
	 */
	@Property(tries = 100)
	void ozoneRoundTrip(
			@ForAll("dateTimes") LocalDateTime start,
			@ForAll("dateTimes") LocalDateTime end,
			@ForAll("ozoneScenarios") String scenario,
			@ForAll("texts") String measure,
			@ForAll("texts") String protocol,
			@ForAll boolean withProtocol,
			@ForAll("episodeNumbers") int number) throws IOException {
		Episode expected = new Episode();
		expected.setStart(start.atZone(MADRID));
		expected.setEnd(end.atZone(MADRID));
		expected.setEpisode(number);
		expected.setProtocol(withProtocol ? protocol : "");
		expected.setScenario(scenario);
		expected.setMeasure(measure);
		expected.setGeographicScope("");
		expected.setCategoryA(false);
		expected.setCategoryB(false);
		expected.setCategoryC(false);
		expected.setCategoryEco(false);
		expected.setCategoryZero(false);

		String[] fields = withProtocol
				? new String[] { DATE.format(start), TIME.format(start), DATE.format(end), TIME.format(end),
						String.valueOf(number), protocol, scenario, measure }
				: new String[] { DATE.format(start), TIME.format(start), DATE.format(end), TIME.format(end),
						String.valueOf(number), scenario, measure };
		byte[] data = (toCsvLine(fields) + "\n").getBytes(StandardCharsets.ISO_8859_1);

		List<Episode> actual = service.readCsv(new ByteArrayInputStream(data), StandardCharsets.ISO_8859_1, ';', false,
				service::toOzoneEpisodes);

		assertEquals(List.of(expected), actual);
	}

	/** Line kinds: 0 valid, 1 too few fields, 2 non-integer episode, 3 bad date, 4 empty line. */
	@Provide
	Arbitrary<List<Integer>> lineKinds() {
		return Arbitraries.integers().between(0, 4).list().ofMinSize(1).ofMaxSize(20);
	}

	/**
	 * Feature: update-dependencies, Property 9: Las líneas de episodio inválidas se omiten sin afectar a las válidas.
	 *
	 * <p><b>Validates: Requirements 10.8, 11.8</b></p>
	 */
	@Property(tries = 100)
	void invalidLinesSkipped(
			@ForAll("lineKinds") List<Integer> kinds,
			@ForAll("dateTimes") LocalDateTime start,
			@ForAll("dateTimes") LocalDateTime end,
			@ForAll("ozoneScenarios") String scenario,
			@ForAll boolean no2,
			@ForAll("episodeNumbers") int tooFew) throws IOException {
		StringBuilder sb = new StringBuilder();
		List<Integer> expectedNumbers = new java.util.ArrayList<>();
		for (int i = 0; i < kinds.size(); i++) {
			int kind = kinds.get(i);
			if (kind == 4) {
				sb.append("\n");
				continue;
			}
			String[] fields = no2
					? new String[] { DATE.format(start), TIME.format(start), DATE.format(end), TIME.format(end),
							String.valueOf(i), scenario, "measure", "scope", "1", "", "", "", "" }
					: new String[] { DATE.format(start), TIME.format(start), DATE.format(end), TIME.format(end),
							String.valueOf(i), "protocol", scenario, "measure" };
			switch (kind) {
			case 0 -> expectedNumbers.add(i);
			case 1 -> {
				int max = no2 ? 12 : 6;
				fields = java.util.Arrays.copyOf(fields, 1 + tooFew % max);
			}
			case 2 -> fields[4] = "abc";
			case 3 -> fields[0] = "xx/yy/zzzz";
			default -> throw new IllegalStateException();
			}
			sb.append(toCsvLine(fields)).append("\n");
		}
		byte[] data = sb.toString().getBytes(StandardCharsets.ISO_8859_1);

		List<Episode> actual = service.readCsv(new ByteArrayInputStream(data), StandardCharsets.ISO_8859_1, ';', false,
				no2 ? service::toNo2Episodes : service::toOzoneEpisodes);

		assertEquals(expectedNumbers, actual.stream().map(Episode::getEpisode).toList());
		for (Episode episode : actual) {
			assertEquals(start.atZone(MADRID), episode.getStart());
			assertEquals(end.atZone(MADRID), episode.getEnd());
			assertEquals(scenario, no2 ? episode.getScenario() : episode.getScenario());
		}
	}

	@Provide
	Arbitrary<Integer> episodeNumbers() {
		return Arbitraries.integers().between(0, 999);
	}

	private static String toCsvLine(String[] fields) {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < fields.length; i++) {
			if (i > 0) {
				sb.append(';');
			}
			sb.append('"').append(fields[i].replace("\"", "\"\"")).append('"');
		}
		return sb.toString();
	}
}
