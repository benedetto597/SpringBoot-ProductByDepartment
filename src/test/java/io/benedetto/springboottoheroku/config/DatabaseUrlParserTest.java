package io.benedetto.springboottoheroku.config;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class DatabaseUrlParserTest {

    @Test
    void parsesNeonUrlWithEncodedCredentialsDefaultPortAndQueryFiltering() {
        String url = "postgresql://my%20user:p%40ss%3Aw%2Brd@ep-example-123.us-east-2.aws.neon.tech/neondb?sslmode=require&channel_binding=require";
        DatabaseUrlParser.ParsedDatabaseUrl parsed = DatabaseUrlParser.parse(url);

        assertEquals("jdbc:postgresql://ep-example-123.us-east-2.aws.neon.tech:5432/neondb?sslmode=require", parsed.getJdbcUrl());
        assertEquals("my user", parsed.getUsername());
        assertEquals("p@ss:w+rd", parsed.getPassword());
    }

    @Test
    void parsesPostgresUrlWithExplicitPort() {
        String url = "postgres://demo:secret@pg-host:5433/products";
        DatabaseUrlParser.ParsedDatabaseUrl parsed = DatabaseUrlParser.parse(url);

        assertEquals("jdbc:postgresql://pg-host:5433/products", parsed.getJdbcUrl());
        assertEquals("demo", parsed.getUsername());
        assertEquals("secret", parsed.getPassword());
    }

    @Test
    void passesThroughJdbcUrlWithoutCredentials() {
        String url = "jdbc:postgresql://localhost:5432/products?sslmode=prefer";
        DatabaseUrlParser.ParsedDatabaseUrl parsed = DatabaseUrlParser.parse(url);

        assertEquals(url, parsed.getJdbcUrl());
        assertNull(parsed.getUsername());
        assertNull(parsed.getPassword());
    }

    @Test
    void rejectsUnsupportedSchemeOrBlank() {
        assertThrows(IllegalArgumentException.class, () -> DatabaseUrlParser.parse(""));
        assertThrows(IllegalArgumentException.class, () -> DatabaseUrlParser.parse("http://localhost:5432/db"));
    }
}
