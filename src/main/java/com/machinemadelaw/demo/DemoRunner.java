package com.machinemadelaw.demo;

import com.machinemadelaw.demo.model.Answer;
import com.machinemadelaw.demo.model.GeminiClient;
import com.machinemadelaw.demo.model.ModelClient;
import com.machinemadelaw.demo.model.OllamaClients;
import com.machinemadelaw.demo.model.Prompt;
import com.machinemadelaw.demo.question.Question;
import com.machinemadelaw.demo.question.QuestionLoader;
import com.machinemadelaw.demo.store.AnswerStore;
import com.machinemadelaw.demo.store.SqliteAnswerStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Component
@ConditionalOnProperty(name = "demo.run", havingValue = "true")
public class DemoRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoRunner.class);

    @Value("${demo.run-id:}") private String runIdToResume;
    @Value("${demo.models}") private List<String> models;
    @Value("${demo.questions-file}") private String questionsFile;
    @Value("${demo.sqlite-file}") private String sqliteFile;
    @Value("${demo.languages}") private List<String> languages;
    @Value("${demo.repetitions}") private int repetitions;
    @Value("${demo.temperature}") private double temperature;
    @Value("${demo.max-tokens}") private int maxTokens;
    @Value("${demo.ollama.models}") private List<String> ollamaModels;
    @Value("${demo.gemini.api-key}") private String geminiApiKey;
    @Value("${demo.gemini.model}") private String geminiModel;
    @Value("${demo.gemini.max-output-tokens}") private int geminiMaxOutputTokens;
    @Value("${demo.gemini.min-interval-seconds}") private int geminiMinIntervalSeconds;

    @Autowired private OllamaClients ollamaClients;

    @Override
    public void run(String... args) {
        List<Question> questions = new QuestionLoader().load(Path.of(questionsFile));
        List<ModelClient> clients = models.stream().flatMap(name -> getClients(name).stream()).toList();

        String runId = runIdToResume.isBlank()
                ? Instant.now().truncatedTo(ChronoUnit.SECONDS).toString().replace(":", "-")
                : runIdToResume;
        try (AnswerStore store = new SqliteAnswerStore(Path.of(sqliteFile))) {
            runAll(runId, questions, clients, store);
        } catch (RuntimeException e) {
            log.error("Stopped", e);
            log.error("Answers so far are saved. To continue, run again with --demo.run-id={}", runId);
        }
    }

    private List<ModelClient> getClients(String type) {
        return switch (type.strip()) {
            case "ollama" -> ollamaModels.stream()
                    .map(model -> (ModelClient) ollamaClients.create(model))
                    .toList();
            case "gemini" -> List.of(new GeminiClient(geminiApiKey, geminiModel, geminiMaxOutputTokens,
                    Duration.ofSeconds(geminiMinIntervalSeconds)));
            default -> throw new IllegalArgumentException("Unknown model in demo.models: " + type);
        };
    }

    private void runAll(String runId, List<Question> questions, List<ModelClient> clients, AnswerStore store) {
        int total = questions.size() * languages.size() * clients.size() * repetitions;
        int done = 0;
        log.info("Run {}: {} questions x {} languages x {} models x {} repetitions = {} answers",
                runId, questions.size(), languages.size(), clients.size(), repetitions, total);

        for (ModelClient client : clients) {
            for (Question question : questions) {
                for (String language : languages) {
                    Prompt prompt = new Prompt(question.id(), language, question.prompt(language), temperature,
                            client.maxTokens(maxTokens));
                    for (int rep = 1; rep <= repetitions; rep++) {
                        done++;
                        if (store.contains(runId, client.provider(), client.model(), question.id(), language, rep)) {
                            log.info("[{}/{}] {} {} {} rep {} already stored, skipping", done, total,
                                    client.model(), question.id(), language, rep);
                            continue;
                        }
                        Answer answer = client.ask(prompt);
                        store.append(runId, rep, prompt, answer);
                        log.info("[{}/{}] {} {} {} rep {} ({} ms)", done, total, client.model(),
                                question.id(), language, rep, answer.latencyMillis());
                    }
                }
            }
        }
        log.info("Done. Run {} stored in {}", runId, store.file().toAbsolutePath());
    }
}
