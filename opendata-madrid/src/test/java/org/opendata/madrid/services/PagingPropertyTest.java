package org.opendata.madrid.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.opendata.madrid.exceptions.OpenDataServiceException;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.Assume;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;

/**
 * Property tests of the pagination of {@link OpenDataService} against a local HTTP server.
 *
 * <p>Feature: update-dependencies, Property 18: Las páginas concatenadas equivalen a la respuesta completa.
 *
 * <p><b>Validates: Requirements 20.1, 20.2, 20.3, 20.4</b>
 */
class PagingPropertyTest {

	private static final int CSV_FIELDS = 56;
	private static final int XML_FIELDS = 56;

	/** A data set: records of values, plus the page size to serve it with. */
	record Paged(List<String[]> csvRecords, List<String[]> xmlRecords, int pageSize, int delta) {
	}

	@Provide
	Arbitrary<Paged> paged() {
		Arbitrary<String> value = Arbitraries.strings().alpha().numeric().ofMinLength(1).ofMaxLength(8);
		return Arbitraries.integers().between(2, 25).flatMap(n -> {
			Arbitrary<List<String[]>> csv = value.array(String[].class).ofSize(CSV_FIELDS).list().ofSize(n);
			Arbitrary<List<String[]>> xml = value.array(String[].class).ofSize(XML_FIELDS).list().ofSize(n);
			Arbitrary<Integer> pageSize = Arbitraries.integers().between(1, n);
			// Total error: from -(n-1) to -1 or from 1 to 5 (never 0).
			Arbitrary<Integer> delta = Arbitraries.integers().between(-(n - 1), 5).filter(d -> d != 0);
			return net.jqwik.api.Combinators.combine(csv, xml, pageSize, delta).as(Paged::new);
		});
	}

	@Property(tries = 100)
	void pagesEqualSingleResponse(@ForAll("paged") Paged data) throws Exception {
		// Single response without paging headers (one request).
		List<String[]> csvFull = runCsv(data, data.pageSize(), false, 0, true);
		List<String[]> csvPaged = runCsv(data, data.pageSize(), true, 0, false);
		assertSame(csvFull, csvPaged);
		assertSame(data.csvRecords(), csvPaged);

		List<String[]> xmlFull = runXml(data, data.pageSize(), false, 0, true);
		List<String[]> xmlPaged = runXml(data, data.pageSize(), true, 0, false);
		assertSame(xmlFull, xmlPaged);
		assertSame(data.xmlRecords(), xmlPaged);
	}

	@Property(tries = 100)
	void incompleteThrows(@ForAll("paged") Paged data) throws Exception {
		// downloadPaged stops once the accumulated count reaches totalRecords, so a smaller
		// total that falls exactly on a page boundary is not an error.
		Assume.that(data.delta() > 0 || (data.csvRecords().size() + data.delta()) % data.pageSize() != 0);
		assertThrows(OpenDataServiceException.class, () -> runCsv(data, data.pageSize(), true, data.delta(), false));
		assertThrows(OpenDataServiceException.class, () -> runXml(data, data.pageSize(), true, data.delta(), false));
	}

	private static void assertSame(List<String[]> expected, List<String[]> actual) {
		assertEquals(expected.size(), actual.size());
		for (int i = 0; i < expected.size(); i++) {
			assertEquals(Arrays.asList(expected.get(i)), Arrays.asList(actual.get(i)), "record " + i);
		}
	}

	private List<String[]> runCsv(Paged data, int pageSize, boolean paging, int delta, boolean single) throws Exception {
		return run(data.csvRecords(), pageSize, paging, delta, single, true);
	}

	private List<String[]> runXml(Paged data, int pageSize, boolean paging, int delta, boolean single) throws Exception {
		return run(data.xmlRecords(), pageSize, paging, delta, single, false);
	}

	private List<String[]> run(List<String[]> records, int pageSize, boolean paging, int delta, boolean single,
			boolean csv) throws Exception {
		int total = records.size() + delta;
		int size = single ? records.size() : pageSize;
		HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext("/data", ex -> serve(ex, records, size, paging, total, csv));
		server.start();
		try {
			String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/data";
			OpenDataService<String[]> service = new OpenDataService<>();
			if (csv) {
				return service.downloadCsvData(url, ';', true, line -> Collections.singletonList(line));
			}
			return service.downloadXmlRecords(url);
		} finally {
			server.stop(0);
		}
	}

	private static void serve(HttpExchange ex, List<String[]> records, int pageSize, boolean paging, int total,
			boolean csv) throws IOException {
		int page = 1;
		String q = ex.getRequestURI().getRawQuery();
		if (q != null) {
			for (String p : q.split("&")) {
				if (p.startsWith("page=")) {
					page = Integer.parseInt(p.substring(5));
				}
			}
		}
		int from = Math.min((page - 1) * pageSize, records.size());
		int to = Math.min(from + pageSize, records.size());
		List<String[]> slice = records.subList(from, to);
		String body = csv ? csvBody(slice) : xmlBody(slice);
		byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
		ex.getResponseHeaders().add("Content-Type", (csv ? "text/csv" : "text/xml") + "; charset=UTF-8");
		if (paging) {
			ex.getResponseHeaders().add("page", String.valueOf(page));
			ex.getResponseHeaders().add("pageRecords", String.valueOf(slice.size()));
			ex.getResponseHeaders().add("totalRecords", String.valueOf(total));
		}
		ex.sendResponseHeaders(200, bytes.length);
		try (OutputStream out = ex.getResponseBody()) {
			out.write(bytes);
		}
	}

	private static String csvBody(List<String[]> rows) {
		List<String> header = new ArrayList<>();
		for (int i = 0; i < CSV_FIELDS; i++) {
			header.add("C" + i);
		}
		StringBuilder sb = new StringBuilder(String.join(";", header)).append("\n");
		for (String[] r : rows) {
			sb.append(String.join(";", r)).append("\n");
		}
		return sb.toString();
	}

	private static String xmlTag(int i) {
		String[] head = { "provincia", "municipio", "estacion", "magnitud", "punto_muestreo", "ano", "mes", "dia" };
		if (i < head.length) {
			return head[i];
		}
		int h = (i - 8) / 2 + 1;
		return String.format("%s%02d", (i - 8) % 2 == 0 ? "h" : "v", h);
	}

	private static String xmlBody(List<String[]> rows) {
		StringBuilder sb = new StringBuilder("<response><records>");
		for (String[] r : rows) {
			sb.append("<record>");
			for (int i = 0; i < r.length; i++) {
				String tag = xmlTag(i);
				sb.append("<").append(tag).append(">").append(r[i]).append("</").append(tag).append(">");
			}
			sb.append("</record>");
		}
		return sb.append("</records></response>").toString();
	}
}
