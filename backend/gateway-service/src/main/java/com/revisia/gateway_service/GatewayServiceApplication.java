package com.revisia.gateway_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class GatewayServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(GatewayServiceApplication.class, args);
    }

    // Table de routage : "si l'URL commence par X, envoyer au service Y"
    // "lb://" = load-balancer : la gateway demande à Eureka l'adresse du service
    @Bean
    public RouteLocator routes(RouteLocatorBuilder builder) {
        return builder.routes()
            .route("user-service",   r -> r.path("/api/auth/**", "/api/users/**").uri("lb://user-service"))
            .route("course-service", r -> r.path("/api/courses/**").uri("lb://course-service"))
            .route("quiz-service",   r -> r.path("/api/quizzes/**", "/api/attempts/**", "/graphql").uri("lb://quiz-service"))
            .build();
    }
}