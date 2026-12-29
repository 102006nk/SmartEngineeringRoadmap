package com.smartengineering.backend.ai.service;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HttpResourceUrlVerifierTest {

    private HttpServer server;
    private String baseUrl;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/ok", exchange -> {
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
        });
        server.createContext("/missing", exchange -> {
            exchange.sendResponseHeaders(404, -1);
            exchange.close();
        });
        server.createContext("/head-fallback", exchange -> {
            if ("HEAD".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(405, -1);
            } else {
                exchange.getResponseHeaders().add("Content-Range", "bytes 0-0/1");
                exchange.sendResponseHeaders(206, 1);
                exchange.getResponseBody().write(new byte[]{1});
            }
            exchange.close();
        });
        server.createContext("/redirect", exchange -> {
            exchange.getResponseHeaders().add("Location", "/ok");
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });
        server.createContext("/offsite-redirect", exchange -> {
            exchange.getResponseHeaders().add("Location", "https://evil.example.org/");
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void checksReachabilityHandlesFallbackAndRestrictsRedirects() throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        HttpResourceUrlVerifier verifier = new HttpResourceUrlVerifier(
                client,
                uri -> uri != null && "127.0.0.1".equals(uri.getHost()));

        assertTrue(check(verifier, "/ok"));
        assertFalse(check(verifier, "/missing"));
        assertTrue(check(verifier, "/head-fallback"));
        assertTrue(check(verifier, "/redirect"));
        assertFalse(check(verifier, "/offsite-redirect"));
    }

    @Test
    void productionAllowlistRequiresExactApprovedHttpsHosts() {
        HttpResourceUrlVerifier verifier = new HttpResourceUrlVerifier(HttpClient.newHttpClient());

        assertTrue(verifier.supports(URI.create("https://www.youtube.com/watch?v=abc")));
        assertTrue(verifier.supports(URI.create("https://www.w3schools.com/java/")));
        assertTrue(verifier.supports(URI.create("https://developer.mozilla.org/en-US/docs/Web/JavaScript")));
        assertTrue(verifier.supports(URI.create("https://www.edx.org/learn")));
        assertTrue(verifier.supports(URI.create("https://books.google.com/books?q=java")));
        assertTrue(verifier.supports(URI.create("https://www.codewars.com/kata/")));
        assertTrue(verifier.supports(URI.create("https://exercism.org/tracks/java")));
        assertTrue(verifier.supports(URI.create("https://codingbat.com/java")));
        assertTrue(verifier.supports(URI.create("https://www.khanacademy.org/")));
        assertTrue(verifier.supports(URI.create("https://phet.colorado.edu/")));
        assertTrue(verifier.supports(URI.create("https://brilliant.org/")));
        assertFalse(verifier.supports(URI.create("https://evil.youtube.com/watch?v=abc")));
        assertFalse(verifier.supports(URI.create("http://www.youtube.com/watch?v=abc")));
        assertFalse(verifier.supports(URI.create("https://www.youtube.com:8443/watch?v=abc")));
        assertFalse(verifier.supports(URI.create("https://user@www.youtube.com/watch?v=abc")));
    }

    @Test
    void unavailableHostIsNotReportedAsVerified() throws Exception {
        HttpResourceUrlVerifier verifier = new HttpResourceUrlVerifier(
                HttpClient.newHttpClient(),
                uri -> uri != null && "127.0.0.1".equals(uri.getHost()));
        server.stop(0);

        assertFalse(verifier.verify(URI.create(baseUrl + "/ok")).get(5, TimeUnit.SECONDS));
    }

    private boolean check(HttpResourceUrlVerifier verifier, String path) throws Exception {
        return verifier.verify(URI.create(baseUrl + path)).get(5, TimeUnit.SECONDS);
    }
}
