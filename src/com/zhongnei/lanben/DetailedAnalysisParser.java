package com.zhongnei.lanben;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;

/** Pure-Java parser for the escaped question-id/detail TSV asset. */
final class DetailedAnalysisParser {
    private static final int BUFFER_SIZE = 32 * 1024;

    private DetailedAnalysisParser() {
    }

    /**
     * Parses the complete asset. Invalid numbers or an incomplete data set invalidate the load,
     * allowing the UI to retain the short analysis instead of showing partial detailed content.
     */
    static Map<Integer, String> parse(Reader input, int expectedCount) throws IOException {
        BufferedReader reader = input instanceof BufferedReader
                ? (BufferedReader) input : new BufferedReader(input, BUFFER_SIZE);
        int initialCapacity = Math.max(16, (expectedCount * 4 / 3) + 1);
        Map<Integer, String> result = new HashMap<>(initialCapacity);
        String line;
        while ((line = reader.readLine()) != null) {
            int separator = line.indexOf('\t');
            if (separator <= 0) {
                continue;
            }
            final int id;
            try {
                id = parseId(line, separator);
            } catch (NumberFormatException error) {
                return null;
            }
            String value = unescape(line.substring(separator + 1));
            if (!value.isEmpty()) {
                result.put(id, value);
            }
        }
        return result.size() == expectedCount ? result : null;
    }

    private static int parseId(String line, int end) {
        int value = 0;
        for (int i = 0; i < end; i++) {
            char c = line.charAt(i);
            if (c < '0' || c > '9') {
                throw new NumberFormatException("Invalid question id");
            }
            int digit = c - '0';
            if (value > (Integer.MAX_VALUE - digit) / 10) {
                throw new NumberFormatException("Question id overflow");
            }
            value = value * 10 + digit;
        }
        return value;
    }

    static String unescape(String value) {
        StringBuilder result = new StringBuilder(value.length());
        int i = 0;
        while (i < value.length()) {
            char c = value.charAt(i);
            if (c != '\\' || i + 1 >= value.length()) {
                result.append(c);
            } else {
                char escaped = value.charAt(++i);
                switch (escaped) {
                    case '\\':
                        result.append('\\');
                        break;
                    case 'n':
                        result.append('\n');
                        break;
                    case 'r':
                        result.append('\r');
                        break;
                    case 't':
                        result.append('\t');
                        break;
                    default:
                        result.append(escaped);
                        break;
                }
            }
            i++;
        }
        return result.toString();
    }
}
