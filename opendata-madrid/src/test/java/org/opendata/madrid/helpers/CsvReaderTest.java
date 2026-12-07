package org.opendata.madrid.helpers;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.io.StringReader;

import org.junit.jupiter.api.Test;

class CsvReaderTest {

	private CsvReader reader(String text, char sep) {
		return new CsvReader(new StringReader(text), sep);
	}

	@Test
	void readsSeparatorsAndTerminators() throws IOException {
		try (CsvReader r = reader("a;b;c\r\nd;e\nf;;g\rh", ';')) {
			assertArrayEquals(new String[] { "a", "b", "c" }, r.readNext());
			assertArrayEquals(new String[] { "d", "e" }, r.readNext());
			assertArrayEquals(new String[] { "f", "", "g" }, r.readNext());
			assertArrayEquals(new String[] { "h" }, r.readNext());
			assertNull(r.readNext());
		}
	}

	@Test
	void configurableSeparator() throws IOException {
		try (CsvReader r = reader("a,b;c\n", ',')) {
			assertArrayEquals(new String[] { "a", "b;c" }, r.readNext());
			assertNull(r.readNext());
		}
	}

	@Test
	void quotedFields() throws IOException {
		try (CsvReader r = reader("\"a;b\",\"line1\r\nline2\",\"say \"\"hi\"\"\",\"x\"y,\n", ',')) {
			assertArrayEquals(new String[] { "a;b", "line1\r\nline2", "say \"hi\"", "xy", "" }, r.readNext());
			assertNull(r.readNext());
		}
	}

	@Test
	void quoteInsideUnquotedFieldIsLiteral() throws IOException {
		try (CsvReader r = reader("ab\"c;d", ';')) {
			assertArrayEquals(new String[] { "ab\"c", "d" }, r.readNext());
		}
	}

	@Test
	void leadingBomIgnored() throws IOException {
		try (CsvReader r = reader("\uFEFFa;b\n", ';')) {
			assertArrayEquals(new String[] { "a", "b" }, r.readNext());
		}
	}

	@Test
	void emptyLineIsOneEmptyField() throws IOException {
		try (CsvReader r = reader("a\n\nb\n", ';')) {
			assertArrayEquals(new String[] { "a" }, r.readNext());
			assertArrayEquals(new String[] { "" }, r.readNext());
			assertArrayEquals(new String[] { "b" }, r.readNext());
			assertNull(r.readNext());
		}
	}

	@Test
	void unclosedQuoteThrows() throws IOException {
		try (CsvReader r = reader("a;\"abc\n", ';')) {
			assertThrows(IOException.class, r::readNext);
		}
	}
}
