package com.machinemadelaw.demo.model;

/** No system prompt, so models answer as they do for ordinary users. */
public record Prompt(String questionId, String language, String text, double temperature, int maxTokens) {
}
