package com.machinemadelaw.demo.store;

import com.machinemadelaw.demo.model.Answer;
import com.machinemadelaw.demo.model.Prompt;

import java.nio.file.Path;

public interface AnswerStore extends AutoCloseable {

    void append(String runId, int repetition, Prompt prompt, Answer answer);

    boolean contains(String runId, String provider, String model, String questionId, String language, int repetition);

    Path file();

    @Override
    void close();
}
