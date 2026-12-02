#define _USE_MATH_DEFINES
#include "Config.h"
#include "Logger.h"
#include <fstream>


Config& Config::getInstance() {
    static Config instance;
    return instance;
}

bool Config::load(const std::string& filePath) {
    std::ifstream file("resource/config.json");
    if (!file) {
        Logger::error("Failed to open config file: %s\n", "resource/config.json");
        return false;
    }
    try {
        file >> configData;
        loaded = true;
        return true;
    }
    catch (const std::exception& e) {
        Logger::error("Failed to parse config JSON: %s\n", e.what());
        return false;
    }
}

std::string Config::getPath(const std::string& type, const std::string& name) const {
    if (!loaded) {
        Logger::error("Config not loaded!\n");
        return "";
    }
    try {
        return configData["resources"][type][name].get<std::string>();
    }
    catch (...) {
        Logger::error("Resource not found in config: %s/%s\n", type, name);
        return "";
    }
}


FontConfig Config::getFont(std::string name) const
{
    if (!loaded) {
        Logger::error("Config not loaded!\n");
        return { };
    }
    try {
        FontConfig config;
        auto& fontNode = configData["resources"]["fonts"][name];
        config.path = fontNode["path"].get<std::string>();
        config.defaultSize = fontNode["defaultSize"].get<int>();
        return config;
    }
    catch (...) {
        Logger::error("Resource not found in config: fonts/%s\n", name);
        return { };
    }
}


WindowConfig Config::getWindowConfig() const
{
    if (!loaded) return {};
    try {
        WindowConfig cfg;
        auto& wnd = configData["window"];

        cfg.title = wnd["title"].get<std::string>();
        cfg.width = wnd["width"].get<int>();
        cfg.height = wnd["height"].get<int>();
        cfg.fullscreen = wnd.value("fullscreen", false);
        cfg.vsync = wnd.value("vsync", true);

        return cfg;
    }
    catch (...) {
        Logger::error("Failed to parse window config\n");
        return {};
    }
}


SettingsConfig Config::getSettingConfig() const
{
    if (!loaded) return {};
    try {
        SettingsConfig cfg{};
        auto& stg = configData["settings"];

        cfg.fov = stg["fov"].get<float>() * M_PI / 360;
        cfg.visibilityRange = stg["visibility_range"].get<float>();
        cfg.mouseSensitivity = stg["mouse_sensitivity"].get<int>();

        return cfg;
    }
    catch (...) {
        Logger::error("Failed to parse settings config\n");
        return {};
    }
}
