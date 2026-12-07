package org.opendata.madrid.helpers;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.io.StringReader;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.Combinators;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;

/**
 * Property tests of {@link JsonParser}.
 */
class JsonParserPropertyTest {

	private static final Object NULL = new Object();

	private static Object denull(Object value) {
		if (value == NULL) {
			return null;
		}
		if (value instanceof List<?> list) {
			List<Object> out = new ArrayList<>();
			list.forEach(i -> out.add(denull(i)));
			return out;
		}
		if (value instanceof Map<?, ?> map) {
			Map<String, Object> out = new LinkedHashMap<>();
			map.forEach((k, v) -> out.put((String) k, denull(v)));
			return out;
		}
		return value;
	}

	/**
	 * Property 15: JsonParser recupera cualquier documento JSON válido
	 *
	 * <p><b>Validates: Requirements 19.1, 19.2, 19.3, 19.4, 19.5, 19.6</b>
	 */
	@Property(tries = 100)
	void roundTrip(@ForAll("jsonTrees") List<Object> holder, @ForAll("whitespace") String ws) throws IOException {
		// jqwik does not accept null values: NULL stands for JSON null while generating
		Object tree = denull(holder.get(0));
		StringBuilder sb = new StringBuilder(ws);
		write(holder.get(0), sb, ws);
		sb.append(ws);
		Object parsed = JsonParser.parse(new StringReader(sb.toString()));
		assertEquals(tree, parsed, "JSON: " + sb);
	}

	@Provide
	Arbitrary<String> whitespace() {
		return Arbitraries.of(' ', '\t', '\n', '\r').list().ofMaxSize(3)
				.map(l -> l.stream().map(String::valueOf).reduce("", String::concat));
	}

	@Provide
	Arbitrary<String> strings() {
		return Arbitraries.strings().withCharRange('\u0000', '\u02FF').ofMaxLength(10);
	}

	@Provide
	Arbitrary<BigDecimal> numbers() {
		return Combinators.combine(Arbitraries.bigIntegers().between(BigInteger.valueOf(-1_000_000_000L), BigInteger.valueOf(1_000_000_000L)),
				Arbitraries.integers().between(-6, 6)).as((u, s) -> new BigDecimal(u, s));
	}

	@Provide
	Arbitrary<List<Object>> jsonTrees() {
		return nodes().map(n -> {
			List<Object> holder = new ArrayList<>();
			holder.add(n);
			return holder;
		});
	}

	private Arbitrary<Object> nodes() {
		Arbitrary<Object> leaves = Arbitraries.oneOf(
				strings().map(s -> (Object) s),
				numbers().map(n -> (Object) n),
				Arbitraries.of(Boolean.TRUE, Boolean.FALSE).map(b -> (Object) b),
				Arbitraries.just(NULL));
		return Arbitraries.recursive(() -> leaves,
				inner -> Arbitraries.oneOf(
						inner.list().ofMaxSize(4).map(l -> (Object) new ArrayList<>(l)),
						Combinators.combine(strings(), inner).as(Map::entry).list().ofMaxSize(4).map(entries -> {
							Map<String, Object> map = new LinkedHashMap<>();
							for (Map.Entry<String, Object> e : entries) {
								map.put(e.getKey(), e.getValue());
							}
							return (Object) map;
						})),
				0, 3);
	}

	private static void write(Object value, StringBuilder sb, String ws) {
		if (value == NULL) {
			sb.append("null");
		} else if (value instanceof String s) {
			writeString(s, sb);
		} else if (value instanceof BigDecimal || value instanceof Boolean) {
			sb.append(value);
		} else if (value instanceof List<?> list) {
			sb.append('[').append(ws);
			boolean first = true;
			for (Object item : list) {
				if (!first) {
					sb.append(ws).append(',').append(ws);
				}
				first = false;
				write(item, sb, ws);
			}
			sb.append(ws).append(']');
		} else if (value instanceof Map<?, ?> map) {
			sb.append('{').append(ws);
			boolean first = true;
			for (Map.Entry<?, ?> e : map.entrySet()) {
				if (!first) {
					sb.append(ws).append(',').append(ws);
				}
				first = false;
				writeString((String) e.getKey(), sb);
				sb.append(ws).append(':').append(ws);
				write(e.getValue(), sb, ws);
			}
			sb.append(ws).append('}');
		} else {
			throw new IllegalArgumentException("Unsupported " + value.getClass());
		}
	}

	private static void writeString(String s, StringBuilder sb) {
		sb.append('"');
		for (char c : s.toCharArray()) {
			switch (c) {
			case '"': sb.append("\\\""); break;
			case '\\': sb.append("\\\\"); break;
			case '\n': sb.append("\\n"); break;
			default:
				if (c < 0x20) {
					sb.append(String.format("\\u%04x", (int) c));
				} else {
					sb.append(c);
				}
			}
		}
		sb.append('"');
	}
}
