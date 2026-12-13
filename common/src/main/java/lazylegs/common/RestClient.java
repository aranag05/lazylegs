package lazylegs.common;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Απλός client για κλήσεις REST προς άλλα υποσυστήματα, με JSON.
 * Χρησιμοποιεί τον HttpClient που είναι ενσωματωμένος στη Java.
 */
public class RestClient {

    private static final Duration TIMEOUT = Duration.ofSeconds(2);

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();

    /** GET και ανάγνωση της απάντησης ως type. */
    public <T> T get(String url, Class<T> type) {
        return send(HttpRequest.newBuilder(URI.create(url)).GET(), type);
    }

    /** POST με σώμα JSON. Αν type είναι null, η απάντηση αγνοείται. */
    public <T> T post(String url, Object body, Class<T> type) {
        return send(HttpRequest.newBuilder(URI.create(url))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(Json.write(body))), type);
    }

    /** PUT με σώμα JSON. Αν type είναι null, η απάντηση αγνοείται. */
    public <T> T put(String url, Object body, Class<T> type) {
        return send(HttpRequest.newBuilder(URI.create(url))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(Json.write(body))), type);
    }

    private <T> T send(HttpRequest.Builder builder, Class<T> type) {
        HttpRequest request = builder.timeout(TIMEOUT).build();
        HttpResponse<String> response;
        try {
            response = http.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw new RestException(0, null, "No response from " + request.uri() + ": " + e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RestException(0, null, "Interrupted while calling " + request.uri());
        }
        if (response.statusCode() >= 400) {
            ApiError error = null;
            try {
                error = Json.readLenient(response.body(), ApiError.class);
            } catch (IllegalArgumentException ignored) {
                // το σώμα δεν ήταν ApiError
            }
            throw new RestException(response.statusCode(), error,
                    request.method() + " " + request.uri() + " -> " + response.statusCode());
        }
        if (type == null || response.body() == null || response.body().isBlank()) {
            return null;
        }
        return Json.readLenient(response.body(), type);
    }
}
