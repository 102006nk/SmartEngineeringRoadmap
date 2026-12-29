package com.smartengineering.backend.ai.service;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.logging.Logger;

@Component
@Profile("!roadmap")
public final class HttpResourceUrlVerifier implements ResourceUrlVerifier {

    private static final Logger LOGGER =
            Logger.getLogger(HttpResourceUrlVerifier.class.getName());
    private static final int MAX_REDIRECTS = 3;
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(3);
    private static final Duration TOTAL_TIMEOUT = Duration.ofSeconds(4);
    private static final Set<String> APPROVED_HOSTS = Set.of(
            "youtube.com", "www.youtube.com", "youtu.be",
            "leetcode.com", "www.leetcode.com",
            "hackerrank.com", "www.hackerrank.com",
            "geeksforgeeks.org", "www.geeksforgeeks.org",
            "coursera.org", "www.coursera.org",
            "books.google.com",
            "freecodecamp.org", "www.freecodecamp.org",
            "udemy.com", "www.udemy.com",
            "github.com", "www.github.com", "skills.github.com", "docs.github.com",
            "dev.java", "docs.oracle.com", "docs.python.org", "docs.spring.io",
            "developer.mozilla.org", "learn.microsoft.com", "docs.microsoft.com",
            "ocw.mit.edu", "nptel.ac.in", "www.nptel.ac.in",
            "sqlbolt.com", "www.sqlbolt.com", "w3schools.com", "www.w3schools.com",
            "khanacademy.org", "www.khanacademy.org", "git-scm.com", "www.git-scm.com",
            "edx.org", "www.edx.org",
            "codewars.com", "www.codewars.com",
            "exercism.org", "www.exercism.org",
            "codingbat.com", "www.codingbat.com",
            "phet.colorado.edu", "brilliant.org", "www.brilliant.org"
    );

    private final HttpClient httpClient;
    private final Predicate<URI> allowedUri;

    @Autowired
    public HttpResourceUrlVerifier(
            @Qualifier("geminiHttpClient") HttpClient httpClient) {
        this(httpClient, HttpResourceUrlVerifier::isApprovedHttpsUri);
    }

    HttpResourceUrlVerifier(HttpClient httpClient, Predicate<URI> allowedUri) {
        this.httpClient = httpClient;
        this.allowedUri = allowedUri;
    }

    @Override
    public boolean supports(URI uri) {
        if (uri == null
                || uri.getRawUserInfo() != null
                || uri.getRawFragment() != null
                || uri.getHost() == null
                || uri.toString().length() > 500) {
            return false;
        }
        return allowedUri.test(uri);
    }

    @Override
    public CompletableFuture<Boolean> verify(URI uri) {
        if (!supports(uri)) {
            return CompletableFuture.completedFuture(false);
        }
        return check(uri, 0, true)
                .orTimeout(TOTAL_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS)
                .exceptionally(exception -> {
                    LOGGER.log(Level.FINE, "Learning resource URL check did not complete.");
                    return false;
                });
    }

    private CompletableFuture<Boolean> check(URI uri, int redirects, boolean useHead) {
        HttpRequest.Builder request = HttpRequest.newBuilder(uri)
                .timeout(REQUEST_TIMEOUT)
                .header("Accept", "*/*");
        if (useHead) {
            request.method("HEAD", HttpRequest.BodyPublishers.noBody());
        } else {
            request.header("Range", "bytes=0-0").GET();
        }

        return httpClient.sendAsync(request.build(), HttpResponse.BodyHandlers.discarding())
                .thenCompose(response -> {
                    int status = response.statusCode();
                    if (isRedirect(status)) {
                        if (redirects >= MAX_REDIRECTS) {
                            return CompletableFuture.completedFuture(false);
                        }
                        Optional<String> location = response.headers().firstValue("location");
                        if (location.isEmpty()) {
                            return CompletableFuture.completedFuture(false);
                        }
                        URI redirect = uri.resolve(location.get());
                        if (!supports(redirect)) {
                            return CompletableFuture.completedFuture(false);
                        }
                        return check(redirect, redirects + 1, true);
                    }
                    if (useHead && (status == 405 || status == 501)) {
                        return check(uri, redirects, false);
                    }
                    return CompletableFuture.completedFuture(status >= 200 && status < 300);
                });
    }

    private static boolean isApprovedHttpsUri(URI uri) {
        if (!"https".equalsIgnoreCase(uri.getScheme())
                || (uri.getPort() != -1 && uri.getPort() != 443)
                || uri.getHost() == null) {
            return false;
        }
        return APPROVED_HOSTS.contains(uri.getHost().toLowerCase(Locale.ROOT));
    }

    private static boolean isRedirect(int status) {
        return status == 301 || status == 302 || status == 303
                || status == 307 || status == 308;
    }
}
