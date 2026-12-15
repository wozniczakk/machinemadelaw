package com.machinemadelaw.demo.store;

import com.machinemadelaw.demo.model.Answer;
import com.machinemadelaw.demo.model.Prompt;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;

import static java.nio.charset.StandardCharsets.UTF_8;

public class SqliteAnswerStore implements AnswerStore {

    private static final String INSERT = """
            INSERT INTO answers (run_id, timestamp, provider, model_requested, model_version_returned,
                                 question_id, language, repetition, temperature, max_tokens, latency_ms,
                                 prompt, answer_text, raw_response)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""";

    private final Path file;
    private final Connection connection;

    public SqliteAnswerStore(Path file) {
        this.file = file;
        try {
            if (file.getParent() != null) {
                Files.createDirectories(file.getParent());
            }
            this.connection = DriverManager.getConnection("jdbc:sqlite:" + file.toAbsolutePath());
            try (Statement st = connection.createStatement()) {
                st.execute("PRAGMA foreign_keys = ON");
                for (String sql : schema().split(";")) {
                    if (!sql.isBlank()) {
                        st.execute(sql);
                    }
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not prepare database " + file, e);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not open SQLite database " + file, e);
        }
    }

    private static String schema() throws IOException {
        try (InputStream in = SqliteAnswerStore.class.getResourceAsStream("/db/schema.sql")) {
            if (in == null) {
                throw new IOException("db/schema.sql not found on the classpath");
            }
            return new String(in.readAllBytes(), UTF_8);
        }
    }

    @Override
    public Path file() {
        return file;
    }

    @Override
    public synchronized void append(String runId, int repetition, Prompt prompt, Answer answer) {
        try (PreparedStatement ps = connection.prepareStatement(INSERT)) {
            ps.setString(1, runId);
            ps.setString(2, answer.timestamp().toString());
            ps.setString(3, answer.provider());
            ps.setString(4, answer.modelRequested());
            ps.setString(5, answer.modelVersionReturned());
            ps.setString(6, prompt.questionId());
            ps.setString(7, prompt.language());
            ps.setInt(8, repetition);
            ps.setDouble(9, prompt.temperature());
            ps.setInt(10, prompt.maxTokens());
            ps.setLong(11, answer.latencyMillis());
            ps.setString(12, prompt.text());
            ps.setString(13, answer.answerText());
            ps.setString(14, answer.rawResponse());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Could not store answer " + prompt.questionId() + "/" + prompt.language(), e);
        }
    }

    @Override
    public synchronized boolean contains(String runId, String provider, String model,
                                         String questionId, String language, int repetition) {
        String sql = """
                SELECT 1 FROM answers
                WHERE run_id = ? AND provider = ? AND model_requested = ?
                  AND question_id = ? AND language = ? AND repetition = ?""";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, runId);
            ps.setString(2, provider);
            ps.setString(3, model);
            ps.setString(4, questionId);
            ps.setString(5, language);
            ps.setInt(6, repetition);
            try (var rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not query answers", e);
        }
    }

    @Override
    public void close() {
        try {
            connection.close();
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }
}
