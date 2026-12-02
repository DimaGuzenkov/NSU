package org.example.searchers;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.example.HttpSender.*;

public class WeatherSearcher {
    private static final String API_KEY = "44a83ca3136f565dc70e2aa0a461a751";
    private static final String URL = "https://api.openweathermap.org/data/2.5/weather?lat=%.6f&lon=%.6f&appid=%s&units=metric&lang=ru";

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Weather {
        public Main main;
        public List<WeatherInfo> weather;

        @Override
        public String toString() {
            return main + " " + weather.get(0);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Main {
        public double temp;
        public double feels_like;

        @Override
        public String toString() {
            return String.format("Температура: %.1f°C\nОщущается как: %.1f°C\n", temp, feels_like);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class WeatherInfo {
        public String main;
        public String description;

        @Override
        public String toString() {
            return "Погода: " + description;
        }
    }

    public static CompletableFuture<Weather> getWeather(LocationSearcher.Point point) {
        String url = String.format(URL, point.lat, point.lng, API_KEY);
        return sendAsync(url).thenApply(WeatherSearcher::parseResponse);
    }

    public static Weather parseResponse(String body) {
        try {
            return objectMapper.readValue(body, Weather.class);
        } catch (Exception e) {
            System.err.println("Ошибка парсинга погоды: " + e.getMessage());
            return null;
        }
    }
}
