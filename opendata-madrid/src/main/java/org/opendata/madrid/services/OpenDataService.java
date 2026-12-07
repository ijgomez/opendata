package org.opendata.madrid.services;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import javax.xml.stream.XMLStreamException;

import org.opendata.madrid.exceptions.OpenDataServiceException;
import org.opendata.madrid.helpers.CsvReader;
import org.opendata.madrid.helpers.JsonParser;
import org.opendata.madrid.helpers.XmlRecordReader;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class OpenDataService<E> {

    /** Base URL of the CKAN package_show operation. Replaceable in offline tests. */
    protected String ckanPackageShowUrl = "https://datos.madrid.es/api/3/action/package_show";

    private final Map<String, String> resolvedUrls = new HashMap<>();

    /**
     * Resolves the download URL of a dataset resource with the CKAN package_show operation.
     * The result is cached per instance for each dataset and format.
     * @param datasetId CKAN dataset identifier
     * @param format resource format (CSV or XML), case-insensitive
     * @throws OpenDataServiceException if the request fails, the response is invalid or no resource has the format
     */
    protected String resolveResourceUrl(String datasetId, String format) throws OpenDataServiceException {
    	String key = datasetId + "|" + format;
    	synchronized (resolvedUrls) {
    		String cached = resolvedUrls.get(key);
    		if (cached != null) {
    			return cached;
    		}
    	}
    	String resolved = fetchResourceUrl(datasetId, format);
    	synchronized (resolvedUrls) {
    		resolvedUrls.put(key, resolved);
    	}
    	return resolved;
    }

    private String fetchResourceUrl(String datasetId, String format) throws OpenDataServiceException {
    	String what = "dataset '" + datasetId + "', format '" + format + "'";
    	HttpURLConnection httpConn = null;
    	try {
			URL url = java.net.URI.create(ckanPackageShowUrl + "?id=" + URLEncoder.encode(datasetId, StandardCharsets.UTF_8)).toURL();
			httpConn = (HttpURLConnection) url.openConnection();
			int responseCode = httpConn.getResponseCode();
			if (responseCode != HttpURLConnection.HTTP_OK) {
				throw new OpenDataServiceException("Cannot resolve resource URL for " + what + ". Server replied HTTP code: " + responseCode);
			}
			Object json;
			try (Reader reader = new InputStreamReader(httpConn.getInputStream(), StandardCharsets.UTF_8)) {
				json = JsonParser.parse(reader);
			}
			if (!(json instanceof Map<?, ?> root) || !Boolean.TRUE.equals(root.get("success"))) {
				throw new OpenDataServiceException("Cannot resolve resource URL for " + what + ". package_show was not successful");
			}
			if (!(root.get("result") instanceof Map<?, ?> result) || !(result.get("resources") instanceof List<?> resources)) {
				throw new OpenDataServiceException("Cannot resolve resource URL for " + what + ". Response has no resources list");
			}
			for (Object item : resources) {
				if (item instanceof Map<?, ?> resource
						&& resource.get("format") instanceof String f && f.equalsIgnoreCase(format)
						&& resource.get("url") instanceof String u && !u.isBlank()) {
					log.debug("Resolved {} to {}", what, u);
					return u;
				}
			}
			throw new OpenDataServiceException("Cannot resolve resource URL for " + what + ". No resource with that format");
		} catch (OpenDataServiceException e) {
			throw e;
		} catch (Exception e) {
			throw new OpenDataServiceException("Cannot resolve resource URL for " + what + ": " + e.getMessage(), e);
		} finally {
			if (httpConn != null) {
				httpConn.disconnect();
			}
		}
    }

    /**
     * Downloads a CSV file from a URL, decoded as UTF-8.
     * @param fileURL URL of the file to be downloaded
     * @param separator
     * @param skipHeader
     * @param transform
     * @return
     * @throws OpenDataServiceException
     */
    protected List<E> downloadCsvData(String fileURL, char separator, boolean skipHeader, Transform<E> transform) throws OpenDataServiceException {
    	return downloadCsvData(fileURL, StandardCharsets.UTF_8, separator, skipHeader, transform);
    }

    /**
     * Downloads a CSV file from a URL using the given charset.
     * @throws OpenDataServiceException if the download or parsing fails, or the HTTP code is not 200
     */
    protected List<E> downloadCsvData(String fileURL, Charset charset, char separator, boolean skipHeader, Transform<E> transform) throws OpenDataServiceException {
    List<E> result = downloadPaged(fileURL, "Csv", (in) -> readCsv(in, charset, separator, skipHeader, transform));
    log.debug("Csv file downloaded, and read {} registries.", result.size());
    return result;
    }

    /** Reads the body of one downloaded page. */
    @FunctionalInterface
    private interface PageReader<T> {
    List<T> read(InputStream in) throws Exception;
    }

    /** Maximum number of pages requested for one paged resource. */
    private static final int MAX_PAGES = 1000;

    /**
     * Downloads a resource. The first page is requested as is. If the response has the header
     * totalRecords, the following pages (page=N) are requested until the sum of the pageRecords
     * headers reaches totalRecords. Without that header a single request is made.
     */
    private <T> List<T> downloadPaged(String fileURL, String kind, PageReader<T> reader) throws OpenDataServiceException {
    try {
List<T> result = new ArrayList<>();
long accumulated = 0;
Long total = null;
int page = 1;
int requests = 0;
String pageUrl = fileURL;
while (true) {
HttpURLConnection httpConn = null;
try {
httpConn = (HttpURLConnection) java.net.URI.create(pageUrl).toURL().openConnection();
int responseCode = httpConn.getResponseCode();
if (responseCode != HttpURLConnection.HTTP_OK) {
throw new OpenDataServiceException("No " + kind + " file to download. Server replied HTTP code: " + responseCode);
}
requests++;
log.debug("Content-Type = {}", httpConn.getContentType());
String totalHeader = httpConn.getHeaderField("totalRecords");
if (requests == 1) {
if (totalHeader == null) {
try (InputStream in = httpConn.getInputStream()) {
return reader.read(in);
}
}
total = parseHeader("totalRecords", totalHeader, fileURL);
String pageHeader = httpConn.getHeaderField("page");
if (pageHeader != null) {
page = (int) parseHeader("page", pageHeader, fileURL);
}
}
long pageRecords = parseHeader("pageRecords", httpConn.getHeaderField("pageRecords"), fileURL);
if (pageRecords == 0 && accumulated < total) {
throw new OpenDataServiceException("Empty page " + page + " of " + fileURL + " after " + accumulated + " of " + total + " records");
}
try (InputStream in = httpConn.getInputStream()) {
result.addAll(reader.read(in));
}
accumulated += pageRecords;
} finally {
if (httpConn != null) {
httpConn.disconnect();
}
}
if (accumulated >= total) {
break;
}
if (requests >= MAX_PAGES) {
throw new OpenDataServiceException("More than " + MAX_PAGES + " pages in " + fileURL + ": read " + accumulated + " of " + total + " records");
}
page++;
pageUrl = withPage(fileURL, page);
}
if (accumulated != total) {
throw new OpenDataServiceException("Records read from " + fileURL + " (" + accumulated + ") do not match totalRecords (" + total + ")");
}
return result;
} catch (OpenDataServiceException e) {
throw e;
} catch (Exception e) {
throw new OpenDataServiceException("Fail read data in " + kind.toLowerCase(Locale.ROOT) + " file: " + e.getMessage(), e);
}
    }

    private static long parseHeader(String name, String value, String url) throws OpenDataServiceException {
    try {
long n = Long.parseLong(value.trim());
if (n < 0) {
throw new NumberFormatException(value);
}
return n;
} catch (RuntimeException e) {
throw new OpenDataServiceException("Invalid header " + name + " '" + value + "' in response of " + url);
}
    }

    /** Adds or replaces only the page parameter of the query. */
    static String withPage(String url, int page) {
    String fragment = "";
    int hash = url.indexOf('#');
    if (hash >= 0) {
    fragment = url.substring(hash);
    url = url.substring(0, hash);
    }
    int q = url.indexOf('?');
    if (q < 0) {
    return url + "?page=" + page + fragment;
    }
    String base = url.substring(0, q);
    StringBuilder query = new StringBuilder();
    boolean replaced = false;
    for (String param : url.substring(q + 1).split("&", -1)) {
    if (param.equals("page") || param.startsWith("page=")) {
    if (replaced) {
    continue;
    }
    param = "page=" + page;
    replaced = true;
    } else if (param.isEmpty()) {
    continue;
    }
    if (query.length() > 0) {
    query.append('&');
    }
    query.append(param);
    }
    if (!replaced) {
    if (query.length() > 0) {
    query.append('&');
    }
    query.append("page=").append(page);
    }
    return base + "?" + query + fragment;
    }
    /**
     * Reads CSV records from a stream. The stream is closed when done.
     */
    protected List<E> readCsv(InputStream in, Charset charset, char separator, boolean skipHeader, Transform<E> transform) throws IOException {
    	List<E> result = new ArrayList<>();
    	try (CsvReader reader = new CsvReader(new InputStreamReader(in, charset), separator)) {
    		if (skipHeader) {
    			reader.readNext();
    		}
    		appendRecords(reader, transform, result);
    	}
    	return result;
    }

    private void appendRecords(CsvReader reader, Transform<E> transform, List<E> result) throws IOException {
    	String[] line;
    	while ((line = reader.readNext()) != null) {
    		List<E> o = transform.toObject(line);
    		if (o != null) {
    			result.addAll(o);
    		}
    	}
    }

    /**
     * Downloads an XML file and returns its records as String[56] rows.
     * @throws OpenDataServiceException if the download or parsing fails, or the HTTP code is not 200
     */
    protected List<String[]> downloadXmlRecords(String fileURL) throws OpenDataServiceException {
    List<String[]> result = downloadPaged(fileURL, "Xml", this::readXmlRecords);
    log.debug("Xml file downloaded, and read {} records.", result.size());
    return result;
    }
    /**
     * Reads XML records from a stream. The stream is not closed by this method.
     */
    protected List<String[]> readXmlRecords(InputStream in) throws IOException, XMLStreamException {
    	List<String[]> result = new ArrayList<>();
    	try (XmlRecordReader reader = new XmlRecordReader(in)) {
    		String[] record;
    		while ((record = reader.readNext()) != null) {
    			result.add(record);
    		}
    	}
    	return result;
    }


    protected List<E> downloadZipData(String fileURL, char separator, boolean skipHeader, Transform<E> transform) throws OpenDataServiceException {
    	HttpURLConnection httpConn = null;
    	try {
			List<E> result = new ArrayList<>();
			URL url = java.net.URI.create(fileURL).toURL();
			httpConn = (HttpURLConnection) url.openConnection();
			int responseCode = httpConn.getResponseCode();
			if (responseCode != HttpURLConnection.HTTP_OK) {
				throw new OpenDataServiceException("No zip file to download. Server replied HTTP code: " + responseCode);
			}
			log.debug("Content-Type = {}", httpConn.getContentType());

			try (InputStream inputStream = httpConn.getInputStream();
					ZipInputStream zipIn = new ZipInputStream(inputStream)) {
				ZipEntry entry;
				while ((entry = zipIn.getNextEntry()) != null) {
					if (entry.getName().toLowerCase(Locale.ROOT).endsWith(".csv")) {
						log.debug("csv - {}", entry.getName());
						result.addAll(processCsvFile(zipIn, skipHeader, separator, transform));
					}
					zipIn.closeEntry();
				}
			}

			log.debug("Zip file downloaded, and read {} registries.", result.size());
			return result;
		} catch (OpenDataServiceException e) {
			throw e;
		} catch (Exception e) {
			throw new OpenDataServiceException("Fail read data in zip file: " + e.getMessage(), e);
		} finally {
			if (httpConn != null) {
				httpConn.disconnect();
			}
		}
    }


	private List<E> processCsvFile(ZipInputStream zipIn, boolean skipHeader, char separator, Transform<E> transform) throws IOException {
		List<E> result = new ArrayList<>();
		// The reader is not closed here: closing it would close the shared ZipInputStream.
		CsvReader reader = new CsvReader(new InputStreamReader(zipIn, StandardCharsets.UTF_8), separator);
		if (skipHeader) {
			reader.readNext();
		}
		appendRecords(reader, transform, result);
		return result;
	}

}
