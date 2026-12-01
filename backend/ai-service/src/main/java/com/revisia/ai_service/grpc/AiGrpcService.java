package com.revisia.ai_service.grpc;

import com.revisia.ai.grpc.*;
import com.revisia.ai_service.gemini.GeminiClient;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.springframework.stereotype.Service;

@Service
public class AiGrpcService extends AiServiceGrpc.AiServiceImplBase {

    private final GeminiClient gemini;

    public AiGrpcService(GeminiClient gemini) { this.gemini = gemini; }

    // ----- rpc GenerateQuiz : 1 requête -> 1 réponse -----
    @Override
    public void generateQuiz(GenerateQuizRequest req, StreamObserver<GenerateQuizResponse> out) {
        try {
            var quiz = gemini.generateQuiz(req.getCourseText(), req.getQuestionCount(), req.getDifficulty());

            // Conversion : objets Java  ->  messages gRPC (classes générées depuis ai.proto)
            var response = GenerateQuizResponse.newBuilder();
            for (var q : quiz.questions()) {
                var question = Question.newBuilder()
                        .setText(q.text())
                        .setExplanation(q.explanation() == null ? "" : q.explanation());
                for (var a : q.answers()) {
                    question.addAnswers(Answer.newBuilder().setText(a.text()).setCorrect(a.correct()));
                }
                response.addQuestions(question);
            }
            out.onNext(response.build()); // on envoie la réponse
            out.onCompleted();            // et on signale que c'est fini
        } catch (Exception e) {
            out.onError(Status.INTERNAL.withDescription("Erreur IA : " + e.getMessage()).asRuntimeException());
        }
    }

    // ----- rpc Explain : 1 requête -> PLUSIEURS réponses (streaming) -----
    @Override
    public void explain(ExplainRequest req, StreamObserver<ExplainChunk> out) {
        try {
            String prompt = """
                Un étudiant s'est trompé à cette question de quiz.
                Question : %s
                Sa réponse : %s
                Bonne réponse : %s
                Explique-lui simplement, en français et en 5 phrases maximum,
                pourquoi la bonne réponse est correcte et pourquoi la sienne ne l'est pas.
                """.formatted(req.getQuestion(), req.getStudentAnswer(), req.getCorrectAnswer());

            // Chaque morceau reçu de Gemini est renvoyé TOUT DE SUITE au client
            gemini.streamExplanation(prompt,
                    piece -> out.onNext(ExplainChunk.newBuilder().setText(piece).build()));
            out.onCompleted();
        } catch (Exception e) {
            out.onError(Status.INTERNAL.withDescription("Erreur IA : " + e.getMessage()).asRuntimeException());
        }
    }
}