package com.revisia.quiz_service.client;

import com.revisia.ai.grpc.*;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.stub.StreamObserver;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

// Client gRPC : appelle l'ai-service en utilisant les classes générées depuis ai.proto
@Component
public class AiClient {

    private final ManagedChannel channel;                           // la connexion HTTP/2 vers le serveur gRPC
    private final AiServiceGrpc.AiServiceBlockingStub blockingStub; // appels synchrones
    private final AiServiceGrpc.AiServiceStub asyncStub;           // appels en streaming

    public AiClient(@Value("${ai.grpc.host}") String host, @Value("${ai.grpc.port}") int port) {
        this.channel = ManagedChannelBuilder.forAddress(host, port).usePlaintext().build();
        this.blockingStub = AiServiceGrpc.newBlockingStub(channel);
        this.asyncStub = AiServiceGrpc.newStub(channel);
    }

    /** rpc GenerateQuiz : attend la réponse complète (max 3 minutes). */
    public GenerateQuizResponse generateQuiz(String courseText, int count, String difficulty) {
        GenerateQuizRequest request = GenerateQuizRequest.newBuilder()
                .setCourseText(courseText)
                .setQuestionCount(count)
                .setDifficulty(difficulty)
                .build();
        return blockingStub.withDeadlineAfter(3, TimeUnit.MINUTES).generateQuiz(request);
    }

    /** rpc Explain (streaming) : chaque morceau reçu est transmis à onChunk. */
    public void explain(String question, String correctAnswer, String studentAnswer,
                        Consumer<String> onChunk, Runnable onDone, Consumer<Throwable> onError) {
        ExplainRequest request = ExplainRequest.newBuilder()
                .setQuestion(question)
                .setCorrectAnswer(correctAnswer)
                .setStudentAnswer(studentAnswer)
                .build();
        asyncStub.explain(request, new StreamObserver<>() {
            @Override public void onNext(ExplainChunk chunk) { onChunk.accept(chunk.getText()); }
            @Override public void onError(Throwable t)     { onError.accept(t); }
            @Override public void onCompleted()             { onDone.run(); }
        });
    }

    @PreDestroy
    public void close() { channel.shutdown(); }
}