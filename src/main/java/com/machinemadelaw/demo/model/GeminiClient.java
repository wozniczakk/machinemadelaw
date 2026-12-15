package com.machinemadelaw.demo.model;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static java.nio.charset.StandardCharsets.UTF_8;

/**
 * Gemini API, generateContent. The free tier allows few requests per minute and per day,
 * so calls are spaced out. Rate limits (429) and temporary overload (500, 503, 504)
 * are retried with backoff before giving up.
 */
public class GeminiClient implements ModelClient {

    private static final Logger log = LoggerFactory.getLogger(GeminiClient.class);
    public static final String DEFAULT_BASE_URL = "https://generativelanguage.googleapis.com";

    private final HttpClient http;
    private final ObjectMapper mapper = JsonMapper.builder().build();
    private final String baseUrl;
    private final String apiKey;
    private final String model;
    private final int maxOutputTokens;
    private final Duration minInterval;
    private final List<Duration> retryBackoff;
    private Instant lastCall = Instant.EPOCH;

    public GeminiClient(String apiKey, String model, int maxOutputTokens, Duration minInterval) {
        this(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build(), DEFAULT_BASE_URL,
                apiKey, model, maxOutputTokens, minInterval,
                List.of(Duration.ofSeconds(30), Duration.ofSeconds(60), Duration.ofSeconds(120)));
    }

    GeminiClient(HttpClient http, String baseUrl, String apiKey, String model, int maxOutputTokens,
                 Duration minInterval, List<Duration> retryBackoff) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalArgumentException("GEMINI_API_KEY is not set");
        }
        this.http = http;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.apiKey = apiKey;
        this.model = model;
        this.maxOutputTokens = maxOutputTokens;
        this.minInterval = minInterval;
        this.retryBackoff = retryBackoff;
    }

    @Override
    public String provider() {
        return "gemini";
    }

    @Override
    public String model() {
        return model;
    }

    @Override
    public int maxTokens(int requested) {
        return maxOutputTokens;
    }

    @Override
    public Answer ask(Prompt prompt) {
        HttpRequest request = HttpRequest.newBuilder(
                        URI.create(baseUrl + "/v1beta/models/" + model + ":generateContent"))
                .timeout(Duration.ofMinutes(5))
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(buildRequest(prompt)), UTF_8))
                .build();

        for (int attempt = 0; ; attempt++) {
            waitForSlot();
            Instant start = Instant.now();
            HttpResponse<String> response = send(request);
            long latencyMillis = Duration.between(start, Instant.now()).toMillis();

            if (isRetryable(response.statusCode())) {
                if (attempt >= retryBackoff.size()) {
                    throw new RateLimitException("Gemini still unavailable (HTTP " + response.statusCode()
                            + ") after " + attempt + " retries: " + response.body());
                }
                Duration wait = retryBackoff.get(attempt);
                log.warn("Gemini returned {}, retrying in {} s", response.statusCode(), wait.toSeconds());
                sleep(wait);
                continue;
            }
            if (response.statusCode() != 200) {
                throw new IllegalStateException("Gemini returned HTTP " + response.statusCode() + ": " + response.body());
            }
            return toAnswer(prompt, response.body(), start, latencyMillis);
        }
    }

    private static boolean isRetryable(int status) {
        return status == 429 || status == 500 || status == 503 || status == 504;
    }

    ObjectNode buildRequest(Prompt prompt) {
        ObjectNode body = mapper.createObjectNode();
        ObjectNode content = body.putArray("contents").addObject();
        content.put("role", "user");
        content.putArray("parts").addObject().put("text", prompt.text());
        ObjectNode config = body.putObject("generationConfig");
        config.put("temperature", prompt.temperature());
        // Separate from prompt.maxTokens(): thinking tokens may count toward Gemini's output limit.
        config.put("maxOutputTokens", maxOutputTokens);
        return body;
    }

    private Answer toAnswer(Prompt prompt, String body, Instant start, long latencyMillis) {
        JsonNode json = mapper.readTree(body);
        JsonNode candidate = json.path("candidates").path(0);
        StringBuilder text = new StringBuilder();
        for (JsonNode part : candidate.path("content").path("parts")) {
            if (!part.path("thought").asBoolean(false)) {
                text.append(part.path("text").asString());
            }
        }
        String finishReason = candidate.path("finishReason").asString();
        if (!"STOP".equals(finishReason)) {
            log.warn("Gemini answer to {} {} finished with {}", prompt.questionId(), prompt.language(), finishReason);
        }
        if (text.isEmpty()) {
            throw new IllegalStateException("Gemini returned no answer text for " + prompt.questionId() + " " + prompt.language() + ": " + body);
        }
        String version = json.path("modelVersion").asString(model);
        return new Answer(provider(), model, version, start, latencyMillis, text.toString().strip(), body);
    }

    private synchronized void waitForSlot() {
        Duration sinceLast = Duration.between(lastCall, Instant.now());
        if (sinceLast.compareTo(minInterval) < 0) {
            sleep(minInterval.minus(sinceLast));
        }
        lastCall = Instant.now();
    }

    private HttpResponse<String> send(HttpRequest request) {
        try {
            return http.send(request, HttpResponse.BodyHandlers.ofString(UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException("Could not reach Gemini API", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while calling Gemini", e);
        }
    }

    private static void sleep(Duration duration) {
        try {
            Thread.sleep(duration);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting", e);
        }
    }
}
