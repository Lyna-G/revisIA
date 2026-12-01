package com.revisia.quiz_service.client;

import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

// Appelle le user-service pour récupérer la liste des étudiants
@Component
public class UserClient {

    // mêmes champs que le UserDto du user-service
    public record StudentDto(Long id, String fullName, String email, String role, String avatarUrl) {}

    private final LoadBalancerClient loadBalancer;
    private final RestClient http = RestClient.create();

    public UserClient(LoadBalancerClient loadBalancer) { this.loadBalancer = loadBalancer; }

    public List<StudentDto> students(String token) {
        ServiceInstance instance = loadBalancer.choose("user-service");
        if (instance == null)
            throw new IllegalStateException("user-service introuvable dans Eureka");

        return http.get()
                .uri(instance.getUri() + "/api/users?role=STUDENT")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve()
                .body(new ParameterizedTypeReference<List<StudentDto>>() {});
    }
}
