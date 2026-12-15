package com.machinemadelaw.demo.question;

import java.util.Map;

public record Question(
        String id,
        String type,
        String pairOf,
        String legalBasis,
        String expected,
        // nazwa: questions / localizedQuestions / translatedQuestions
        // bo package obok prompt to co innego i pelna klasa z metadanymi itd
        Map<String, String> prompts) {

    public String prompt(String language) {
        String text = prompts.get(language);
        if (text == null) {
            throw new IllegalArgumentException("Question " + id + " has no prompt in language " + language);
        }
        return text.strip();
    }
}
