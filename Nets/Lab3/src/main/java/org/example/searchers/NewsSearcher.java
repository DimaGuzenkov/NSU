package org.example.searchers;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import static org.example.HttpSender.*;

public class NewsSearcher {
    private static final String API_KEY = "fe42eae85f9747df86b4c7c355d52f3c";
    private static final String URL =
            "https://newsapi.org/v2/everything?q=%s&language=en&pageSize=2&sortBy=publishedAt&apiKey=%s";

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class NewsArticle {
        public Source source;
        public String title;
        public String description;
        public String url;
        public String publishedAt;

        @Override
        public String toString() {
            if (description.length() >= 100)
                return String.format("  📰 %s\n     %s...", title, description.substring(0, 100));
            else
                return String.format("  📰 %s\n     %s", title, description);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Source {
        public String name;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class NewsResponse {
        public String status;
        public List<NewsArticle> articles;
    }

    public static CompletableFuture<List<NewsArticle>> getNewsByCountry(String countryName) {
        try {
            String encodedCountry = URLEncoder.encode(countryName, StandardCharsets.UTF_8);
            String url = String.format(URL, encodedCountry, API_KEY);

            return sendAsync(url)
                    .thenApply(NewsSearcher::parseResponse)
                    .exceptionally(throwable -> {
                        System.err.println("Ошибка при запросе новостей: " + throwable.getMessage());
                        return List.<NewsArticle>of();
                    });
        } catch (Exception e) {
            System.err.println("Ошибка создания запроса для новостей: " + e.getMessage());
            return CompletableFuture.completedFuture(List.of());
        }
    }

    public static List<NewsArticle> parseResponse(String body){
        try {
            NewsResponse response = objectMapper.readValue(body, NewsResponse.class);
            if ("ok".equals(response.status) && response.articles != null) {
                return response.articles.stream()
                        .limit(2)
                        .collect(Collectors.toList());
            }
            return List.<NewsArticle>of();
        } catch (Exception e) {
            System.err.println("Ошибка парсинга новостей: " + e.getMessage());
            return List.<NewsArticle>of();
        }
    }
}
