#pragma once

#include <SDL2/SDL.h>
#include <SDL2/SDL_image.h>
#include <SDL2/SDL_ttf.h>
#include <string>
#include <unordered_map>
#include <memory>
#include <nlohmann/json.hpp>
#include "core/Types.h"


class ResourceManager {
public:
    ResourceManager(SDL_Renderer* renderer);
    ~ResourceManager();

    SDL_Texture* getTexture(const std::string& name);
    SDL_Texture* getTextTexture(const std::string& text, const std::string& fontName, Color color);
    TTF_Font* getFont(const std::string& name);
    nlohmann::json getLevel(const std::string name);
    void clearCache();

private:
    SDL_Renderer* renderer;

    std::unordered_map<std::string, SDL_Texture*> textureCache;

    struct TextKey {
        std::string text;
        std::string fontName;
        Color color;
        bool operator==(const TextKey& other) const;
    };
    struct TextKeyHash {
        size_t operator()(const TextKey& k) const;
    };
    std::unordered_map<TextKey, SDL_Texture*, TextKeyHash> textTextureCache;

    std::unordered_map<std::string, TTF_Font*> fontCache;
};
