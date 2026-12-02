cmake_minimum_required(VERSION 3.14)
project(GameOfMagic)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# Находим зависимости через vcpkg
find_package(SDL2 CONFIG REQUIRED)
find_package(SDL2_image CONFIG REQUIRED)
find_package(SDL2_ttf CONFIG REQUIRED)
find_package(nlohmann_json CONFIG REQUIRED)

# ========== Собираем все исходники игры (кроме main.cpp) в библиотеку ==========
file(GLOB_RECURSE ALL_SOURCES "src/*.cpp")
# Исключаем main.cpp (он нужен только для игры)
list(REMOVE_ITEM ALL_SOURCES "${CMAKE_SOURCE_DIR}/src/main.cpp")

add_library(GameOfMagicLib STATIC ${ALL_SOURCES})

# Подключаем заголовки
target_include_directories(GameOfMagicLib PUBLIC ${CMAKE_SOURCE_DIR}/include)

# Линкуем зависимости к библиотеке (они будут унаследованы теми, кто линкуется с ней)
target_link_libraries(GameOfMagicLib
    SDL2::SDL2
    SDL2_image::SDL2_image
    SDL2_ttf::SDL2_ttf
    nlohmann_json::nlohmann_json
)

# ========== Основная игра (исполняемый файл) ==========
add_executable(${PROJECT_NAME} WIN32 src/main.cpp)
target_link_libraries(${PROJECT_NAME}
    GameOfMagicLib
    SDL2::SDL2main  # требуется для WIN32
)

# ========== Копирование ресурсов ==========
add_custom_command(TARGET ${PROJECT_NAME} POST_BUILD
    COMMAND ${CMAKE_COMMAND} -E copy_directory
        ${CMAKE_SOURCE_DIR}/resource
        $<TARGET_FILE_DIR:${PROJECT_NAME}>/resource
)

# ========== Копирование DLL (только для игры) ==========
if(WIN32 AND COMMAND vcpkg_copy_dlls)
    vcpkg_copy_dlls(${CMAKE_CURRENT_BINARY_DIR})
endif()

# ========== Подключаем тесты, если включены ==========
option(BUILD_TESTS "Build tests" ON)
if(BUILD_TESTS)
    add_subdirectory(tests)
endif()
