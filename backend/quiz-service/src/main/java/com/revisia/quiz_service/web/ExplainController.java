package com.revisia.quiz_service.web;

import com.revisia.quiz_service.client.AiClient;
import com.revisia.quiz_service.dto.AttemptDtos.ExplainContext;
import com.revisia.quiz_service.service.AttemptService;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;

@RestController
public class ExplainController {

    private final AttemptService attempts;
    private final AiClient ai;

    public ExplainController(AttemptService attempts, AiClient ai) {
        this.attempts = attempts;
        this.ai = ai;
    }

    /** Explication d'une question, envoyée morceau par morceau (Server-Sent Events). */
    @GetMapping(value = "/api/attempts/{attemptId}/questions/{questionId}/explain",
                produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter explain(@PathVariable Long attemptId, @PathVariable Long questionId,
                              @AuthenticationPrincipal Jwt jwt) {
        Long studentId = ((Number) jwt.getClaim("userId")).longValue();
        ExplainContext ctx = attempts.explainContext(attemptId, questionId, studentId);

        SseEmitter emitter = new SseEmitter(120_000L);    // connexion ouverte 2 min max

        ai.explain(ctx.question(), ctx.correctAnswer(), ctx.studentAnswer(),
            // chaque morceau reçu en gRPC est renvoyé tout de suite au navigateur
            chunk -> {
                try {
                    emitter.send(SseEmitter.event().name("chunk")
                            .data(Map.of("text", chunk), MediaType.APPLICATION_JSON));
                } catch (IOException e) {
                    emitter.completeWithError(e);
                }
            },
            // fin du flux
            () -> {
                try { emitter.send(SseEmitter.event().name("done").data("fin")); }
                catch (IOException ignored) { }
                emitter.complete();
            },
            emitter::completeWithError);

        return emitter;   // Spring garde la connexion HTTP ouverte
    }
}