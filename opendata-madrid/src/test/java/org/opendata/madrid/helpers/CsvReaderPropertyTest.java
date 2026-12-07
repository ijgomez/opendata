package org.opendata.madrid.helpers;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.List;

import com.opencsv.CSVWriter;

import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;

/**
 * Feature: update-dependencies, Property 14: CsvReader devuelve lo mismo que opencsv.
 *
 * <p>Los registros se escriben con {@link CSVWriter} de opencsv y se leen con {@link CsvReader}.
 * El generador evita registros con un unico campo vacio en modo sin comillas forzadas, porque
 * opencsv los escribe como una linea vacia (que es ambigua por definicion; ver prueba de ejemplo
 * de linea vacia). Los campos son nunca nulos.
 *
 * <p><b>Validates: Requirements 17.1, 17.2, 17.3, 17.4, 17.8</b>
 */
class CsvReaderPropertyTest {

	private static final String ALPHABET = "abcXYZ019 \t;,\"\r\n\u00e1\u00e9\u00ed\u00f3\u00fa\u00f1\u00d1";

	@Provide
	Arbitrary<String> fields() {
		return Arbitraries.strings().withChars(ALPHABET.toCharArray()).ofMaxLength(8);
	}

	@Provide
	Arbitrary<List<String[]>> records() {
		Arbitrary<String[]> record = fields().list().ofMinSize(1).ofMaxSize(5)
				.map(l -> l.toArray(new String[0]));
		return record.list().ofMinSize(1).ofMaxSize(6);
	}

	@Property(tries = 100)
	void matchesOpencsv(@ForAll("records") List<String[]> records, @ForAll boolean quoteAll,
			@ForAll boolean semicolon, @ForAll boolean crlf) throws IOException {
		char separator = semicolon ? ';' : ',';
		String lineEnd = crlf ? "\r\n" : "\n";

		List<String[]> expected = new ArrayList<>();
		for (String[] record : records) {
			if (!quoteAll && record.length == 1 && record[0].isEmpty()) {
				continue;
			}
			expected.add(record);
		}

		StringWriter out = new StringWriter();
		try (CSVWriter writer = new CSVWriter(out, separator, CSVWriter.DEFAULT_QUOTE_CHARACTER,
				CSVWriter.DEFAULT_ESCAPE_CHARACTER, lineEnd)) {
			for (String[] record : expected) {
				writer.writeNext(record, quoteAll);
			}
		}

		try (CsvReader reader = new CsvReader(new StringReader(out.toString()), separator)) {
			for (String[] record : expected) {
				assertArrayEquals(record, reader.readNext());
			}
			assertNull(reader.readNext());
		}
	}
}
