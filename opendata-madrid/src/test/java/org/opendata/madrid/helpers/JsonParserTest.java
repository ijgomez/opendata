package org.opendata.madrid.helpers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.StringReader;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class JsonParserTest {

	private Object parse(String json) throws IOException {
		return JsonParser.parse(new StringReader(json));
	}

	@Test
	void parsesObjectsListsAndScalars() throws IOException {
		Object o = parse(" {\"a\": [1, -2.5e1, true, false, null], \"b\": {\"c\": \"x\"}, \"d\": []} ");
		Map<?, ?> map = assertInstanceOfMap(o);
		assertEquals(List.of(new BigDecimal("1"), new BigDecimal("-2.5e1"), true, false), ((List<?>) map.get("a")).subList(0, 4));
		assertNull(((List<?>) map.get("a")).get(4));
		assertEquals("x", ((Map<?, ?>) map.get("b")).get("c"));
		assertTrue(((List<?>) map.get("d")).isEmpty());
	}

	@Test
	void parsesEscapesAndUnicode() throws IOException {
		assertEquals("a\"b\\c/d\n\t\u00e9\u20ac", parse("\"a\\\"b\\\\c\\/d\\n\\t\\u00e9\\u20AC\""));
	}

	@Test
	void malformedJsonThrowsIOException() {
		for (String bad : new String[] { "", "{", "{\"a\":}", "[1,]", "\"abc", "{\"a\" 1}", "tru", "[1] x", "\"\\u12G4\"", "\"\\q\"", "-" }) {
			assertThrows(IOException.class, () -> parse(bad), bad);
		}
	}

	private Map<?, ?> assertInstanceOfMap(Object o) {
		assertTrue(o instanceof Map);
		return (Map<?, ?>) o;
	}
}
