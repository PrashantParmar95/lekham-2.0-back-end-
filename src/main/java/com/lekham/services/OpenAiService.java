package com.lekham.services;

import com.lekham.entities.mongo.ApiLog;
import com.lekham.repositories.ApiLogRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;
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
        ApiLog apiLog = new ApiLog();
        apiLog.setRequest(userMessage);
        apiLog.setRequestTime(new Date());

        Map<String, Object> payload = Map.of(
                "model", "gpt-4o-mini",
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
                .retryWhen(
                        Retry
                                .fixedDelay(3, Duration.ofSeconds(2)) // 3 retries, 2s delay between
                                .filter(ex -> ex instanceof WebClientResponseException &&
                                        ((WebClientResponseException) ex).getStatusCode() == HttpStatus.TOO_MANY_REQUESTS)
                                .doBeforeRetry(signal -> {
                                    long delay = (long) Math.pow(2, signal.totalRetriesInARow()); // exponential-ish effect
                                    System.out.println("⚠️ 429 Too Many Requests. Retrying after " + delay + "s...");
                                })
                )
                .map(response -> {
                    apiLog.setResponse(response);
                    apiLog.setResponseTime(new Date());
                    apiLogRepository.save(apiLog);
                    return response;
                })
                .onErrorResume(WebClientResponseException.class, e -> {
                    String errBody = e.getResponseBodyAsString();
                    apiLog.setResponse("Status: " + e.getStatusCode() + ", Body: " + errBody);
                    apiLog.setResponseTime(new Date());
                    apiLogRepository.save(apiLog);
                    return Mono.just("Error: " + e.getStatusCode() + " - " + errBody);
                })
                .onErrorResume(Exception.class, e -> {
                    apiLog.setResponse("Unexpected error: " + e.getMessage());
                    apiLog.setResponseTime(new Date());
                    apiLogRepository.save(apiLog);
                    return Mono.just("Error: " + e.getMessage());
                });
    }
}
