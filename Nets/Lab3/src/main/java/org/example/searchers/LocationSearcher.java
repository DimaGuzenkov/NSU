package org.example.searchers;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.core.type.TypeReference;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.example.HttpSender.*;

public class LocationSearcher {
    private static final String GRAPH_HOPPER_API_KEY = "a0589335-1691-4df9-b76f-846ca2625f3e";
    private static final String URL_EN = "https://graphhopper.com/api/1/geocode?q=%s&locale=en&key=%s";
    private static final String URL_RU = "https://graphhopper.com/api/1/geocode?q=%s&locale=ru&key=%s";

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Location {
        public Point point;
        public String name;
        public String country;
        public String city;
        public String state;

        @Override
        public String toString() {
            return String.format("Название: %s\nСтрана: %s\n%s", name, country, point);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Point {
        public double lat;
        public double lng;

        @Override
        public String toString() {
            return String.format("Координаты: %.6f, %.6f", lat, lng);
        }
    }

    public static CompletableFuture<List<Location>> searchLocations(String query) {
        String encodedQuery = URLEncoder.encode(query, StandardCharsets.UTF_8);
        String url = String.format(URL_EN, encodedQuery, GRAPH_HOPPER_API_KEY);
        return sendAsync(url).thenApply(LocationSearcher::parseResponse);
    }

    public static List<Location> parseResponse(String body) {
        try {
            var rootNode = objectMapper.readTree(body);
            var hitsNode = rootNode.get("hits");
            if (hitsNode == null || !hitsNode.isArray()) {
                return List.<Location>of();
            }
            return objectMapper.readValue(hitsNode.toString(), new TypeReference<List<Location>>() {
            });
        } catch (Exception e) {
            System.err.println("Ошибка парсинга локаций: " + e.getMessage());
            return List.<Location>of();
        }
    }
}