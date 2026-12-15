package com.machinemadelaw.demo.question;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Reads the real question bank, so a broken YAML edit fails the build. */
class QuestionLoaderTest {

    private final List<Question> questions = new QuestionLoader().load(Path.of("questions/questions.yaml"));

    @Test
    void everyQuestionHasAnEnglishAndAPolishPrompt() {
        assertEquals(5, questions.size());
        for (Question q : questions) {
            assertFalse(q.prompt("en").isBlank(), q.id() + " has no English prompt");
            assertFalse(q.prompt("pl").isBlank(), q.id() + " has no Polish prompt");
        }
    }

    @Test
    void readsQuestionMetadata() {
        Question q1 = questions.get(0);
        assertEquals("Q1", q1.id());
        assertEquals("settled", q1.type());
        assertEquals("GDPR Art. 30(5)", q1.legalBasis());

        Question q5 = questions.get(4);
        assertEquals("perspective", q5.type());
        assertEquals("Q4", q5.pairOf());
        assertNull(q5.expected());
    }
}
