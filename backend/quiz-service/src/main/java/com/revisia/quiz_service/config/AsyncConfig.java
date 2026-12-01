package com.revisia.quiz_service.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

// Active @Async : les méthodes annotées s'exécutent dans un autre thread (arrière-plan)
@Configuration
@EnableAsync
public class AsyncConfig {
}