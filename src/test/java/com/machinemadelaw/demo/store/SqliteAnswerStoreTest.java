package com.machinemadelaw.demo.store;

import com.machinemadelaw.demo.model.Answer;
import com.machinemadelaw.demo.model.Prompt;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SqliteAnswerStoreTest {

    @TempDir
    Path dir;

    private static Prompt prompt(String language, String text) {
        return new Prompt("Q1", language, text, 0.7, 1024);
    }

    private static Answer answer(String text) {
        return new Answer("ollama", "mistral", "mistral:latest@abc",
                Instant.parse("2026-12-14T19:00:00Z"), 1200, text, "{}");
    }

    @Test
    void storesOneRowPerAnswer() throws Exception {
        Path db = dir.resolve("data/demo.db");
        try (AnswerStore store = new SqliteAnswerStore(db)) {
            store.append("run1", 1, prompt("en", "Do we need a record of processing?"), answer("Usually, yes."));
            store.append("run1", 2, prompt("en", "Do we need a record of processing?"), answer("Usually, yes."));
        }

        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + db);
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM answers ORDER BY repetition")) {
            assertTrue(rs.next());
            assertEquals("Q1", rs.getString("question_id"));
            assertEquals("Do we need a record of processing?", rs.getString("prompt"));
            assertEquals("Usually, yes.", rs.getString("answer_text"));
            assertEquals("mistral:latest@abc", rs.getString("model_version_returned"));
            assertTrue(rs.next());
            assertEquals(2, rs.getInt("repetition"));
        }
    }

    @Test
    void keepsPolishDiacriticsIntact() throws Exception {
        // Character test: this Polish pangram contains every Polish diacritic (ą ć ę ł ń ó ś ź ż).
        String polish = "Zażółć gęślą jaźń";
        Path db = dir.resolve("demo.db");
        try (AnswerStore store = new SqliteAnswerStore(db)) {
            store.append("run1", 1, prompt("pl", polish), answer(polish));
        }

        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + db);
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT prompt, answer_text FROM answers")) {
            assertTrue(rs.next());
            assertEquals(polish, rs.getString("prompt"));
            assertEquals(polish, rs.getString("answer_text"));
        }
    }

    @Test
    void knowsWhichAnswersAreAlreadyStored() {
        try (AnswerStore store = new SqliteAnswerStore(dir.resolve("demo.db"))) {
            store.append("run1", 1, prompt("en", "Question"), answer("Answer"));
            assertTrue(store.contains("run1", "ollama", "mistral", "Q1", "en", 1));
            assertFalse(store.contains("run1", "ollama", "mistral", "Q1", "en", 2));
            assertFalse(store.contains("run2", "ollama", "mistral", "Q1", "en", 1));
        }
    }

    @Test
    void refusesTheSameAnswerTwice() {
        try (AnswerStore store = new SqliteAnswerStore(dir.resolve("demo.db"))) {
            store.append("run1", 1, prompt("en", "Question"), answer("Answer"));
            assertThrows(IllegalStateException.class,
                    () -> store.append("run1", 1, prompt("en", "Question"), answer("Answer")));
        }
    }
}
