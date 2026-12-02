enable_testing()

find_package(GTest CONFIG REQUIRED)

# Собираем все тестовые файлы (глобально)
set(TEST_SOURCES
    main_test.cpp
    core/Shape_test.cpp
    core/CollisionSystem_test.cpp
    AStar_test.cpp
    # добавьте другие файлы, если есть
)
message(STATUS "Test sources: ${TEST_SOURCES}")

add_executable(tests ${TEST_SOURCES})

# Подключаем заголовки основного проекта
target_include_directories(tests PRIVATE ${CMAKE_SOURCE_DIR}/include)

# Линкуем с библиотекой игрового кода и Google Test
target_link_libraries(tests
    GameOfMagicLib          # наша библиотека с игровой логикой
    GTest::gtest
    GTest::gmock
)

# Регистрируем тесты в CTest
add_test(NAME tests COMMAND tests)

# (Опционально) Если нужно копировать ресурсы для тестов – сделайте аналогично.