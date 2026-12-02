#include "render/ResourceManager.h"
#include "Config.h"
#include <boost/container_hash/hash.hpp>
#include <fstream>
#include <Logger.h>


bool ResourceManager::TextKey::operator==(const TextKey& other) const {
    return text == other.text && fontName == other.fontName &&
        color.r == other.color.r && color.g == other.color.g && 
        color.b == other.color.b && color.a == other.color.a;
}


size_t ResourceManager::TextKeyHash::operator()(const TextKey& key) const {
    std::size_t seed = 0;
    boost::hash_combine(seed, key.text);
    boost::hash_combine(seed, key.fontName);
    boost::hash_combine(seed, static_cast<uint32_t>(key.color));
    return seed;
}


ResourceManager::ResourceManager(SDL_Renderer* renderer) : renderer(renderer) {}


ResourceManager::~ResourceManager() {
    clearCache();
}


SDL_Texture* ResourceManager::getTexture(const std::string& name) {
    auto it = textureCache.find(name);
    if (it != textureCache.end()) {
        return it->second;
    }

    auto path = Config::getInstance().getPath("textures", name);

    // Загружаем изображение
    SDL_Surface* surf = IMG_Load(path.c_str());
    if (!surf) {
        SDL_Log("Failed to load texture %s: %s", path.c_str(), IMG_GetError());
        return nullptr;
    }
    SDL_Texture* tex = SDL_CreateTextureFromSurface(renderer, surf);
    SDL_FreeSurface(surf);
    if (!tex) {
        SDL_Log("Failed to create texture from %s: %s", path.c_str(), SDL_GetError());
        return nullptr;
    }
    textureCache[name] = tex;
    return tex;
}


TTF_Font* ResourceManager::getFont(const std::string& name) {
    auto it = fontCache.find(name);
    if (it != fontCache.end()) {
        return it->second;
    }

    auto fontConfig = Config::getInstance().getFont(name);

    TTF_Font* font = TTF_OpenFont(fontConfig.path.c_str(), fontConfig.defaultSize);
    if (!font) {
        SDL_Log("Failed to load font %s: %s", name.c_str(), TTF_GetError());
        return nullptr;
    }
    fontCache[name] = font;
    return font;
}

nlohmann::json ResourceManager::getLevel(const std::string name)
{
    std::string path = Config::getInstance().getPath("levels", name);
    std::ifstream in(path);
    if (!in) {
        SDL_Log("No level %s\n", path.c_str());
    }
    
    nlohmann::json level;
    try {
        in >> level;
    }
    catch (const nlohmann::json::parse_error& e) {
        SDL_LogError(SDL_LOG_CATEGORY_APPLICATION, "JSON parse error: %s", e.what());
        return nullptr;
    }
    return level;
}


SDL_Texture* ResourceManager::getTextTexture(const std::string& text, const std::string& fontName, Color color) {
    TextKey key{ text, fontName, color };
    auto it = textTextureCache.find(key);
    if (it != textTextureCache.end()) {
        return it->second;
    }

    TTF_Font* font = getFont(fontName);
    if (!font) return nullptr;

    SDL_Surface* surf = TTF_RenderText_Blended(font, text.c_str(), { color.r, color.g, color.b, color.a });
    if (!surf) {
        SDL_Log("Failed to render text: %s", TTF_GetError());
        return nullptr;
    }
    SDL_Texture* tex = SDL_CreateTextureFromSurface(renderer, surf);
    SDL_FreeSurface(surf);
    if (!tex) {
        SDL_Log("Failed to create texture from text: %s", SDL_GetError());
        return nullptr;
    }
    textTextureCache[key] = tex;
    return tex;
}


void ResourceManager::clearCache() {
    for (auto& pair : textureCache) {
        SDL_DestroyTexture(pair.second);
    }
    textureCache.clear();

    for (auto& pair : textTextureCache) {
        SDL_DestroyTexture(pair.second);
    }
    textTextureCache.clear();

    for (auto& pair : fontCache) {
        TTF_CloseFont(pair.second);
    }
    fontCache.clear();
}
