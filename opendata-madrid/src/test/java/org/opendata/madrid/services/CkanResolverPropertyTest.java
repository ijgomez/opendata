package org.opendata.madrid.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.opendata.madrid.exceptions.OpenDataServiceException;

import com.sun.net.httpserver.HttpServer;

import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.Combinators;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import net.jqwik.api.constraints.IntRange;

/**
 * Property tests of the CKAN resource URL resolver, against a local HTTP server.
 */
class CkanResolverPropertyTest {

	record Resource(String format, String url) {
	}

	/**
	 * Property 16: La URL resuelta es la del primer recurso con el formato pedido
	 *
	 * <p><b>Validates: Requirements 19.1, 19.2, 19.3, 19.4</b>
	 */
	@Property(tries = 100)
	void picksFirstMatchingFormat(@ForAll("resources") List<Resource> resources, @ForAll("requested") String requested) throws Exception {
		String expected = resources.stream().filter(r -> r.format().equalsIgnoreCase(requested)).map(Resource::url).findFirst().orElse(null);
		net.jqwik.api.Assume.that(expected != null);
		StringBuilder sb = new StringBuilder("{\"success\":true,\"result\":{\"resources\":[");
		for (int i = 0; i < resources.size(); i++) {
			if (i > 0) {
				sb.append(',');
			}
			sb.append("{\"format\":\"").append(resources.get(i).format()).append("\",\"url\":\"").append(resources.get(i).url()).append("\"}");
		}
		sb.append("]}}");
		AtomicInteger requests = new AtomicInteger();
		HttpServer server = start(200, sb.toString(), requests);
		try {
			OpenDataService<Object> service = serviceFor(server);
			assertEquals(expected, service.resolveResourceUrl("dataset", requested));
			assertEquals(expected, service.resolveResourceUrl("dataset", requested));
			assertEquals(1, requests.get());
		} finally {
			server.stop(0);
		}
	}

	/**
	 * Property 17: Una respuesta package_show inválida produce una excepción
	 *
	 * <p><b>Validates: Requirements 19.5, 19.6</b>
	 */
	@Property(tries = 100)
	void invalidResponseThrows(@ForAll @IntRange(min = 400, max = 599) int httpStatus, @ForAll @IntRange(min = 0, max = 3) int kind)
			throws Exception {
		int status = 200;
		String body;
		switch (kind) {
		case 0:
			status = httpStatus;
			body = "{\"success\":true,\"result\":{\"resources\":[{\"format\":\"CSV\",\"url\":\"http://x/a.csv\"}]}}";
			break;
		case 1:
			body = "{\"success\":true,\"result\":{\"resources\":[";
			break;
		case 2:
			body = "{\"success\":false,\"result\":{\"resources\":[{\"format\":\"CSV\",\"url\":\"http://x/a.csv\"}]}}";
			break;
		default:
			body = "{\"success\":true,\"result\":{\"resources\":[{\"format\":\"PDF\",\"url\":\"http://x/a.pdf\"},{\"format\":\"API\",\"url\":\"http://x/api\"}]}}";
		}
		HttpServer server = start(status, body, new AtomicInteger());
		try {
			OpenDataService<Object> service = serviceFor(server);
			assertThrows(OpenDataServiceException.class, () -> service.resolveResourceUrl("dataset", "CSV"));
		} finally {
			server.stop(0);
		}
	}

	@Provide
	Arbitrary<String> requested() {
		return Arbitraries.of("CSV", "XML", "csv", "xml");
	}

	@Provide
	Arbitrary<List<Resource>> resources() {
		Arbitrary<String> formats = Arbitraries.of("CSV", "csv", "Csv", "XML", "xml", "Xml", "API", "PDF", "JSON");
		Arbitrary<String> urls = Arbitraries.strings().alpha().numeric().ofMinLength(1).ofMaxLength(8).map(s -> "http://example.org/" + s);
		return Combinators.combine(formats, urls).as(Resource::new).list().ofMinSize(1).ofMaxSize(8).map(ArrayList::new);
	}

	private static OpenDataService<Object> serviceFor(HttpServer server) {
		OpenDataService<Object> service = new OpenDataService<>();
		service.ckanPackageShowUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/package_show";
		return service;
	}

	private static HttpServer start(int status, String body, AtomicInteger requests) throws IOException {
		HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
		server.createContext("/package_show", exchange -> {
			requests.incrementAndGet();
			byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
			exchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
			exchange.sendResponseHeaders(status, bytes.length);
			try (OutputStream out = exchange.getResponseBody()) {
				out.write(bytes);
			}
			exchange.close();
		});
		server.start();
		return server;
	}
}
