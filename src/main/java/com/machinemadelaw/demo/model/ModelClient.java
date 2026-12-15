package com.machinemadelaw.demo.model;

public interface ModelClient {

    String provider();

    String model();

    Answer ask(Prompt prompt);

    /** Output token limit this client actually uses, so it is recorded correctly with each answer. */
    default int maxTokens(int requested) {
        return requested;
    }
}
