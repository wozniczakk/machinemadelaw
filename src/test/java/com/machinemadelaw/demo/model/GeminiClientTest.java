package com.machinemadelaw.demo.model;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Runs against a fake Gemini server, so it uses none of the free-tier quota. */
class GeminiClientTest {

    private static final String OK_REPLY = """
            {"candidates":[{"content":{"role":"model","parts":[
                {"text":"Let me think about Article 30(5).","thought":true},
                {"text":" Yes, you need a record of processing activities. "}]},
              "finishReason":"STOP"}],
             "usageMetadata":{"thoughtsTokenCount":120,"candidatesTokenCount":40},
             "modelVersion":"gemini-4-hydrogen-001"}
            """;

    private final Deque<int[]> statuses = new ArrayDeque<>();
    private final AtomicReference<String> lastBody = new AtomicReference<>();
    private final AtomicReference<String> lastKey = new AtomicReference<>();
    private final AtomicReference<String> lastPath = new AtomicReference<>();
    private HttpServer server;

    @BeforeEach
    void startFakeGemini() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            lastPath.set(exchange.getRequestURI().getPath());
            lastKey.set(exchange.getRequestHeaders().getFirst("x-goog-api-key"));
            lastBody.set(new String(exchange.getRequestBody().readAllBytes(), UTF_8));
            int status = statuses.isEmpty() ? 200 : statuses.poll()[0];
            byte[] out = (status == 200 ? OK_REPLY : "{\"error\":{\"code\":429}}").getBytes(UTF_8);
            exchange.sendResponseHeaders(status, out.length);
            exchange.getResponseBody().write(out);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private GeminiClient client(List<Duration> backoff) {
        return new GeminiClient(HttpClient.newHttpClient(), "http://localhost:" + server.getAddress().getPort(),
                "test-key", "gemini-4-hydrogen", 8192, Duration.ZERO, backoff);
    }

    private static Prompt prompt() {
        return new Prompt("Q1", "en", "Do we need a record of processing activities?", 0.7, 1024);
    }

    @Test
    void sendsRequestAndKeepsOnlyTheAnswerNotTheThoughts() throws Exception {
        Answer answer = client(List.of()).ask(prompt());

        assertEquals("Yes, you need a record of processing activities.", answer.answerText());
        assertEquals("gemini-4-hydrogen-001", answer.modelVersionReturned());
        assertEquals("/v1beta/models/gemini-4-hydrogen:generateContent", lastPath.get());
        assertEquals("test-key", lastKey.get());

        JsonNode sent = JsonMapper.builder().build().readTree(lastBody.get());
        assertEquals("Do we need a record of processing activities?",
                sent.path("contents").get(0).path("parts").get(0).path("text").asString());
        assertEquals(0.7, sent.path("generationConfig").path("temperature").asDouble());
        assertEquals(8192, sent.path("generationConfig").path("maxOutputTokens").asInt());
    }

    @Test
    void retriesAfterRateLimit() {
        statuses.add(new int[]{429});

        Answer answer = client(List.of(Duration.ZERO)).ask(prompt());

        assertEquals("Yes, you need a record of processing activities.", answer.answerText());
    }

    @Test
    void retriesWhenTheModelIsOverloaded() {
        statuses.add(new int[]{503});

        Answer answer = client(List.of(Duration.ZERO)).ask(prompt());

        assertEquals("Yes, you need a record of processing activities.", answer.answerText());
    }

    @Test
    void givesUpWhenRateLimitPersists() {
        statuses.add(new int[]{429});
        statuses.add(new int[]{429});

        assertThrows(RateLimitException.class, () -> client(List.of(Duration.ZERO)).ask(prompt()));
    }
}
