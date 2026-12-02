package org.example;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.example.searchers.CurrencySearcher;
import org.example.searchers.ExchangeRatesSearcher;
import org.example.searchers.NewsSearcher;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

import static org.example.searchers.CountrySearcher.*;
import static org.example.searchers.ExchangeRatesSearcher.*;
import static org.example.searchers.NewsSearcher.*;
import static org.example.searchers.CurrencySearcher.CurrencyInfo;

public class CurrencyPrepare {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class CountryCurrencyInfo {
        public String countryName;
        public String currencyCode;
        public double exchangeRate;
        public List<NewsSearcher.NewsArticle> news;

        public CountryCurrencyInfo(String currencyCode, String countryName, double exchangeRate, List<NewsSearcher.NewsArticle> news){
            this.countryName = countryName;
            this.currencyCode = currencyCode;
            this.exchangeRate = exchangeRate;
            this.news = news;
        }

        @Override
        public String toString() {
            StringBuilder str = new StringBuilder(String.format("\n--- %s ---\nВалюта: %s\nКурс валюты: %.4f\n",
                    countryName, currencyCode, exchangeRate));
            str.append(String.format("Новости из %s:\n", countryName));
            for (var article: news) {
                str.append(article).append("\n");
            }
            return str.toString();
        }
    }

    public static CompletableFuture<List<CountryCurrencyInfo>> prepareCurrencyData(CurrencySearcher.CurrencyInfo currencyInfo) {
        if (currencyInfo == null) {
            System.out.println("Не удалось получить информацию о валюте, пропускаем курсы обмена");
            return CompletableFuture.completedFuture(List.of());
        }

        return getRates(currencyInfo)
                .thenCompose(exchangeRates -> {
                    if (exchangeRates == null) {
                        System.out.println("Не удалось получить курсы валют");
                        return CompletableFuture.completedFuture(List.of());
                    }
                    return processAllCurrencies(exchangeRates, exchangeRates.base);
                });
    }

    private static CompletableFuture<ExchangeRateResponse> getRates(CurrencyInfo currencyInfo) {
        if (currencyInfo == null) {
            return CompletableFuture.completedFuture(null);
        }
        return getExchangeRates(currencyInfo.code)
                .exceptionally(throwable -> {
                    System.err.println("Ошибка при получении курсов валют: " + throwable.getMessage());
                    return null;
                });
    }

    private static CompletableFuture<List<CountryCurrencyInfo>> processAllCurrencies(ExchangeRatesSearcher.ExchangeRateResponse exchangeRates, String baseCurrency) {

        if (exchangeRates == null || exchangeRates.rates == null) {
            return CompletableFuture.completedFuture(List.of());
        }

        List<String> allCurrencies = new ArrayList<>(exchangeRates.rates.keySet());
        Collections.shuffle(allCurrencies);
        List<String> targetCurrencies = allCurrencies.stream().limit(4).toList();

        List<CompletableFuture<CountryCurrencyInfo>> currencyInfoFutures = targetCurrencies.stream()
                .map(currency -> processSingleCurrency(currency, exchangeRates.rates.get(currency)))
                .toList();

        return CompletableFuture.allOf(currencyInfoFutures.toArray(new CompletableFuture[0]))
                .thenApply(v -> currencyInfoFutures.stream()
                        .map(CompletableFuture::join)
                        .filter(Objects::nonNull)
                        .toList());
    }

    private static CompletableFuture<CountryCurrencyInfo> processSingleCurrency(String currency, Double exchangeRate) {
        return getCountriesByCurrency(currency)
                .thenCompose(countries -> {
                    if (countries.isEmpty()) {
                        return CompletableFuture.completedFuture(null);
                    }
                    String firstCountry = countries.get(0);
                    return getNewsByCountry(firstCountry)
                            .thenApply(news -> new CountryCurrencyInfo(currency, firstCountry, exchangeRate, news));
                })
                .exceptionally(throwable -> {
                    System.err.println("Ошибка при обработке валюты " + currency + ": " + throwable.getMessage());
                    return null;
                });
    }
}
