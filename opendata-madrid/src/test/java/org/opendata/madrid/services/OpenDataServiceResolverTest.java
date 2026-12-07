package org.opendata.madrid.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.opendata.madrid.exceptions.OpenDataServiceException;

import com.sun.net.httpserver.HttpServer;

/**
 * Tests of the CKAN resource URL resolver. The offline tests use a local HTTP server that replays
 * the fixtures package-show-*.json (trimmed real responses of the portal).
 */
class OpenDataServiceResolverTest {

	private static final Path RESOURCES = Paths.get("src", "test", "resources");

	private HttpServer server;
	private final AtomicInteger requests = new AtomicInteger();
	private final List<String> queries = new CopyOnWriteArrayList<>();
	private volatile int status = 200;
	private volatile String body = "";
	private OpenDataService<Object> service;

	@BeforeEach
	void setUp() throws IOException {
		server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
		server.createContext("/package_show", exchange -> {
			requests.incrementAndGet();
			queries.add(exchange.getRequestURI().getRawQuery());
			byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
			exchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
			exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
			if (bytes.length > 0) {
				try (OutputStream out = exchange.getResponseBody()) {
					out.write(bytes);
				}
			}
			exchange.close();
		});
		server.start();
		service = new OpenDataService<>();
		service.ckanPackageShowUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/package_show";
	}

	@AfterEach
	void tearDown() {
		server.stop(0);
	}

	private static String fixture(String name) throws IOException {
		return Files.readString(RESOURCES.resolve(name), StandardCharsets.UTF_8);
	}

	@Test
	void resolvesCsvAndXmlIgnoringOtherFormats() throws Exception {
		body = fixture("package-show-212531.json");
		assertEquals("https://ciudadesabiertas.madrid.es/dynamicAPI/API/query/calair_tiemporeal.csv?pageSize=5000",
				service.resolveResourceUrl("212531-0-calidad-aire-tiempo-real", "CSV"));
		assertEquals("https://ciudadesabiertas.madrid.es/dynamicAPI/API/query/calair_tiemporeal.xml?pageSize=5000",
				service.resolveResourceUrl("212531-0-calidad-aire-tiempo-real", "XML"));
		assertEquals("id=212531-0-calidad-aire-tiempo-real", queries.get(0));
	}

	@Test
	void formatIsCaseInsensitive() throws Exception {
		body = fixture("package-show-212531.json");
		assertTrue(service.resolveResourceUrl("212531-0-calidad-aire-tiempo-real", "csv").endsWith("calair_tiemporeal.csv?pageSize=5000"));
	}

	@Test
	void resolvesCsvWhenOtherFormatsComeFirst() throws Exception {
		body = fixture("package-show-300403.json");
		assertTrue(service.resolveResourceUrl("300403-0-calidad-aire-episodios-no2", "CSV").endsWith("JUEGO_DATOS_activacion_protocolo_NO2.csv"));
		body = fixture("package-show-300430.json");
		assertTrue(service.resolveResourceUrl("300430-0-consumo-energia-edificios", "CSV").endsWith("datos-abiertos_consumo-energia-edificios.csv"));
	}

	@Test
	void apiPdfAndJsonAreNotReturnedAsCsvOrXml() throws Exception {
		body = """
				{"success":true,"result":{"resources":[
				{"format":"API","url":"http://x/api"},
				{"format":"PDF","url":"http://x/doc.pdf"},
				{"format":"JSON","url":"http://x/data.json"},
				{"format":"XML","url":"http://x/data.xml"},
				{"format":"CSV","url":"http://x/data.csv"}]}}
				""";
		assertEquals("http://x/data.csv", service.resolveResourceUrl("ds", "CSV"));
		assertEquals("http://x/data.xml", service.resolveResourceUrl("ds", "XML"));
	}

	@Test
	void doesNotResolveApiPdfOrJsonOnlyDatasetAsCsv() throws Exception {
		body = """
				{"success":true,"result":{"resources":[
				{"format":"API","url":"http://x/api"},
				{"format":"PDF","url":"http://x/doc.pdf"},
				{"format":"JSON","url":"http://x/data.json"}]}}
				""";
		assertThrows(OpenDataServiceException.class, () -> service.resolveResourceUrl("ds", "CSV"));
		assertThrows(OpenDataServiceException.class, () -> service.resolveResourceUrl("ds", "XML"));
	}

