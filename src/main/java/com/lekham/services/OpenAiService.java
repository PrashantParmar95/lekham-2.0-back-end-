package com.lekham.services;

import com.lekham.entities.mongo.ApiLog;
import com.lekham.repositories.ApiLogRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.Date;
import java.util.List;
import java.util.Map;

@Service
public class OpenAiService {

    @Value("${openai.api.key}")
    private String apiKey;

    @Autowired
    private ApiLogRepository apiLogRepository;

    private final WebClient webClient;

    public OpenAiService(WebClient.Builder builder) {
        this.webClient = builder.baseUrl("https://api.openai.com/v1").build();
    }

    public Mono<String> chat(String userMessage) {
        ApiLog apiLogs = new ApiLog();
        apiLogs.setRequest(userMessage);
        apiLogs.setRequestTime(new Date());

        // ✅ Build payload as Java Map (auto-converted to JSON by WebClient)
        Map<String, Object> payload = Map.of(
                "model", "gpt-3.5-turbo",
                "messages", List.of(
                        Map.of("role", "user", "content", userMessage)
                )
        );

        return webClient.post()
                .uri("/chat/completions")
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .bodyValue(payload)
                .retrieve()
                .bodyToMono(String.class)
                .map(response -> {
                    apiLogs.setResponse(response);
                    apiLogs.setResponseTime(new Date());
                    apiLogRepository.save(apiLogs);
                    return response;
                })
                .onErrorResume(e -> {
                    apiLogs.setResponse(e.getMessage());
                    apiLogs.setResponseTime(new Date());
                    apiLogRepository.save(apiLogs);
                    return Mono.just("Error: " + e.getMessage());
                });
    }
}
