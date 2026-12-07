package org.opendata.madrid.helpers;

import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;

/**
 * Lector de registros XML basado en StAX (solo clases del JDK). Cada elemento
 * {@code record} o {@code Dato_Horario} se devuelve como un String[56] en el
 * orden del CSV: PROVINCIA, MUNICIPIO, ESTACION, MAGNITUD, PUNTO_MUESTREO, ANO,
 * MES, DIA, H01, V01, ..., H24, V24.
 */
public class XmlRecordReader implements Closeable {

	private static final int FIELDS = 56;

	private static final Map<String, Integer> INDEX = new HashMap<>();

	static {
		String[] head = { "provincia", "municipio", "estacion", "magnitud", "punto_muestreo", "ano", "mes", "dia" };
		for (int i = 0; i < head.length; i++) {
			INDEX.put(head[i], i);
		}
		for (int h = 1; h <= 24; h++) {
			String n = String.format("%02d", h);
			INDEX.put("h" + n, 8 + 2 * (h - 1));
			INDEX.put("v" + n, 9 + 2 * (h - 1));
		}
	}

	private final XMLStreamReader reader;

	public XmlRecordReader(InputStream in) throws XMLStreamException {
		XMLInputFactory factory = XMLInputFactory.newFactory();
		factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
		factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
		factory.setProperty(XMLInputFactory.IS_COALESCING, true);
		this.reader = factory.createXMLStreamReader(in);
	}

	/**
	 * @return el siguiente registro o null si no hay mas.
	 */
	public String[] readNext() throws XMLStreamException {
		while (reader.hasNext()) {
			if (reader.next() == XMLStreamConstants.START_ELEMENT && isRecord(reader.getLocalName())) {
				return readRecord();
			}
		}
		return null;
	}

	private static boolean isRecord(String name) {
		return "record".equalsIgnoreCase(name) || "Dato_Horario".equalsIgnoreCase(name);
	}

	private String[] readRecord() throws XMLStreamException {
		String[] values = new String[FIELDS];
		Arrays.fill(values, "");
		int depth = 1;
		while (depth > 0 && reader.hasNext()) {
			int event = reader.next();
			if (event == XMLStreamConstants.START_ELEMENT) {
				Integer idx = INDEX.get(reader.getLocalName().toLowerCase());
				if (idx != null) {
					values[idx] = reader.getElementText().trim();
				} else {
					depth++;
				}
			} else if (event == XMLStreamConstants.END_ELEMENT) {
				depth--;
			}
		}
		if (depth > 0) {
			throw new XMLStreamException("Unexpected end of document inside record");
		}
		return values;
	}

	@Override
	public void close() throws IOException {
		try {
			reader.close();
		} catch (XMLStreamException e) {
			throw new IOException(e);
		}
	}
}
