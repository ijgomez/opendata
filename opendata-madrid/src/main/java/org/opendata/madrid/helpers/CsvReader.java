package org.opendata.madrid.helpers;

import java.io.BufferedReader;
import java.io.Closeable;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;

/**
 * Lector CSV minimo basado solo en clases del JDK.
 */
public final class CsvReader implements Closeable {

	private static final int BOM = 0xFEFF;

	private final BufferedReader reader;
	private final char separator;
	private boolean started;

	public CsvReader(Reader reader, char separator) {
		this.reader = reader instanceof BufferedReader ? (BufferedReader) reader : new BufferedReader(reader);
		this.separator = separator;
	}

	/**
	 * Siguiente registro, o null al final. Una linea vacia devuelve un registro con un campo vacio.
	 */
	public String[] readNext() throws IOException {
		int c = reader.read();
		if (!started) {
			started = true;
			if (c == BOM) {
				c = reader.read();
			}
		}
		if (c == -1) {
			return null;
		}
		List<String> fields = new ArrayList<>();
		StringBuilder field = new StringBuilder();
		boolean fieldStart = true;
		while (true) {
			if (c == -1) {
				break;
			}
			if (c == '"' && fieldStart) {
				readQuoted(field);
				fieldStart = false;
			} else if (c == separator) {
				fields.add(field.toString());
				field.setLength(0);
				fieldStart = true;
			} else if (c == '\n') {
				break;
			} else if (c == '\r') {
				reader.mark(1);
				if (reader.read() != '\n') {
					reader.reset();
				}
				break;
			} else {
				field.append((char) c);
				fieldStart = false;
			}
			c = reader.read();
		}
		fields.add(field.toString());
		return fields.toArray(new String[0]);
	}

	private void readQuoted(StringBuilder field) throws IOException {
		while (true) {
			int c = reader.read();
			if (c == -1) {
				throw new IOException("Unclosed quoted field in CSV");
			}
			if (c == '"') {
				reader.mark(1);
				if (reader.read() == '"') {
					field.append('"');
				} else {
					reader.reset();
					return;
				}
			} else {
				field.append((char) c);
			}
		}
	}

	@Override
	public void close() throws IOException {
		reader.close();
	}
}
