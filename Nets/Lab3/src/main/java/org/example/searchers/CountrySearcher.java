package org.example.searchers;

import com.fasterxml.jackson.core.type.TypeReference;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

import static org.example.HttpSender.*;

public class CountrySearcher {
    private static final String URL = "https://restcountries.com/v3.1/currency/%s?fields=name";

    public static CompletableFuture<List<String>> getCountriesByCurrency(String currencyCode) {
        String url = String.format(URL, currencyCode);
        return sendAsync(url).thenApply(CountrySearcher::parseResponse);
    }

    private static List<String> parseResponse(String body) {
        try {
            var countries = objectMapper.readValue(body, new TypeReference<List<Map<String, Object>>>() {});
            return countries.stream()
                    .map(country -> {
                        var name = (Map<String, String>) country.get("name");
                        return name.get("common");
                    })
                    .filter(Objects::nonNull)
                    .toList();
        } catch (Exception e) {
            System.err.println("Ошибка парсинга стран по валюте: " + e.getMessage());
            return List.<String>of();
        }
    }
}
