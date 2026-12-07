package org.opendata.madrid.helpers;

import java.io.IOException;
import java.io.Reader;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Minimal JSON reader using only JDK classes. Returns {@link LinkedHashMap}, {@link List},
 * {@link String}, {@link BigDecimal}, {@link Boolean} or {@code null}.
 */
public final class JsonParser {

    private final Reader reader;
    private int current;

    private JsonParser(Reader reader) {
        this.reader = reader;
    }

    /**
     * Parses a JSON document.
     * @throws IOException if the reader fails or the JSON is malformed
     */
    public static Object parse(Reader reader) throws IOException {
        JsonParser p = new JsonParser(reader);
        p.current = reader.read();
        Object value = p.readValue();
        p.skipWhitespace();
        if (p.current != -1) {
            throw p.error("Unexpected content after JSON value");
        }
        return value;
    }

    private IOException error(String message) {
        return new IOException("Malformed JSON: " + message);
    }

    private void next() throws IOException {
        current = reader.read();
    }

    private void skipWhitespace() throws IOException {
        while (current == ' ' || current == '\t' || current == '\n' || current == '\r') {
            next();
        }
    }

    private Object readValue() throws IOException {
        skipWhitespace();
        switch (current) {
        case '{':
            return readObject();
        case '[':
            return readArray();
        case '"':
            return readString();
        case 't':
            readLiteral("true");
            return Boolean.TRUE;
        case 'f':
            readLiteral("false");
            return Boolean.FALSE;
        case 'n':
            readLiteral("null");
            return null;
        case -1:
            throw error("Unexpected end of input");
        default:
            if (current == '-' || (current >= '0' && current <= '9')) {
                return readNumber();
            }
            throw error("Unexpected character '" + (char) current + "'");
        }
    }

    private void readLiteral(String literal) throws IOException {
        for (int i = 0; i < literal.length(); i++) {
            if (current != literal.charAt(i)) {
                throw error("Invalid literal, expected " + literal);
            }
            next();
        }
    }

    private Map<String, Object> readObject() throws IOException {
        Map<String, Object> map = new LinkedHashMap<>();
        next();
        skipWhitespace();
        if (current == '}') {
            next();
            return map;
        }
        while (true) {
            skipWhitespace();
            if (current != '"') {
                throw error("Expected string key");
            }
            String key = readString();
            skipWhitespace();
            if (current != ':') {
                throw error("Expected ':'");
            }
            next();
            map.put(key, readValue());
            skipWhitespace();
            if (current == ',') {
                next();
            } else if (current == '}') {
                next();
                return map;
            } else {
                throw error("Expected ',' or '}'");
            }
        }
    }

    private List<Object> readArray() throws IOException {
        List<Object> list = new ArrayList<>();
        next();
        skipWhitespace();
        if (current == ']') {
            next();
            return list;
        }
        while (true) {
            list.add(readValue());
            skipWhitespace();
            if (current == ',') {
                next();
            } else if (current == ']') {
                next();
                return list;
            } else {
                throw error("Expected ',' or ']'");
            }
        }
    }

    private String readString() throws IOException {
        StringBuilder sb = new StringBuilder();
        next(); // opening quote
        while (true) {
            if (current == -1) {
                throw error("Unterminated string");
            }
            if (current == '"') {
                next();
                return sb.toString();
            }
            if (current < 0x20) {
                throw error("Unescaped control character in string");
            }
            if (current == '\\') {
                next();
                switch (current) {
                case '"': sb.append('"'); break;
                case '\\': sb.append('\\'); break;
                case '/': sb.append('/'); break;
                case 'b': sb.append('\b'); break;
                case 'f': sb.append('\f'); break;
                case 'n': sb.append('\n'); break;
                case 'r': sb.append('\r'); break;
                case 't': sb.append('\t'); break;
                case 'u':
                    int code = 0;
                    for (int i = 0; i < 4; i++) {
                        next();
                        int digit = current == -1 ? -1 : Character.digit(current, 16);
                        if (digit < 0) {
                            throw error("Invalid \\u escape");
                        }
                        code = code * 16 + digit;
                    }
                    sb.append((char) code);
                    break;
                default:
                    throw error("Invalid escape sequence");
                }
            } else {
                sb.append((char) current);
            }
            next();
        }
    }

    private BigDecimal readNumber() throws IOException {
        StringBuilder sb = new StringBuilder();
        while (current == '-' || current == '+' || current == '.' || current == 'e' || current == 'E'
                || (current >= '0' && current <= '9')) {
            sb.append((char) current);
            next();
        }
        try {
            return new BigDecimal(sb.toString());
        } catch (NumberFormatException e) {
            throw error("Invalid number '" + sb + "'");
        }
    }
}