	@Test
	void cachesResolvedUrlWithASingleRequest() throws Exception {
		body = fixture("package-show-212531.json");
		String first = service.resolveResourceUrl("212531-0-calidad-aire-tiempo-real", "CSV");
		String second = service.resolveResourceUrl("212531-0-calidad-aire-tiempo-real", "CSV");
		assertEquals(first, second);
		assertEquals(1, requests.get());
	}

	@Test
	void failsOnServerError() {
		status = 500;
		body = "";
		OpenDataServiceException e = assertThrows(OpenDataServiceException.class, () -> service.resolveResourceUrl("ds", "CSV"));
		assertTrue(e.getMessage().contains("500"), e.getMessage());
	}

	@Test
	void failsOnMalformedJson() {
		body = "{\"success\": tru";
		assertThrows(OpenDataServiceException.class, () -> service.resolveResourceUrl("ds", "CSV"));
	}

	@Test
	void failsWhenSuccessIsFalse() throws Exception {
		body = "{\"success\":false,\"error\":{\"message\":\"Not found\"}}";
		assertThrows(OpenDataServiceException.class, () -> service.resolveResourceUrl("ds", "CSV"));
	}

	@Test
	void failsWhenFormatDoesNotExist() throws Exception {
		body = fixture("package-show-300403.json");
		OpenDataServiceException e = assertThrows(OpenDataServiceException.class,
				() -> service.resolveResourceUrl("300403-0-calidad-aire-episodios-no2", "XML"));
		assertTrue(e.getMessage().contains("XML"), e.getMessage());
	}

	// ---- Live tests (excluded by default, run with -Dgroups=live -DexcludedGroups=) ----

	private static final String[] LIVE_DATASETS = {
			"212531-0-calidad-aire-tiempo-real",
			"300755-0-calidad-aire-tiempo-real-acumula",
			"300392-0-meteorologia-tiempo-real",
			"300754-0-meteorologia-tiempo-real-acumula",
			"300403-0-calidad-aire-episodios-no2",
			"300402-0-calidad-aire-episodios-ozono" };

	private static final List<String> ACCUMULATED = List.of("300755-0-calidad-aire-tiempo-real-acumula", "300754-0-meteorologia-tiempo-real-acumula");

	@Test
	@Tag("live")
	void liveResolvedUrlsAnswerOkAndAccumulatedDatasetsReturnAllRecords() throws Exception {
		OpenDataService<String[]> live = new OpenDataService<>();
		List<String> csvUrls = new ArrayList<>();
		for (String dataset : LIVE_DATASETS) {
			String csv = live.resolveResourceUrl(dataset, "CSV");
			csvUrls.add(csv);
			assertEquals(200, statusOf(csv), "CSV of " + dataset);
			try {
				String xml = live.resolveResourceUrl(dataset, "XML");
				assertEquals(200, statusOf(xml), "XML of " + dataset);
			} catch (OpenDataServiceException e) {
				// The dataset has no XML resource
				assertTrue(e.getMessage().contains("No resource with that format"), e.getMessage());
			}
		}
		for (String dataset : ACCUMULATED) {
			String csv = csvUrls.get(List.of(LIVE_DATASETS).indexOf(dataset));
			long total;
			long firstPage;
			HttpURLConnection conn = (HttpURLConnection) java.net.URI.create(csv).toURL().openConnection();
			try {
				assertEquals(200, conn.getResponseCode());
				total = Long.parseLong(conn.getHeaderField("totalRecords").trim());
				firstPage = Long.parseLong(conn.getHeaderField("pageRecords").trim());
			} finally {
				conn.disconnect();
			}
			List<String[]> all = live.downloadCsvData(csv, StandardCharsets.UTF_8, ';', true, line -> List.<String[]>of(line));
			assertEquals(total, all.size(), "records of " + dataset);
			// The portal may serve everything in one page; when it does not, all pages must be read
			assertTrue(all.size() >= firstPage && !all.isEmpty(), "at least the first page of " + dataset);
		}
	}

	private static int statusOf(String url) throws IOException {
		HttpURLConnection conn = (HttpURLConnection) java.net.URI.create(url).toURL().openConnection();
		try {
			return conn.getResponseCode();
		} finally {
			conn.disconnect();
		}
	}
}
