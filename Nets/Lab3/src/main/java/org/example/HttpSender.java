package org.example;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.CompletableFuture;

public class HttpSender {
    private static final HttpClient httpClient = HttpClient.newHttpClient();
    public static final ObjectMapper objectMapper = new ObjectMapper();

    public static CompletableFuture<String> sendAsync(String url) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Accept", "application/json")
                    .build();
            return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                    .thenApply(HttpResponse::body);
        } catch (Exception e) {
            System.err.println("Ошибка создания запроса: " + e.getMessage());
            return CompletableFuture.completedFuture(null);
        }
    }
}
