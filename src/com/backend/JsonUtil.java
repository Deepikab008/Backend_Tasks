package com.backend;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Minimal zero-dependency JSON parser (for flat JSON request objects) and serializer.
 */
public final class JsonUtil {

    private JsonUtil() {}

    /**
     * Parses a flat JSON object into a Map of key -> string value.
     * Supports string, number, boolean, and null values.
     */
    public static Map<String, String> parseObject(String json) {
        Map<String, String> map = new LinkedHashMap<>();
        if (json == null) {
            return map;
        }
        String s = json.trim();
        if (!s.startsWith("{") || !s.endsWith("}")) {
            throw new IllegalArgumentException("Request body must be a valid JSON object.");
        }
        int i = 1;
        int end = s.length() - 1;
        while (i < end) {
            i = skipWhitespace(s, i, end);
            if (i >= end) break;
            if (s.charAt(i) == ',') {
                i++;
                continue;
            }
            if (s.charAt(i) != '"') {
                throw new IllegalArgumentException("Expected quoted key at position " + i);
            }
            ParseResult keyRes = readString(s, i);
            String key = keyRes.value;
            i = skipWhitespace(s, keyRes.nextIndex, end);
            if (i >= end || s.charAt(i) != ':') {
                throw new IllegalArgumentException("Expected ':' after key '" + key + "'");
            }
            i = skipWhitespace(s, i + 1, end);
            if (i >= end) {
                throw new IllegalArgumentException("Expected value for key '" + key + "'");
            }

            char c = s.charAt(i);
            String val;
            if (c == '"') {
                ParseResult valRes = readString(s, i);
                val = valRes.value;
                i = valRes.nextIndex;
            } else {
                int start = i;
                while (i < end && s.charAt(i) != ',' && s.charAt(i) != '}') {
                    i++;
                }
                val = s.substring(start, i).trim();
                if ("null".equals(val)) {
                    val = null;
                }
            }
            map.put(key, val);
        }
        return map;
    }

    private static int skipWhitespace(String s, int i, int end) {
        while (i < end && Character.isWhitespace(s.charAt(i))) {
            i++;
        }
        return i;
    }

    private static ParseResult readString(String s, int startQuote) {
        StringBuilder sb = new StringBuilder();
        int i = startQuote + 1;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char next = s.charAt(i + 1);
                switch (next) {
                    case '"' -> sb.append('"');
                    case '\\' -> sb.append('\\');
                    case '/' -> sb.append('/');
                    case 'b' -> sb.append('\b');
                    case 'f' -> sb.append('\f');
                    case 'n' -> sb.append('\n');
                    case 'r' -> sb.append('\r');
                    case 't' -> sb.append('\t');
                    case 'u' -> {
                        if (i + 5 < s.length()) {
                            String hex = s.substring(i + 2, i + 6);
                            sb.append((char) Integer.parseInt(hex, 16));
                            i += 4;
                        }
                    }
                    default -> sb.append(next);
                }
                i += 2;
            } else if (c == '"') {
                return new ParseResult(sb.toString(), i + 1);
            } else {
                sb.append(c);
                i++;
            }
        }
        throw new IllegalArgumentException("Unterminated string literal in JSON.");
    }

    public static String quote(String value) {
        if (value == null) return "null";
        StringBuilder sb = new StringBuilder("\"");
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        sb.append("\"");
        return sb.toString();
    }

    public static String formatNumber(double value) {
        if (value == Math.rint(value) && !Double.isInfinite(value)) {
            return String.valueOf((long) value);
        }
        return String.valueOf(value);
    }

    private record ParseResult(String value, int nextIndex) {}
}
