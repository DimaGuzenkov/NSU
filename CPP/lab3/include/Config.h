#pragma once
#include <string>
#include <nlohmann/json.hpp>


struct FontConfig {
    std::string path;
    int defaultSize;
};


struct WindowConfig {
    std::string title;
    int width;
    int height;
    bool fullscreen;
    bool vsync;
};


struct SettingsConfig {
    float fov;
    float visibilityRange;
    float mouseSensitivity;
};


class Config {
public:
    // Получить единственный экземпляр класса
    static Config& getInstance();

    // Загрузить конфиг из файла (вызвать один раз при старте)
    bool load(const std::string& filePath = "config.json");

    // Получить путь к ресурсу по его типу и имени
    std::string getPath(const std::string& type, const std::string& name) const;

    FontConfig getFont(std::string name) const;

    WindowConfig getWindowConfig() const;

    SettingsConfig getSettingConfig() const;

private:
    Config() = default;
    nlohmann::json configData;
    bool loaded = false;
};
