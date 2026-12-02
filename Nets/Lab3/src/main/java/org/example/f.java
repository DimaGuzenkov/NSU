//package org.example;
//
//import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
//import com.fasterxml.jackson.core.type.TypeReference;
//import com.fasterxml.jackson.databind.ObjectMapper;
//
//import java.net.URI;
//import java.net.URLEncoder;
//import java.net.http.HttpClient;
//import java.net.http.HttpRequest;
//import java.net.http.HttpResponse;
//import java.nio.charset.StandardCharsets;
//import java.util.*;
//import java.util.concurrent.CompletableFuture;
//import java.util.stream.Collectors;
//
///**
// * АСИНХРОННЫЙ ИССЛЕДОВАТЕЛЬ ВАЛЮТ И НОВОСТЕЙ
// *
// * Основная концепция: сложная цепочка асинхронных запросов, где данные из одних запросов
// * используются для создания следующих запросов:
// *
// * Локация → Страна → Валюта → Курсы валют → Страны валют → Новости из стран
// *
// * Демонстрирует:
// * - Параллельное выполнение независимых запросов
// * - Цепочки зависимых асинхронных операций
// * - Обработку и комбинирование результатов из разных API
// * - Обработку ошибок в асинхронном контексте
// */
//public class AsyncCurrencyExplorer {
//    // Ключи API для различных сервисов
//    private static final String GRAPH_HOPPER_API_KEY = "a0589335-1691-4df9-b76f-846ca2625f3e";
//    private static final String OPEN_WEATHER_API_KEY = "44a83ca3136f565dc70e2aa0a461a751";
//    private static final String NEWS_API_KEY = "YOUR_NEWS_API_KEY"; // Получить на newsapi.org
//    private static final String EXCHANGE_RATE_API_KEY = "YOUR_EXCHANGE_RATE_KEY"; // Альтернативный API
//
//    // HTTP-клиент для выполнения всех запросов (создается один раз)
//    private final HttpClient httpClient;
//    // JSON-парсер для преобразования между JSON и Java-объектами
//    private final ObjectMapper objectMapper;
//
//    /**
//     * Конструктор инициализирует зависимости
//     * HttpClient и ObjectMapper создаются один раз и переиспользуются
//     */
//    public AsyncCurrencyExplorer() {
//        this.httpClient = HttpClient.newHttpClient();
//        this.objectMapper = new ObjectMapper();
//    }
//
//    // ==================== МОДЕЛИ ДАННЫХ ====================
//
//    /**
//     * Модель локации из GraphHopper API
//     * Аннотация @JsonIgnoreProperties игнорирует неизвестные поля в JSON
//     */
//    @JsonIgnoreProperties(ignoreUnknown = true)
//    public static class Location {
//        public Point point;      // Географические координаты
//        public String name;      // Название локации
//        public String country;   // Страна
//        public String city;      // Город
//        public String state;     // Регион/область
//    }
//
//    /**
//     * Географическая точка с широтой и долготой
//     */
//    @JsonIgnoreProperties(ignoreUnknown = true)
//    public static class Point {
//        public double lat;  // Широта
//        public double lng;  // Долгота
//    }
//
//    /**
//     * Модель данных погоды из OpenWeatherMap API
//     */
//    @JsonIgnoreProperties(ignoreUnknown = true)
//    public static class Weather {
//        public Main main;               // Основные показатели (температура)
//        public List<WeatherInfo> weather; // Описание погодных условий
//    }
//
//    @JsonIgnoreProperties(ignoreUnknown = true)
//    public static class Main {
//        public double temp;       // Температура в градусах Цельсия
//        public double feels_like; // Ощущаемая температура
//    }
//
//    @JsonIgnoreProperties(ignoreUnknown = true)
//    public static class WeatherInfo {
//        public String main;        // Краткое описание
//        public String description; // Подробное описание
//    }
//
//    /**
//     * Модель информации о валюте из RestCountries API
//     */
//    @JsonIgnoreProperties(ignoreUnknown = true)
//    public static class CurrencyInfo {
//        public String code;    // Код валюты (например, "USD")
//        public String name;    // Название валюты (например, "US Dollar")
//        public String symbol;  // Символ валюты (например, "$")
//        public List<String> countries; // Список стран, использующих валюту
//    }
//
//    /**
//     * Модель ответа с курсами валют из Frankfurter API
//     */
//    @JsonIgnoreProperties(ignoreUnknown = true)
//    public static class ExchangeRateResponse {
//        public String base;           // Базовая валюта
//        public Map<String, Double> rates; // Курсы других валют относительно базовой
//        public String date;           // Дата актуальности курсов
//    }
//
//    /**
//     * Комбинированная информация о валюте, стране и новостях
//     * Используется для финального вывода результатов
//     */
//    @JsonIgnoreProperties(ignoreUnknown = true)
//    public static class CountryCurrencyInfo {
//        public String countryName;    // Название страны
//        public String currencyCode;   // Код валюты
//        public String currencyName;   // Название валюты
//        public double exchangeRate;   // Курс обмена
//        public List<NewsArticle> news; // Новости из страны
//    }
//
//    /**
//     * Модель новостной статьи из NewsAPI
//     */
//    @JsonIgnoreProperties(ignoreUnknown = true)
//    public static class NewsArticle {
//        public Source source;     // Источник новости
//        public String title;      // Заголовок
//        public String description; // Краткое описание
//        public String url;        // Ссылка на полную статью
//        public String publishedAt; // Дата публикации
//    }
//
//    @JsonIgnoreProperties(ignoreUnknown = true)
//    public static class Source {
//        public String name;       // Название источника
//    }
//
//    /**
//     * Модель ответа от NewsAPI
//     */
//    @JsonIgnoreProperties(ignoreUnknown = true)
//    public static class NewsResponse {
//        public String status;           // Статус запроса ("ok" или "error")
//        public List<NewsArticle> articles; // Список новостей
//    }
//
//    // ==================== МЕТОДЫ РАБОТЫ С API ====================
//
//    /**
//     * АСИНХРОННЫЙ ПОИСК ЛОКАЦИЙ ЧЕРЕЗ GRAPHHOPPER API
//     *
//     * Цепочка операций:
//     * 1. Кодируем поисковый запрос для URL
//     * 2. Создаем HTTP GET запрос
//     * 3. Асинхронно отправляем запрос
//     * 4. Парсим JSON ответ и извлекаем массив "hits"
//     * 5. Преобразуем JSON в список объектов Location
//     *
//     * @param query - поисковый запрос (например, "Москва")
//     * @return CompletableFuture со списком найденных локаций
//     */
//    public CompletableFuture<List<Location>> searchLocations(String query) {
//        try {
//            // Кодируем запрос для безопасного использования в URL
//            String encodedQuery = URLEncoder.encode(query, StandardCharsets.UTF_8);
//            String url = String.format(
//                    "https://graphhopper.com/api/1/geocode?q=%s&locale=ru&key=%s",
//                    encodedQuery, GRAPH_HOPPER_API_KEY
//            );
//
//            // Создаем HTTP запрос
//            HttpRequest request = HttpRequest.newBuilder()
//                    .uri(URI.create(url))
//                    .header("Accept", "application/json")
//                    .build();
//
//            // Асинхронная цепочка обработки
//            return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
//                    .thenApply(HttpResponse::body) // Извлекаем тело ответа
//                    .thenApply(body -> {
//                        try {
//                            // Парсим JSON и извлекаем массив "hits"
//                            var rootNode = objectMapper.readTree(body);
//                            var hitsNode = rootNode.get("hits");
//                            if (hitsNode == null || !hitsNode.isArray()) {
//                                return List.<Location>of(); // Возвращаем пустой список если нет данных
//                            }
//                            // Преобразуем JSON в список объектов Location
//                            return objectMapper.readValue(hitsNode.toString(),
//                                    new TypeReference<List<Location>>() {});
//                        } catch (Exception e) {
//                            System.err.println("Ошибка парсинга локаций: " + e.getMessage());
//                            return List.<Location>of(); // Возвращаем пустой список при ошибке
//                        }
//                    });
//        } catch (Exception e) {
//            System.err.println("Ошибка создания запроса для GraphHopper: " + e.getMessage());
//            return CompletableFuture.completedFuture(List.of()); // Возвращаем завершенный Future с пустым списком
//        }
//    }
//
//    /**
//     * АСИНХРОННОЕ ПОЛУЧЕНИЕ ПОГОДЫ ПО КООРДИНАТАМ
//     *
//     * @param point - географические координаты
//     * @return CompletableFuture с данными о погоде
//     */
//    public CompletableFuture<Weather> getWeather(Point point) {
//        try {
//            String url = String.format(
//                    "https://api.openweathermap.org/data/2.5/weather?lat=%.6f&lon=%.6f&appid=%s&units=metric&lang=ru",
//                    point.lat, point.lng, OPEN_WEATHER_API_KEY
//            );
//
//            HttpRequest request = HttpRequest.newBuilder()
//                    .uri(URI.create(url))
//                    .header("Accept", "application/json")
//                    .build();
//
//            return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
//                    .thenApply(HttpResponse::body)
//                    .thenApply(body -> {
//                        try {
//                            // Прямое преобразование JSON в объект Weather
//                            return objectMapper.readValue(body, Weather.class);
//                        } catch (Exception e) {
//                            System.err.println("Ошибка парсинга погоды: " + e.getMessage());
//                            return null; // Возвращаем null при ошибке
//                        }
//                    });
//        } catch (Exception e) {
//            System.err.println("Ошибка создания запроса для погоды: " + e.getMessage());
//            return CompletableFuture.completedFuture(null);
//        }
//    }
//
//    /**
//     * АСИНХРОННОЕ ПОЛУЧЕНИЕ ВАЛЮТЫ СТРАНЫ ЧЕРЕЗ RESTCOUNTRIES API
//     *
//     * Важный момент: этот метод начинает цепочку зависимых запросов
//     * Результат этого запроса используется для получения курсов валют
//     *
//     * @param countryName - название страны
//     * @return CompletableFuture с информацией о валюте страны
//     */
//    public CompletableFuture<CurrencyInfo> getCurrencyByCountry(String countryName) {
//        try {
//            String encodedCountry = URLEncoder.encode(countryName, StandardCharsets.UTF_8);
//            String url = String.format(
//                    "https://restcountries.com/v3.1/name/%s?fields=currencies",
//                    encodedCountry
//            );
//
//            HttpRequest request = HttpRequest.newBuilder()
//                    .uri(URI.create(url))
//                    .header("Accept", "application/json")
//                    .build();
//
//            return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
//                    .thenApply(HttpResponse::body)
//                    .thenApply(body -> {
//                        try {
//                            // RestCountries возвращает массив стран, берем первую
//                            var countries = objectMapper.readValue(body, new TypeReference<List<Map<String, Object>>>() {});
//                            if (!countries.isEmpty()) {
//                                var country = countries.get(0);
//                                // Извлекаем информацию о валютах
//                                var currencies = (Map<String, Map<String, String>>) country.get("currencies");
//
//                                if (!currencies.isEmpty()) {
//                                    // Берем первую валюту (у большинства стран одна основная валюта)
//                                    var entry = currencies.entrySet().iterator().next();
//                                    CurrencyInfo currencyInfo = new CurrencyInfo();
//                                    currencyInfo.code = entry.getKey(); // Код валюты (USD, EUR и т.д.)
//                                    currencyInfo.name = entry.getValue().get("name"); // Название
//                                    currencyInfo.symbol = entry.getValue().get("symbol"); // Символ
//                                    return currencyInfo;
//                                }
//                            }
//                            return null;
//                        } catch (Exception e) {
//                            System.err.println("Ошибка парсинга валюты: " + e.getMessage());
//                            return null;
//                        }
//                    })
//                    .exceptionally(throwable -> {
//                        // Обработка исключений в CompletableFuture
//                        System.err.println("Ошибка при запросе валюты: " + throwable.getMessage());
//                        return null;
//                    });
//        } catch (Exception e) {
//            System.err.println("Ошибка создания запроса для валюты: " + e.getMessage());
//            return CompletableFuture.completedFuture(null);
//        }
//    }
//
//    /**
//     * АСИНХРОННОЕ ПОЛУЧЕНИЕ КУРСОВ ВАЛЮТ ОТНОСИТЕЛЬНО БАЗОВОЙ ВАЛЮТЫ
//     *
//     * Используем Frankfurter API - бесплатный и не требует ключа
//     * Если API недоступно, возвращаем заглушку с основными валютами
//     *
//     * @param baseCurrency - базовая валюта (например, "RUB")
//     * @return CompletableFuture с курсами валют
//     */
//    public CompletableFuture<ExchangeRateResponse> getExchangeRates(String baseCurrency) {
//        try {
//            String url = String.format(
//                    "https://api.frankfurter.app/latest?from=%s",
//                    baseCurrency
//            );
//
//            HttpRequest request = HttpRequest.newBuilder()
//                    .uri(URI.create(url))
//                    .header("Accept", "application/json")
//                    .build();
//
//            return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
//                    .thenApply(HttpResponse::body)
//                    .thenApply(body -> {
//                        try {
//                            return objectMapper.readValue(body, ExchangeRateResponse.class);
//                        } catch (Exception e) {
//                            System.err.println("Ошибка парсинга курсов валют: " + e.getMessage());
//                            // СОЗДАЕМ ЗАГЛУШКУ - важный аспект устойчивости приложения
//                            // Позволяет продолжить работу даже при сбое API
//                            ExchangeRateResponse stub = new ExchangeRateResponse();
//                            stub.base = baseCurrency;
//                            stub.rates = new HashMap<>();
//                            // Примерные курсы для демонстрации
//                            stub.rates.put("USD", 0.011);
//                            stub.rates.put("EUR", 0.010);
//                            stub.rates.put("GBP", 0.009);
//                            stub.rates.put("JPY", 1.63);
//                            stub.rates.put("CNY", 0.079);
//                            return stub;
//                        }
//                    });
//        } catch (Exception e) {
//            System.err.println("Ошибка создания запроса для курсов валют: " + e.getMessage());
//            return CompletableFuture.completedFuture(null);
//        }
//    }
//
//    /**
//     * АСИНХРОННОЕ ПОЛУЧЕНИЕ СПИСКА СТРАН, ИСПОЛЬЗУЮЩИХ ОПРЕДЕЛЕННУЮ ВАЛЮТУ
//     *
//     * Этот метод используется для создания цепочки:
//     * Валюта → Страны → Новости из стран
//     *
//     * @param currencyCode - код валюты (например, "USD")
//     * @return CompletableFuture со списком названий стран
//     */
//    public CompletableFuture<List<String>> getCountriesByCurrency(String currencyCode) {
//        try {
//            String url = String.format(
//                    "https://restcountries.com/v3.1/currency/%s?fields=name",
//                    currencyCode
//            );
//
//            HttpRequest request = HttpRequest.newBuilder()
//                    .uri(URI.create(url))
//                    .header("Accept", "application/json")
//                    .build();
//
//            return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
//                    .thenApply(HttpResponse::body)
//                    .thenApply(body -> {
//                        try {
//                            var countries = objectMapper.readValue(body, new TypeReference<List<Map<String, Object>>>() {});
//                            return countries.stream()
//                                    .map(country -> {
//                                        // Извлекаем название страны из сложной структуры JSON
//                                        var name = (Map<String, String>) country.get("name");
//                                        return name.get("common"); // Международное название
//                                    })
//                                    .filter(Objects::nonNull) // Фильтруем null значения
//                                    .collect(Collectors.toList());
//                        } catch (Exception e) {
//                            System.err.println("Ошибка парсинга стран по валюте: " + e.getMessage());
//                            return List.<String>of();
//                        }
//                    });
//        } catch (Exception e) {
//            System.err.println("Ошибка создания запроса для стран по валюте: " + e.getMessage());
//            return CompletableFuture.completedFuture(List.of());
//        }
//    }
//
//    /**
//     * АСИНХРОННОЕ ПОЛУЧЕНИЕ НОВОСТЕЙ ПО СТРАНЕ
//     *
//     * Завершающий этап цепочки запросов
//     * Для каждой страны получаем актуальные новости
//     *
//     * @param countryName - название страны
//     * @return CompletableFuture со списком новостей
//     */
//    public CompletableFuture<List<NewsArticle>> getNewsByCountry(String countryName) {
//        try {
//            String encodedCountry = URLEncoder.encode(countryName, StandardCharsets.UTF_8);
//            String url = String.format(
//                    "https://newsapi.org/v2/everything?q=%s&language=en&pageSize=2&sortBy=publishedAt&apiKey=%s",
//                    encodedCountry, NEWS_API_KEY
//            );
//
//            HttpRequest request = HttpRequest.newBuilder()
//                    .uri(URI.create(url))
//                    .header("Accept", "application/json")
//                    .build();
//
//            return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
//                    .thenApply(HttpResponse::body)
//                    .thenApply(body -> {
//                        try {
//                            NewsResponse response = objectMapper.readValue(body, NewsResponse.class);
//                            // Проверяем статус ответа и наличие новостей
//                            if ("ok".equals(response.status) && response.articles != null) {
//                                return response.articles.stream()
//                                        .limit(2) // Ограничиваем количество новостей для демонстрации
//                                        .collect(Collectors.toList());
//                            }
//                            return List.<NewsArticle>of();
//                        } catch (Exception e) {
//                            System.err.println("Ошибка парсинга новостей: " + e.getMessage());
//                            return List.<NewsArticle>of();
//                        }
//                    })
//                    .exceptionally(throwable -> {
//                        System.err.println("Ошибка при запросе новостей: " + throwable.getMessage());
//                        return List.<NewsArticle>of();
//                    });
//        } catch (Exception e) {
//            System.err.println("Ошибка создания запроса для новостей: " + e.getMessage());
//            return CompletableFuture.completedFuture(List.of());
//        }
//    }
//
//    // ==================== ОСНОВНАЯ БИЗНЕС-ЛОГИКА ====================
//
//    /**
//     * ОСНОВНОЙ МЕТОД - СЛОЖНАЯ ЦЕПОЧКА АСИНХРОННЫХ ЗАПРОСОВ
//     *
//     * Демонстрирует всю мощь асинхронного программирования:
//     * 1. Поиск локации → 2. Параллельно: погода + валюта → 3. Курсы валют →
//     * 4. Для каждой валюты параллельно: страны → новости → 5. Вывод результатов
//     *
//     * @param query - поисковый запрос пользователя
//     * @param locationIndex - индекс выбранной локации в списке
//     * @return CompletableFuture<Void> представляющий всю цепочку операций
//     */
//    public CompletableFuture<Void> exploreLocationWithCurrency(String query, int locationIndex) {
//        // НАЧАЛО ЦЕПОЧКИ: поиск локаций
//        return searchLocations(query)
//                .thenCompose(locations -> {
//                    // Обрабатываем результат поиска локаций
//                    if (locations == null || locations.isEmpty()) {
//                        System.out.println("Локации не найдены");
//                        return CompletableFuture.completedFuture(null);
//                    }
//
//                    // Проверяем валидность выбора пользователя
//                    if (locationIndex < 0 || locationIndex >= locations.size()) {
//                        System.out.println("Неверный индекс локации");
//                        return CompletableFuture.completedFuture(null);
//                    }
//
//                    Location selectedLocation = locations.get(locationIndex);
//                    System.out.println("\n=== ИНФОРМАЦИЯ О ЛОКАЦИИ ===");
//                    System.out.println("Название: " + selectedLocation.name);
//                    System.out.println("Страна: " + selectedLocation.country);
//                    System.out.printf("Координаты: %.6f, %.6f\n",
//                            selectedLocation.point.lat, selectedLocation.point.lng);
//
//                    // === ПАРАЛЛЕЛЬНОЕ ВЫПОЛНЕНИЕ НЕЗАВИСИМЫХ ЗАПРОСОВ ===
//
//                    // Запрос погоды - не зависит от валюты
//                    CompletableFuture<Weather> weatherFuture = getWeather(selectedLocation.point);
//
//                    // Запрос валюты страны - не зависит от погоды
//                    CompletableFuture<CurrencyInfo> currencyFuture = getCurrencyByCountry(selectedLocation.country);
//
//                    // КОМБИНИРУЕМ РЕЗУЛЬТАТЫ двух независимых запросов
//                    return weatherFuture.thenCombine(currencyFuture, (weather, currencyInfo) -> {
//                        // Этот блок выполняется когда ОБА запроса завершены
//
//                        // Выводим информацию о погоде
//                        System.out.println("\n=== ПОГОДА ===");
//                        if (weather != null && weather.weather != null && !weather.weather.isEmpty()) {
//                            System.out.printf("Температура: %.1f°C\n", weather.main.temp);
//                            System.out.printf("Ощущается как: %.1f°C\n", weather.main.feels_like);
//                            System.out.println("Погода: " + weather.weather.get(0).description);
//                        }
//
//                        // Обрабатываем информацию о валюте
//                        if (currencyInfo != null) {
//                            System.out.println("\n=== ВАЛЮТА СТРАНЫ ===");
//                            System.out.println("Код: " + currencyInfo.code);
//                            System.out.println("Название: " + currencyInfo.name);
//                            System.out.println("Символ: " + currencyInfo.symbol);
//
//                            // === ЦЕПОЧКА ЗАВИСИМЫХ ЗАПРОСОВ ===
//                            // Получаем курсы валют относительно валюты выбранной страны
//                            return getExchangeRates(currencyInfo.code)
//                                    .thenCompose(exchangeRates -> {
//                                        // Обрабатываем курсы валют
//                                        if (exchangeRates == null || exchangeRates.rates == null) {
//                                            System.out.println("Курсы валют недоступны");
//                                            return CompletableFuture.completedFuture(List.<CountryCurrencyInfo>of());
//                                        }
//
//                                        System.out.println("\n=== КУРСЫ ВАЛЮТ ОТНОСИТЕЛЬНО " + currencyInfo.code + " ===");
//                                        exchangeRates.rates.forEach((currency, rate) -> {
//                                            System.out.printf("%s: %.4f\n", currency, rate);
//                                        });
//
//                                        // === СОЗДАЕМ ПАРАЛЛЕЛЬНЫЕ ЗАПРОСЫ ДЛЯ КАЖДОЙ ВАЛЮТЫ ===
//
//                                        // Ограничиваем количество валют для демонстрации
//                                        List<String> targetCurrencies = exchangeRates.rates.keySet().stream()
//                                                .limit(4)
//                                                .collect(Collectors.toList());
//
//                                        // Для КАЖДОЙ валюты создаем асинхронную цепочку:
//                                        // Валюта → Страны → Первая страна → Новости из страны
//                                        List<CompletableFuture<CountryCurrencyInfo>> currencyInfoFutures =
//                                                targetCurrencies.stream()
//                                                        .map(currency -> {
//                                                            // ЦЕПОЧКА ДЛЯ ОДНОЙ ВАЛЮТЫ:
//                                                            return getCountriesByCurrency(currency)
//                                                                    .thenCompose(countries -> {
//                                                                        // Получили список стран для валюты
//                                                                        if (countries.isEmpty()) {
//                                                                            return CompletableFuture.completedFuture(null);
//                                                                        }
//                                                                        // Берем первую страну из списка
//                                                                        String firstCountry = countries.get(0);
//                                                                        // Получаем новости для этой страны
//                                                                        return getNewsByCountry(firstCountry)
//                                                                                .thenApply(news -> {
//                                                                                    // Собираем всю информацию вместе
//                                                                                    CountryCurrencyInfo info = new CountryCurrencyInfo();
//                                                                                    info.countryName = firstCountry;
//                                                                                    info.currencyCode = currency;
//                                                                                    info.currencyName = currency; // В реальном приложении нужно получать название валюты
//                                                                                    info.exchangeRate = exchangeRates.rates.get(currency);
//                                                                                    info.news = news;
//                                                                                    return info;
//                                                                                });
//                                                                    });
//                                                        })
//                                                        .collect(Collectors.toList());
//
//                                        // Ждем завершения ВСЕХ задач по валютам
//                                        return CompletableFuture.allOf(
//                                                currencyInfoFutures.toArray(new CompletableFuture[0])
//                                        ).thenApply(v -> currencyInfoFutures.stream()
//                                                .map(CompletableFuture::join) // Безопасно извлекаем результаты
//                                                .filter(Objects::nonNull)     // Фильтруем null
//                                                .collect(Collectors.toList()));
//                                    });
//                        } else {
//                            System.out.println("Информация о валюте недоступна");
//                            return CompletableFuture.completedFuture(List.<CountryCurrencyInfo>of());
//                        }
//                    }).thenCompose(future -> future); // "Распаковываем" вложенный CompletableFuture
//                })
//                .thenAccept(currencyInfos -> {
//                    // ФИНАЛЬНЫЙ ЭТАП - вывод результатов пользователю
//                    if (currencyInfos != null && !currencyInfos.isEmpty()) {
//                        System.out.println("\n=== ИНФОРМАЦИЯ ПО ВАЛЮТАМ ===");
//
//                        for (CountryCurrencyInfo info : currencyInfos) {
//                            System.out.println("\n--- " + info.currencyCode + " ---");
//                            System.out.println("Страна: " + info.countryName);
//                            System.out.printf("Курс: 1 %s = %.4f %s\n",
//                                    info.currencyCode, info.exchangeRate, "RUB"); // Базовая валюта из предыдущего шага
//
//                            // Выводим новости из страны
//                            if (info.news != null && !info.news.isEmpty()) {
//                                System.out.println("Новости из " + info.countryName + ":");
//                                info.news.forEach(article -> {
//                                    System.out.println("  📰 " + article.title);
//                                    // Обрезаем длинные описания
//                                    if (article.description != null && article.description.length() > 100) {
//                                        System.out.println("     " + article.description.substring(0, 100) + "...");
//                                    }
//                                });
//                            } else {
//                                System.out.println("Новости не найдены");
//                            }
//                        }
//                    }
//                })
//                .exceptionally(throwable -> {
//                    // ОБРАБОТКА ОШИБОК В ЦЕПОЧКЕ
//                    System.err.println("Ошибка при исследовании локации: " + throwable.getMessage());
//                    return null;
//                });
//    }
//
//    /**
//     * ВСПОМОГАТЕЛЬНЫЙ МЕТОД: преобразует название страны в код страны
//     * Используется для NewsAPI который требует коды стран
//     */
//    private String getCountryCode(String countryName) {
//        // Простое сопоставление названий стран с кодами
//        switch (countryName) {
//            case "Россия": return "ru";
//            case "США": return "us";
//            case "Великобритания": return "gb";
//            case "Германия": return "de";
//            case "Франция": return "fr";
//            case "Италия": return "it";
//            case "Испания": return "es";
//            case "Китай": return "cn";
//            case "Япония": return "jp";
//            default: return "us"; // По умолчанию
//        }
//    }
//
//    // ==================== ТОЧКА ВХОДА ====================
//
//    /**
//     * MAIN МЕТОД - КОНСОЛЬНЫЙ ИНТЕРФЕЙС ПОЛЬЗОВАТЕЛЯ
//     *
//     * Реализует интерактивное взаимодействие с пользователем
//     * Единственное место где разрешены блокирующие вызовы (join())
//     */
//    public static void main(String[] args) {
//        AsyncCurrencyExplorer explorer = new AsyncCurrencyExplorer();
//        Scanner scanner = new Scanner(System.in);
//
//        System.out.println("=== ПОИСК ЛОКАЦИЙ, ВАЛЮТ И НОВОСТЕЙ ===");
//        System.out.println("Используются API: GraphHopper, OpenWeatherMap, RestCountries, Frankfurter, NewsAPI");
//
//        // Основной цикл приложения
//        while (true) {
//            System.out.print("\nВведите название локации (или 'quit' для выхода): ");
//            String query = scanner.nextLine().trim();
//
//            // Проверка на выход
//            if ("quit".equalsIgnoreCase(query)) {
//                break;
//            }
//
//            // Валидация ввода
//            if (query.isEmpty()) {
//                System.out.println("Пожалуйста, введите непустой запрос");
//                continue;
//            }
//
//            System.out.println("Поиск локаций...");
//
//            try {
//                // === БЛОКИРУЮЩИЙ ВЫЗОВ (разрешен только для конечного результата) ===
//                // Ждем завершения поиска локаций
//                List<Location> locations = explorer.searchLocations(query).join();
//
//                if (locations.isEmpty()) {
//                    System.out.println("Локации не найдены. Попробуйте другой запрос.");
//                    continue;
//                }
//
//                // Выводим найденные локации
//                System.out.println("\n=== НАЙДЕННЫЕ ЛОКАЦИИ ===");
//                for (int i = 0; i < locations.size(); i++) {
//                    Location loc = locations.get(i);
//                    System.out.printf("%d. %s", i + 1, loc.name);
//                    if (loc.city != null) System.out.printf(", %s", loc.city);
//                    if (loc.country != null) System.out.printf(", %s", loc.country);
//                    System.out.printf(" (%.6f, %.6f)\n", loc.point.lat, loc.point.lng);
//                }
//
//                System.out.print("Выберите номер локации: ");
//                try {
//                    int choice = Integer.parseInt(scanner.nextLine()) - 1;
//
//                    // Проверка валидности выбора
//                    if (choice < 0 || choice >= locations.size()) {
//                        System.out.println("Неверный выбор. Пожалуйста, выберите номер из списка.");
//                        continue;
//                    }
//
//                    System.out.println("\nЗагружаем информацию...");
//                    // === ЗАПУСКАЕМ ВСЮ АСИНХРОННУЮ ЦЕПОЧКУ И ЖДЕМ РЕЗУЛЬТАТ ===
//                    explorer.exploreLocationWithCurrency(query, choice).join();
//
//                } catch (NumberFormatException e) {
//                    System.out.println("Пожалуйста, введите число");
//                }
//            } catch (Exception e) {
//                System.out.println("Ошибка при поиске локаций: " + e.getMessage());
//            }
//        }
//
//        // Корректное завершение работы
//        scanner.close();
//        System.out.println("До свидания!");
//    }
//}