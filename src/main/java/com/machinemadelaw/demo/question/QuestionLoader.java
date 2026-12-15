package com.machinemadelaw.demo.question;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.dataformat.yaml.YAMLMapper;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static java.nio.charset.StandardCharsets.UTF_8;

public class QuestionLoader {

    private record QuestionBank(List<Question> questions) {
    }

    private final ObjectMapper yaml = YAMLMapper.builder()
            .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
            .build();

    public List<Question> load(Path file) {
        try (Reader reader = Files.newBufferedReader(file, UTF_8)) {
            QuestionBank bank = yaml.readValue(reader, QuestionBank.class);
            if (bank.questions() == null || bank.questions().isEmpty()) {
                throw new IllegalStateException("No questions found in " + file);
            }
            return List.copyOf(bank.questions());
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + file, e);
        }
    }
}
