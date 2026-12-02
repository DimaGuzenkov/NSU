package org.example;

import java.util.*;
import java.util.concurrent.CompletableFuture;

import static org.example.searchers.LocationSearcher.*;
import static org.example.searchers.CurrencySearcher.*;
import static org.example.searchers.WeatherSearcher.*;
import static org.example.AsyncDisplay.*;
import static org.example.CurrencyPrepare.*;

public class AsyncCurrencyExplorer {
    public static CompletableFuture<Void> exploreSelectedLocation(Location location) {
        CompletableFuture<Void> locationInfo = displayLocationInfo(location);
        CompletableFuture<Weather> weatherInfo = getWeather(location.point)
                .exceptionally(throwable -> {
                    System.err.println("Ошибка при получении погоды: " + throwable.getMessage());
                    return null;
                });
        CompletableFuture<CurrencyInfo> currencyInfo = getCurrencyByCountry(location.country)
                .exceptionally(throwable -> {
                    System.err.println("Ошибка при получении валюты: " + throwable.getMessage());
                    return null;
                });

        return CompletableFuture.allOf(locationInfo, weatherInfo, currencyInfo)
                .thenCompose(ignore -> {
                    CompletableFuture<Void> displayWeatherCurrencyTask = displayWeatherAndCurrencyInfo(
                            weatherInfo.join(), currencyInfo.join());

                    CompletableFuture<List<CountryCurrencyInfo>> currencyDataTask = prepareCurrencyData(currencyInfo.join());

                    return CompletableFuture.allOf(displayWeatherCurrencyTask, currencyDataTask)
                            .thenCompose(ignore2 -> displayAllCurrencyInfo(currencyDataTask.join()));
//                    return displayWeatherCurrencyTask.thenCompose(ignore2 ->
//                            currencyDataTask.thenCompose(AsyncDisplay::displayAllCurrencyInfo));
                })
                .exceptionally(throwable -> {
                    System.err.println("Ошибка при исследовании локации: " + throwable.getMessage());
                    throwable.printStackTrace();
                    return null;
                });
    }

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.println("=== ПОИСК ЛОКАЦИЙ, ВАЛЮТ И НОВОСТЕЙ ===");
        System.out.println("Используются API: GraphHopper, OpenWeatherMap, RestCountries, Frankfurter, NewsAPI");

        while (true) {
            System.out.print("\nВведите название локации (или 'quit' для выхода): ");
            String query = scanner.nextLine().trim();

            if ("quit".equalsIgnoreCase(query)) {
                break;
            }

            System.out.println("Поиск локаций...");

            try {
                List<Location> locations = searchLocations(query).join();

                if (locations.isEmpty()) {
                    System.out.println("Локации не найдены. Попробуйте другой запрос.");
                    continue;
                }

                System.out.println("\n=== НАЙДЕННЫЕ ЛОКАЦИИ ===");
                for (int i = 0; i < locations.size(); i++) {
                    System.out.printf("%d.\n%s\n", i + 1, locations.get(i));
                }

                System.out.print("Выберите номер локации: ");
                try {
                    int choice = Integer.parseInt(scanner.nextLine()) - 1;

                    if (choice < 0 || choice >= locations.size()) {
                        System.out.println("Неверный выбор. Пожалуйста, выберите номер из списка.");
                        continue;
                    }

                    System.out.println("\nЗагружаем информацию...");
                    exploreSelectedLocation(locations.get(choice)).join();

                } catch (NumberFormatException e) {
                    System.out.println("Пожалуйста, введите число");
                }
            } catch (Exception e) {
                System.out.println("Ошибка при поиске локаций: " + e.getMessage());
            }
        }

        scanner.close();
        System.out.println("До свидания!");
    }
}