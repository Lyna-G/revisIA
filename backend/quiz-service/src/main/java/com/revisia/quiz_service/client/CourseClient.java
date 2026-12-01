package com.revisia.quiz_service.client;

import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

// Appelle le course-service pour récupérer le texte d'un cours
@Component
public class CourseClient {

    private final LoadBalancerClient loadBalancer;
    private final RestClient http = RestClient.create();

    public CourseClient(LoadBalancerClient loadBalancer) { this.loadBalancer = loadBalancer; }

    public String getCourseText(Long courseId, String token) {
        // 1. On demande à Eureka l'adresse d'une instance du course-service
        ServiceInstance instance = loadBalancer.choose("course-service");
        if (instance == null)
            throw new IllegalStateException("course-service introuvable dans Eureka");

        // 2. Appel REST en transmettant le JWT de l'enseignant
        return http.get()
                .uri(instance.getUri() + "/api/courses/{id}/text", courseId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve()
                .body(String.class);
    }
}