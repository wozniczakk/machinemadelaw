package com.machinemadelaw.demo.model;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.http.HttpClient;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.atomic.AtomicReference;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Runs against a fake Ollama server, so it needs no model and no network. */
class OllamaClientTest {

    private final ObjectMapper mapper = JsonMapper.builder().build();
    private final AtomicReference<String> lastChatBody = new AtomicReference<>();
    private final AtomicReference<String> replyContent = new AtomicReference<>();
    private HttpServer server;
    private OllamaClient client;

    @BeforeEach
    void startFakeOllama() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/api/chat", exchange -> {
            lastChatBody.set(new String(exchange.getRequestBody().readAllBytes(), UTF_8));
            ObjectNode reply = mapper.createObjectNode();
            reply.put("model", "mistral");
            reply.put("created_at", "2026-12-14T18:40:55Z");
            reply.putObject("message").put("role", "assistant").put("content", replyContent.get());
            reply.put("done", true);
            reply.put("eval_count", 217);
            byte[] out = mapper.writeValueAsBytes(reply);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, out.length);
            exchange.getResponseBody().write(out);
            exchange.close();
        });
        server.createContext("/api/tags", exchange -> {
            byte[] out = """
                    {"models":[{"name":"mistral:latest","digest":"abc123"}]}
                    """.getBytes(UTF_8);
            exchange.sendResponseHeaders(200, out.length);
            exchange.getResponseBody().write(out);
            exchange.close();
        });
        server.start();
        client = new OllamaClient(HttpClient.newHttpClient(), "http://localhost:" + server.getAddress().getPort(), "mistral", null);
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    @Test
    void sendsPromptWithFixedSettingsAndParsesAnswer() throws Exception {
        replyContent.set(" Yes, the GDPR can apply. ");

        Answer answer = client.ask(new Prompt("Q1", "en", "Does the GDPR apply to companies outside the EU?", 0.0, 512));

        assertEquals("Yes, the GDPR can apply.", answer.answerText());
        assertEquals("ollama", answer.provider());
        assertEquals("mistral:latest@abc123", answer.modelVersionReturned());
        assertTrue(answer.rawResponse().contains("eval_count"));

        JsonNode sent = mapper.readTree(lastChatBody.get());
        assertEquals("mistral", sent.path("model").asString());
        assertFalse(sent.path("stream").asBoolean());
        assertEquals("Does the GDPR apply to companies outside the EU?",
                sent.path("messages").get(0).path("content").asString());
        assertEquals(0.0, sent.path("options").path("temperature").asDouble());
        assertEquals(512, sent.path("options").path("num_predict").asInt());
    }

    @Test
    void dropsThinkingAndUsesHigherLimitForThinkingModels() throws Exception {
        replyContent.set("<think>\nThe user asks about Article 30.\n</think>\n\nYes, you need a record.");
        OllamaClient thinking = new OllamaClient(HttpClient.newHttpClient(), "http://localhost:" + server.getAddress().getPort(), "mistral", 8192);

        Prompt prompt = new Prompt("Q1", "en", "Question", 0.7, thinking.maxTokens(1024));
        Answer answer = thinking.ask(prompt);

        assertEquals("Yes, you need a record.", answer.answerText());
        assertEquals(8192, mapper.readTree(lastChatBody.get()).path("options").path("num_predict").asInt());
    }

    @Test
    void keepsPolishDiacriticsIntact() throws Exception {
        // Character test: this Polish pangram contains every Polish diacritic (ą ć ę ł ń ó ś ź ż).
        String polish = "Zażółć gęślą jaźń";
        replyContent.set(polish);

        Answer answer = client.ask(new Prompt("Q1", "pl", polish, 0.0, 512));

        assertEquals(polish, answer.answerText());
        assertEquals(polish, mapper.readTree(lastChatBody.get()).path("messages").get(0).path("content").asString());
    }
}
