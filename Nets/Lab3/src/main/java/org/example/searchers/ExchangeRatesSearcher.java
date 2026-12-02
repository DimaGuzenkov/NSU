package org.example.searchers;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.example.HttpSender.*;

public class ExchangeRatesSearcher {
    private static final String URL = "https://api.exchangerate-api.com/v4/latest/%s";

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ExchangeRateResponse {
        public String base;
        public Map<String, Double> rates;
        public String date;
    }

    public static CompletableFuture<ExchangeRateResponse> getExchangeRates(String baseCurrency) {
        String url = String.format(URL, baseCurrency);

        return sendAsync(url)
                .thenApply(ExchangeRatesSearcher::parseResponse)
                .exceptionally(throwable -> {
                    System.err.println("Ошибка при запросе курсов валют: " + throwable.getMessage());
                    return null;
                });
    }

    private static ExchangeRateResponse parseResponse(String body) {
        try {
            var rootNode = objectMapper.readTree(body);
            ExchangeRateResponse response = new ExchangeRateResponse();
            response.base = rootNode.get("base").asText();
            response.date = rootNode.get("date").asText();

            Map<String, Double> rates = new HashMap<>();
            var ratesNode = rootNode.get("rates");
            ratesNode.fields().forEachRemaining(entry -> {
                rates.put(entry.getKey(), entry.getValue().asDouble());
            });
            response.rates = rates;

            return response;
        } catch (Exception e) {
            System.err.println("Ошибка парсинга курсов валют: " + e.getMessage());
            System.err.println("Тело ответа: " + body);
            return null;
        }
    }
}
