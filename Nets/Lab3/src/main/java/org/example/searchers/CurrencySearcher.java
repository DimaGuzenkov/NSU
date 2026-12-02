package org.example.searchers;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.core.type.TypeReference;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.example.HttpSender.*;

public class CurrencySearcher {
    private static final String URL = "https://restcountries.com/v3.1/name/%s?fields=currencies";

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class CurrencyInfo {
        public String code;
        public String name;
        public String symbol;
        public List<String> countries;

        @Override
        public String toString() {
            return String.format("Код: %s\nНазвание: %s\nСимвол: %s", code, name, symbol);
        }
    }

    public static CompletableFuture<CurrencyInfo> getCurrencyByCountry(String countryName) {
        String encodedCountry = countryName.replaceAll("\\s", "%20");
        String url = String.format(URL, encodedCountry);

        return sendAsync(url)
                .thenApply(CurrencySearcher::parseResponse)
                .exceptionally(throwable -> {
                    System.err.println("Ошибка при запросе валюты: " + throwable.getMessage());
                    return null;
                });
    }

    public static CurrencyInfo parseResponse(String body) {
        try {
            var countries = objectMapper.readValue(body, new TypeReference<List<Map<String, Object>>>() {});
            if (!countries.isEmpty()) {
                var country = countries.get(0);
                var currencies = (Map<String, Map<String, String>>) country.get("currencies");

                if (!currencies.isEmpty()) {
                    var entry = currencies.entrySet().iterator().next();
                    CurrencyInfo currencyInfo = new CurrencyInfo();
                    currencyInfo.code = entry.getKey();
                    currencyInfo.name = entry.getValue().get("name");
                    currencyInfo.symbol = entry.getValue().get("symbol");
                    return currencyInfo;
                }
            }
            return null;
        } catch (Exception e) {
            System.err.println("Ошибка парсинга валюты: " + e.getMessage());
            return null;
        }
    }
}
