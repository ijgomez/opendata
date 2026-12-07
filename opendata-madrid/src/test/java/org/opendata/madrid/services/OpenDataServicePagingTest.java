package org.opendata.madrid.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.IntFunction;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.opendata.madrid.exceptions.OpenDataServiceException;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

/**
 * Tests of the pagination of {@link OpenDataService} against a local HTTP server.
 */
class OpenDataServicePagingTest {

	private static final String CSV_HEADER = "PROVINCIA;MUNICIPIO;ESTACION";

	private HttpServer server;
	private String base;
	private List<String> requests;
	private OpenDataService<String[]> service;

	@BeforeEach
	void setUp() throws IOException {
		requests = Collections.synchronizedList(new ArrayList<>());
		server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		base = "http://127.0.0.1:" + server.getAddress().getPort();
		service = new OpenDataService<>();

		// 3 pages of 2 records. Page 2 holds a quoted field with a line break (4 lines for 2 records).
		context("/ok", 3, 6, p -> 2);
		// Total 5 but the pages add up to 6.
		context("/diff", 3, 5, p -> 2);
		// Page 2 is empty before reaching the total.
		context("/empty", 3, 6, p -> p == 2 ? 0 : 2);
		// Never reaches the total: 1 record per page.
		context("/many", 5000, 5000, p -> 1);
		server.createContext("/nototal", ex -> {
			requests.add(ex.getRequestURI().toString());
			respond(ex, csvBody(1, 2, false), "text/csv", null, null, null);
		});
		server.createContext("/nototalxml", ex -> {
			requests.add(ex.getRequestURI().toString());
			respond(ex, xmlBody(1, 2), "text/xml", null, null, null);
		});
		server.start();
	}

	@AfterEach
	void tearDown() {
		server.stop(0);
	}

	/** Registers /name.csv and /name.xml with the given paging behaviour. */
	private void context(String name, int pages, int total, IntFunction<Integer> pageRecords) {
		for (String ext : new String[] { "csv", "xml" }) {
			server.createContext(name + "." + ext, ex -> {
				requests.add(ex.getRequestURI().toString());
				int page = page(ex);
				int n = pageRecords.apply(page);
				boolean csv = ext.equals("csv");
				String body = csv ? csvBody(page, n, page == 2) : xmlBody(page, n);
				respond(ex, body, csv ? "text/csv" : "text/xml", page, n, total);
			});
		}
	}

	private static int page(HttpExchange ex) {
		String q = ex.getRequestURI().getRawQuery();
		if (q != null) {
			for (String p : q.split("&")) {
				if (p.startsWith("page=")) {
					return Integer.parseInt(p.substring(5));
				}
			}
		}
		return 1;
	}

	/** Record ids are page * 100 + index. */
	private static String csvBody(int page, int n, boolean multiline) {
		StringBuilder sb = new StringBuilder(CSV_HEADER).append("\n");
		for (int i = 1; i <= n; i++) {
			String first = multiline && i == 1 ? "\"line1\nline2\"" : "28";
			sb.append(first).append(";079;").append(page * 100 + i).append("\n");
		}
		return sb.toString();
	}

	private static String xmlBody(int page, int n) {
		StringBuilder sb = new StringBuilder("<response><page>").append(page).append("</page><records>");
		for (int i = 1; i <= n; i++) {
			sb.append("<record><provincia>28</provincia><municipio>079</municipio><estacion>")
					.append(page * 100 + i).append("</estacion></record>");
		}
		return sb.append("</records></response>").toString();
	}

	private static void respond(HttpExchange ex, String body, String type, Integer page, Integer pageRecords, Integer total)
			throws IOException {
		byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
		ex.getResponseHeaders().add("Content-Type", type + "; charset=UTF-8");
		if (page != null) {
			ex.getResponseHeaders().add("page", String.valueOf(page));
		}
		if (pageRecords != null) {
			ex.getResponseHeaders().add("pageRecords", String.valueOf(pageRecords));
		}
		if (total != null) {
			ex.getResponseHeaders().add("totalRecords", String.valueOf(total));
		}
		ex.sendResponseHeaders(200, bytes.length);
		try (OutputStream out = ex.getResponseBody()) {
			out.write(bytes);
		}
	}

	private List<String[]> csv(String path) throws OpenDataServiceException {
		return service.downloadCsvData(base + path, ';', true, line -> Collections.singletonList(line));
	}

	private static List<String> ids(List<String[]> rows) {
		List<String> ids = new ArrayList<>();
		for (String[] r : rows) {
			ids.add(r[2]);
		}
		return ids;
	}

	@Test
	void csvPagesAreConcatenatedInOrderSkippingEveryHeader() throws OpenDataServiceException {
		List<String[]> rows = csv("/ok.csv?x=1");
		assertEquals(List.of("101", "102", "201", "202", "301", "302"), ids(rows));
		assertEquals("line1\nline2", rows.get(2)[0]);
		assertEquals(3, requests.size());
		assertTrue(requests.get(0).equals("/ok.csv?x=1"));
		assertEquals("/ok.csv?x=1&page=2", requests.get(1));
		assertEquals("/ok.csv?x=1&page=3", requests.get(2));
	}

	@Test
	void xmlPagesAreConcatenatedInOrder() throws OpenDataServiceException {
		List<String[]> rows = service.downloadXmlRecords(base + "/ok.xml");
		assertEquals(List.of("101", "102", "201", "202", "301", "302"), ids(rows));
		assertEquals(3, requests.size());
	}

	@Test
	void withoutTotalRecordsOnlyOneRequestIsMade() throws OpenDataServiceException {
		List<String[]> rows = csv("/nototal");
		assertEquals(List.of("101", "102"), ids(rows));
		assertEquals(1, requests.size());

		requests.clear();
		rows = service.downloadXmlRecords(base + "/nototalxml");
		assertNotNull(rows);
		assertEquals(2, rows.size());
		assertEquals(1, requests.size());
	}

	@Test
	void earlyEmptyPageThrows() {
		assertThrows(OpenDataServiceException.class, () -> csv("/empty.csv"));
		assertThrows(OpenDataServiceException.class, () -> service.downloadXmlRecords(base + "/empty.xml"));
	}

	@Test
	void sumDifferentFromTotalThrows() {
		assertThrows(OpenDataServiceException.class, () -> csv("/diff.csv"));
		assertThrows(OpenDataServiceException.class, () -> service.downloadXmlRecords(base + "/diff.xml"));
	}

	@Test
	void moreThan1000PagesThrows() {
		assertThrows(OpenDataServiceException.class, () -> csv("/many.csv"));
		assertTrue(requests.size() <= 1001, "Requests: " + requests.size());
	}

	@Test
	@Tag("live")
	void liveAccumulatedAirQualityReadsAllRecords() throws Exception {
		MadridAirQualityDataService airQuality = new MadridAirQualityDataService();
		String url = airQuality.resolveResourceUrl(MadridAirQualityDataService.ACCUMULATED_DATASET_ID, "CSV");

		long total;
		HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
		try {
			assertEquals(200, conn.getResponseCode());
			String header = conn.getHeaderField("totalRecords");
			assertNotNull(header, "The live resource has no totalRecords header");
			total = Long.parseLong(header.trim());
		} finally {
			conn.disconnect();
		}

		List<String[]> rows = service.downloadCsvData(url, StandardCharsets.UTF_8, ';', true,
				line -> Collections.singletonList(line));
		// One entry per CSV row (a Transform is called once per row).
		assertEquals(total, rows.size());
		assertTrue(!airQuality.readAccumulatedCsvData().isEmpty());
	}
}
