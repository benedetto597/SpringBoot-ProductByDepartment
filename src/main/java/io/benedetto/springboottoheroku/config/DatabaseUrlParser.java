package io.benedetto.springboottoheroku.config;

import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class DatabaseUrlParser {

    private static final int DEFAULT_POSTGRES_PORT = 5432;

    private static final Set<String> ALLOWED_PGJDBC_PARAMS = Set.of(
        "ssl",
        "sslmode",
        "sslrootcert",
        "sslcert",
        "sslkey",
        "sslpassword",
        "sslfactory",
        "currentschema",
        "options",
        "connecttimeout",
        "sockettimeout",
        "tcpkeepalive",
        "rewritebatchedinserts",
        "preparethreshold",
        "applicationname"
    );

    private DatabaseUrlParser() {
    }

    public static final class ParsedDatabaseUrl {
        private final String jdbcUrl;
        private final String username;
        private final String password;

        public ParsedDatabaseUrl(String jdbcUrl, String username, String password) {
            this.jdbcUrl = jdbcUrl;
            this.username = username;
            this.password = password;
        }

        public String getJdbcUrl() {
            return jdbcUrl;
        }

        public String getUsername() {
            return username;
        }

        public String getPassword() {
            return password;
        }
    }

    public static ParsedDatabaseUrl parse(String rawUrl) {
        if (rawUrl == null || rawUrl.trim().isEmpty()) {
            throw new IllegalArgumentException("DATABASE_URL must not be blank");
        }
        String trimmed = rawUrl.trim();
        if (trimmed.regionMatches(true, 0, "jdbc:", 0, 5)) {
            return new ParsedDatabaseUrl(trimmed, null, null);
        }

        URI uri;
        try {
            uri = new URI(trimmed);
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("Invalid DATABASE_URL format");
        }

        String scheme = uri.getScheme();
        if (scheme == null || (!scheme.equalsIgnoreCase("postgres") && !scheme.equalsIgnoreCase("postgresql"))) {
            throw new IllegalArgumentException("Unsupported DATABASE_URL scheme");
        }

        String host = uri.getHost();
        if (host == null || host.isEmpty()) {
            throw new IllegalArgumentException("DATABASE_URL is missing host");
        }

        int port = uri.getPort() > 0 ? uri.getPort() : DEFAULT_POSTGRES_PORT;
        String path = uri.getRawPath();
        if (path == null || path.isEmpty() || path.equals("/")) {
            throw new IllegalArgumentException("DATABASE_URL is missing database name");
        }

        String username = null;
        String password = null;
        String rawUserInfo = uri.getRawUserInfo();
        if (rawUserInfo != null && !rawUserInfo.isEmpty()) {
            int colonIdx = rawUserInfo.indexOf(':');
            if (colonIdx >= 0) {
                username = percentDecode(rawUserInfo.substring(0, colonIdx));
                password = percentDecode(rawUserInfo.substring(colonIdx + 1));
            } else {
                username = percentDecode(rawUserInfo);
            }
        }

        StringBuilder jdbc = new StringBuilder();
        jdbc.append("jdbc:postgresql://").append(host).append(':').append(port).append(path);

        String rawQuery = uri.getRawQuery();
        if (rawQuery != null && !rawQuery.isEmpty()) {
            List<String> kept = new ArrayList<>();
            for (String pair : rawQuery.split("&")) {
                if (pair.isEmpty()) {
                    continue;
                }
                int eqIdx = pair.indexOf('=');
                String key = eqIdx >= 0 ? pair.substring(0, eqIdx) : pair;
                String normalizedKey = percentDecode(key).toLowerCase(Locale.ROOT);
                if (ALLOWED_PGJDBC_PARAMS.contains(normalizedKey)) {
                    kept.add(pair);
                }
            }
            if (!kept.isEmpty()) {
                jdbc.append('?').append(String.join("&", kept));
            }
        }

        return new ParsedDatabaseUrl(jdbc.toString(), username, password);
    }

    static String percentDecode(String input) {
        if (input == null || input.indexOf('%') < 0) {
            return input;
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream(input.length());
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c == '%' && i + 2 < input.length()) {
                int hi = Character.digit(input.charAt(i + 1), 16);
                int lo = Character.digit(input.charAt(i + 2), 16);
                if (hi >= 0 && lo >= 0) {
                    out.write((hi << 4) + lo);
                    i += 2;
                    continue;
                }
            }
            byte[] utf8 = String.valueOf(c).getBytes(StandardCharsets.UTF_8);
            out.write(utf8, 0, utf8.length);
        }
        return out.toString(StandardCharsets.UTF_8);
    }
}
