package org.example;

import org.example.searchers.CurrencySearcher;
import org.example.searchers.LocationSearcher;
import org.example.searchers.WeatherSearcher;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.example.CurrencyPrepare.CountryCurrencyInfo;

public class AsyncDisplay {
    public static CompletableFuture<Void> displayAllCurrencyInfo(List<CountryCurrencyInfo> currencyInfos) {
        return CompletableFuture.runAsync(() -> {
            if (currencyInfos == null || currencyInfos.isEmpty()) {
                System.out.println("\nНет информации по странам для отображения");
                return;
            }

            System.out.println("\n=== ИНФОРМАЦИЯ ПО СТРАНАМ ===");
            for (CountryCurrencyInfo info : currencyInfos) {
                System.out.println(info);
            }
        });
    }

    public static CompletableFuture<Void> displayLocationInfo(LocationSearcher.Location location) {
        return CompletableFuture.runAsync(() -> {
            System.out.println("\n=== ИНФОРМАЦИЯ О ЛОКАЦИИ ===");
            System.out.println(location);
        });
    }

    public static CompletableFuture<Void> displayWeatherAndCurrencyInfo(WeatherSearcher.Weather weather, CurrencySearcher.CurrencyInfo currencyInfo) {
        return CompletableFuture.runAsync(() -> {
            System.out.println("\n=== ПОГОДА ===");
            System.out.println(weather);

            System.out.println("\n=== ВАЛЮТА СТРАНЫ ===");
            System.out.println(currencyInfo);
        });
    }
}
