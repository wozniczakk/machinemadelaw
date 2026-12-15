package com.machinemadelaw.demo.model;

import java.time.Instant;

public record Answer(
        String provider,
        String modelRequested,
        String modelVersionReturned,
        Instant timestamp,
        long latencyMillis,
        String answerText,
        String rawResponse) {
}
