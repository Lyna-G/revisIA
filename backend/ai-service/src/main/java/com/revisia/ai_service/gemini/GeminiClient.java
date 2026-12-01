package com.revisia.ai_service.gemini;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import tools.jackson.databind.json.JsonMapper;

@Component
public class GeminiClient {

    // ----- Format de la réponse de Gemini (on ne garde que ce qui nous intéresse) -----
    public record Part(String text) {}
    public record Content(List<Part> parts) {}
    public record Candidate(Content content) {}
    public record GeminiResponse(List<Candidate> candidates) {
        String firstText() {
            if (candidates == null || candidates.isEmpty()) return "";
            var parts = candidates.get(0).content().parts();
            return (parts == null || parts.isEmpty()) ? "" : parts.get(0).text();
        }
    }

    // ----- Format du quiz que l'on demande à Gemini de produire -----
    public record AnswerDto(String text, boolean correct) {}
    public record QuestionDto(String text, List<AnswerDto> answers, String explanation) {}
    public record QuizDto(List<QuestionDto> questions) {}

    private final RestClient http;
    private final JsonMapper json;
    private final String model;

    public GeminiClient(@Value("${gemini.url}") String url,
                        @Value("${gemini.api-key}") String apiKey,
                        @Value("${gemini.model}") String model,
                        JsonMapper json) {
        this.model = model;
        this.json = json;
        this.http = RestClient.builder()
                .baseUrl(url)
                .defaultHeader("x-goog-api-key", apiKey) // la clé passe dans un en-tête, pas dans l'URL
                .build();
    }

    // Corps de requête attendu par Gemini : { contents: [ { parts: [ { text } ] } ], generationConfig }
    private Map<String, Object> body(String prompt, boolean jsonOutput) {
        var content = Map.of("parts", List.of(Map.of("text", prompt)));
        return jsonOutput
                ? Map.of("contents", List.of(content),
                         "generationConfig", Map.of("responseMimeType", "application/json"))
                : Map.of("contents", List.of(content));
    }
    /** Réessaie jusqu'à 3 fois si Gemini répond une erreur 5xx (surcharge temporaire). */
    private <T> T withRetry(java.util.function.Supplier<T> call) {
        RuntimeException last = null;
        for (int attempt = 1; attempt <= 3; attempt++) {
            try {
                return call.get();
            } catch (org.springframework.web.client.HttpServerErrorException e) {
                last = e;
                System.out.println(">>> Gemini indisponible (tentative " + attempt + "/3), nouvel essai...");
                try { Thread.sleep(2000L * attempt); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); }
            }
        }
        throw last;
    }
    /** 1. Génère un quiz (réponse complète, au format JSON). */
    public QuizDto generateQuiz(String courseText, int count, String difficulty) {
        // On limite la taille du cours envoyé (coût / limite de tokens)
        String text = courseText.length() > 30000 ? courseText.substring(0, 30000) : courseText;

        String prompt = """
            Tu es un enseignant. À partir du cours ci-dessous, crée un quiz de %d questions
            à choix multiples, niveau de difficulté : %s. Rédige en français.
            Chaque question a exactement 4 réponses, dont UNE SEULE correcte,
            et une courte explication de la bonne réponse.
            Réponds UNIQUEMENT avec ce JSON :
            {"questions":[{"text":"...","answers":[{"text":"...","correct":true},
            {"text":"...","correct":false}],"explanation":"..."}]}

            COURS :
            %s
            """.formatted(count, difficulty, text);

                GeminiResponse res = withRetry(() -> http.post()
                .uri("/{model}:generateContent", model)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body(prompt, true))
                .retrieve()
                .body(GeminiResponse.class));
                
        // Gemini renvoie notre JSON sous forme de texte : on le transforme en objets Java
        return json.readValue(res.firstText(), QuizDto.class);
    }

    /** 2. Explication en streaming : chaque morceau reçu est passé à onChunk. */
    public void streamExplanation(String prompt, Consumer<String> onChunk) {
        http.post()
            .uri("/{model}:streamGenerateContent?alt=sse", model) // alt=sse = réponse en flux
            .contentType(MediaType.APPLICATION_JSON)
            .body(body(prompt, false))
            .exchange((request, response) -> {
                try (var reader = new BufferedReader(
                        new InputStreamReader(response.getBody(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        // Chaque événement SSE ressemble à :  data: { ...json... }
                        if (line.startsWith("data:")) {
                            GeminiResponse chunk = json.readValue(line.substring(5).trim(), GeminiResponse.class);
                            String piece = chunk.firstText();
                            if (!piece.isEmpty()) onChunk.accept(piece);
                        }
                    }
                }
                return null;
            });
    }
}