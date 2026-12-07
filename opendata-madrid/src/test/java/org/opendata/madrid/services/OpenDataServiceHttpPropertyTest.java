package org.opendata.madrid.services;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.Collections;

import org.opendata.madrid.exceptions.OpenDataServiceException;

import com.sun.net.httpserver.HttpServer;

import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.IntRange;

/**
 * Feature: update-dependencies, Property 6: Una respuesta HTTP distinta de 200 produce una excepción.
 * <p>
 * <b>Validates: Requirements 6.8, 7.8, 8.5, 9.5, 10.9, 11.9</b>
 */
class OpenDataServiceHttpPropertyTest {

	@Property(tries = 50)
	void nonOkThrows(@ForAll @IntRange(min = 400, max = 599) int status) throws IOException {
		HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
		server.createContext("/", exchange -> {
			exchange.sendResponseHeaders(status, -1);
			exchange.close();
		});
		server.start();
		try {
			String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/file";
			OpenDataService<String[]> service = new OpenDataService<>();

			OpenDataServiceException csv = null;
			try {
				service.downloadCsvData(url, ';', true, line -> Collections.singletonList(line));
			} catch (OpenDataServiceException e) {
				csv = e;
			}
			assertNotNull(csv, "downloadCsvData must throw for HTTP " + status);
			assertTrue(csv.getMessage().contains(String.valueOf(status)), csv.getMessage());

			OpenDataServiceException xml = null;
			try {
				service.downloadXmlRecords(url);
			} catch (OpenDataServiceException e) {
				xml = e;
			}
			assertNotNull(xml, "downloadXmlRecords must throw for HTTP " + status);
			assertTrue(xml.getMessage().contains(String.valueOf(status)), xml.getMessage());
		} finally {
			server.stop(0);
		}
	}
}
