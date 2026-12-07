package org.opendata.madrid.helpers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import javax.xml.stream.XMLStreamException;

import org.junit.jupiter.api.Test;

class XmlRecordReaderTest {

	private static InputStream stream(String xml) {
		return new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8));
	}

	@Test
	void readsLegacyFixture() throws Exception {
		try (InputStream in = getClass().getResourceAsStream("/horario.xml");
				XmlRecordReader reader = new XmlRecordReader(in)) {
			String[] r = reader.readNext();
			assertNotNull(r);
			assertEquals(56, r.length);
			assertEquals("28", r[0]);
			assertEquals("079", r[1]);
			assertEquals("004", r[2]);
			assertEquals("28079004_1_38", r[4]);
			assertEquals("2023", r[5]);
			assertEquals("1", r[8]);
			assertEquals("V", r[9]);
		}
	}

	@Test
	void readsCurrentFormatWithMissingFields() throws Exception {
		String xml = "<Result><record><PROVINCIA>28</PROVINCIA><MUNICIPIO>79</MUNICIPIO><DIA>05</DIA>"
				+ "<H24>3</H24><V24>N</V24></record><other/></Result>";
		try (XmlRecordReader reader = new XmlRecordReader(stream(xml))) {
			String[] r = reader.readNext();
			assertEquals("28", r[0]);
			assertEquals("", r[2]);
			assertEquals("05", r[7]);
			assertEquals("3", r[54]);
			assertEquals("N", r[55]);
			assertNull(reader.readNext());
		}
	}

	@Test
	void malformedXmlThrows() throws Exception {
		try (XmlRecordReader reader = new XmlRecordReader(stream("<Result><record><DIA>1</record>"))) {
			assertThrows(XMLStreamException.class, reader::readNext);
		}
	}
}
