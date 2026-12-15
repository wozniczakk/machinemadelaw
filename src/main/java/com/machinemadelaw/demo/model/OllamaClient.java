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

import static java.nio.charset.StandardCharsets.UTF_8;

public class OllamaClient implements ModelClient {

    private static final Logger log = LoggerFactory.getLogger(OllamaClient.class);
    private static final Duration TIMEOUT = Duration.ofMinutes(5);

    private final HttpClient http;
    private final ObjectMapper mapper = JsonMapper.builder().build();
    private final String baseUrl;
    private final String model;
    private final Integer maxTokensOverride;
    private String modelVersion;

    /** maxTokensOverride: a higher limit for thinking models, whose reasoning counts toward it; null = as requested. */
    OllamaClient(HttpClient http, String baseUrl, String model, Integer maxTokensOverride) {
        this.http = http;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.model = model;
        this.maxTokensOverride = maxTokensOverride;
    }

    @Override
    public String provider() {
        return "ollama";
    }

    @Override
    public String model() {
        return model;
    }

    @Override
    public int maxTokens(int requested) {
        return maxTokensOverride != null ? maxTokensOverride : requested;
    }

    @Override
    public Answer ask(Prompt prompt) {
        String requestBody = mapper.writeValueAsString(buildChatRequest(prompt));
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/api/chat"))
                .timeout(TIMEOUT)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody, UTF_8))
                .build();

        Instant start = Instant.now();
        HttpResponse<String> response = send(request);
        long latencyMillis = Duration.between(start, Instant.now()).toMillis();

        if (response.statusCode() != 200) {
            throw new IllegalStateException("Ollama returned HTTP " + response.statusCode() + ": " + response.body());
        }

        JsonNode json = mapper.readTree(response.body());
        String text = json.path("message").path("content").asString();
        if ("length".equals(json.path("done_reason").asString())) {
            log.warn("{} answer to {} {} was cut off by the token limit", model, prompt.questionId(), prompt.language());
        }

        return new Answer(
                provider(),
                model,
                modelVersion(),
                start,
                latencyMillis,
                withoutThinking(text),
                response.body());
    }

    /** Thinking models may put their reasoning in <think> tags; only the answer is kept as text (the raw response keeps both). */
    static String withoutThinking(String text) {
        return text.replaceAll("(?s)<think>.*?</think>", "").strip();
    }

    ObjectNode buildChatRequest(Prompt prompt) {
        ObjectNode body = mapper.createObjectNode();
        body.put("model", model);
        body.put("stream", false);
        ObjectNode message = body.putArray("messages").addObject();
        message.put("role", "user");
        message.put("content", prompt.text());
        ObjectNode options = body.putObject("options");
        options.put("temperature", prompt.temperature());
        options.put("num_predict", prompt.maxTokens());
        return body;
    }

    /** Name plus digest from /api/tags, e.g. "mistral:latest@sha256:...". */
    String modelVersion() {
        if (modelVersion != null) {
            return modelVersion;
        }
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/api/tags"))
                .timeout(Duration.ofSeconds(30))
                .GET()
                .build();
        HttpResponse<String> response = send(request);
        String found = model;
        if (response.statusCode() == 200) {
            for (JsonNode m : mapper.readTree(response.body()).path("models")) {
                String name = m.path("name").asString();
                if (name.equals(model) || name.equals(model + ":latest")) {
                    found = name + "@" + m.path("digest").asString();
                    break;
                }
            }
        }
        modelVersion = found;
        return modelVersion;
    }

    private HttpResponse<String> send(HttpRequest request) {
        try {
            return http.send(request, HttpResponse.BodyHandlers.ofString(UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException("Could not reach Ollama at " + baseUrl + " - is it running?", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while calling Ollama", e);
        }
    }
}
