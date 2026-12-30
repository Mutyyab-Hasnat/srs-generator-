package com.srsgen.llm;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

final class Http {
    private static final HttpClient CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).build();

    private Http() { }

    /** POSTs JSON; retries twice on HTTP 429 (rate limit) using the Retry-After header. */
    static String post(String url, String body, String... headers) throws IOException {
        for (int attempt = 0; ; attempt++) {
            HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(120)).header("Content-Type", "application/json");
            for (int i = 0; i + 1 < headers.length; i += 2) b.header(headers[i], headers[i + 1]);
            HttpResponse<String> r;
            try {
                r = CLIENT.send(b.POST(HttpRequest.BodyPublishers.ofString(body)).build(),
                        HttpResponse.BodyHandlers.ofString());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("Request interrupted", e);
            }
            int code = r.statusCode();
            if (code == 429 && attempt < 2) { sleep(retryAfter(r)); continue; }
            if (code / 100 != 2) {
                String t = r.body();
                throw new IOException("HTTP " + code + ": " + (t.length() > 300 ? t.substring(0, 300) : t));
            }
            return r.body();
        }
    }

    private static long retryAfter(HttpResponse<String> r) {
        try {
            return (long) Math.min(25, Math.ceil(Double.parseDouble(r.headers().firstValue("retry-after").orElse("10"))));
        } catch (NumberFormatException e) {
            return 10;
        }
    }

    private static void sleep(long seconds) throws IOException {
        try {
            Thread.sleep(seconds * 1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted", e);
        }
    }
}
