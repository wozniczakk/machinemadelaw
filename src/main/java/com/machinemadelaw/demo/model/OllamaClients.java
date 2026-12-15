package com.machinemadelaw.demo.model;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;

/** Creates one client per local model; all share the HTTP client and the Ollama settings. */
@Component
public class OllamaClients {

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    @Value("${demo.ollama.url}") private String url;
    @Value("${demo.ollama.thinking-models:}") private List<String> thinkingModels;
    @Value("${demo.ollama.thinking-max-tokens}") private int thinkingMaxTokens;

    public OllamaClient create(String model) {
        return new OllamaClient(http, url, model, thinkingModels.contains(model) ? thinkingMaxTokens : null);
    }
}
