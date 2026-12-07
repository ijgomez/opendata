package org.opendata.madrid.helpers;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;

class CsvReadingPropertyTest {

	private static final char SEPARATOR = ';';
	private static final byte[] BOM = { (byte) 0xEF, (byte) 0xBB, (byte) 0xBF };

	@Provide
	Arbitrary<List<List<String>>> rows() {
		Arbitrary<String> field = Arbitraries.strings()
				.withChars("abcXYZ019 ;\"\n,\u00e1\u00f1")
				.ofMaxLength(8);
		Arbitrary<List<String>> row = field.list().ofMinSize(1).ofMaxSize(5);
		return row.list().ofMaxSize(6);
	}

	/**
	 * Feature: update-dependencies, Property 5: El BOM UTF-8 no cambia el resultado de la lectura de CSV.
	 *
	 * <p><b>Validates: Requirements 12.9, 17.5</b></p>
	 */
	@Property(tries = 100)
	void bomInvariance(@ForAll("rows") List<List<String>> rows) throws IOException {
		byte[] plain = toCsv(rows).getBytes(StandardCharsets.UTF_8);
		byte[] withBom = new byte[BOM.length + plain.length];
		System.arraycopy(BOM, 0, withBom, 0, BOM.length);
		System.arraycopy(plain, 0, withBom, BOM.length, plain.length);

		List<List<String>> expected = read(plain);
		List<List<String>> actual = read(withBom);

		assertEquals(expected, actual);
		assertEquals(rows, expected);
	}

	private static String toCsv(List<List<String>> rows) {
		StringBuilder sb = new StringBuilder();
		for (List<String> row : rows) {
			for (int i = 0; i < row.size(); i++) {
				if (i > 0) {
					sb.append(SEPARATOR);
				}
				sb.append('"').append(row.get(i).replace("\"", "\"\"")).append('"');
			}
			sb.append('\n');
		}
		return sb.toString();
	}

	private static List<List<String>> read(byte[] data) throws IOException {
		List<List<String>> result = new ArrayList<>();
		try (CsvReader reader = new CsvReader(
				new InputStreamReader(new ByteArrayInputStream(data), StandardCharsets.UTF_8), SEPARATOR)) {
			String[] line;
			while ((line = reader.readNext()) != null) {
				result.add(Arrays.asList(line));
			}
		}
		return result;
	}
}
