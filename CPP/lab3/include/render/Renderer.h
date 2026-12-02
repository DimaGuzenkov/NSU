#pragma once
#include <SDL2/SDL.h>
#include "core/Types.h"
#include "render/ResourceManager.h"
#include <memory>
#include "ui/UIElements.h"
#include "render/GameFrame.h"
#include "GameEngine.h"

class Renderer {
public:
    Renderer(SDL_Window* window, int width, int height);
    ~Renderer();

    // Доступ к SDL_Renderer (если нужен для совместимости)
    SDL_Renderer* getSDLRenderer() const { return sdlRenderer; }

    void clear(const Color& color = Color(0, 0, 0, 255));
    void present();
    void setCursorEnable();
    void setCursorDisable();

    void drawRect(int x, int y, int w, int h, const Color& color);
    void drawRect(const Rect& rect, const Color& color) { drawRect(rect.x, rect.y, rect.w, rect.h, color); }
    void drawTexture(uint32_t tex, int x, int y, int w, int h);
    void drawTexture(uint32_t tex, const Rect& dest);
    void drawTexture(uint32_t tex, const Rect& src, const Rect& dest);

    void drawTexture(const std::string& name, const Rect& dest);

    void beginRenderToTexture(uint32_t target);
    void endRenderToTexture();

    uint32_t createRenderTarget(int width, int height, bool streaming = false);

    // Рисование текста (использует ResourceManager)
    void drawText(const std::string& text, const std::string& fontName,
        int x, int y, const Color& color = Color(255, 255, 255, 255));

    void drawButton(const Button& button, const std::string& fontName);
    void frameToTexture(uint32_t texture, const GameFrame& frame) const;

    // Доступ к ResourceManager
    ResourceManager& getResourceManager() { return *resources; }

    // Размеры окна
    int getWidth() const { return width; }
    int getHeight() const { return height; }

private:
    SDL_Window* window;
    SDL_Renderer* sdlRenderer;
    int width, height;
    std::vector<SDL_Texture*> textures;
    std::unique_ptr<ResourceManager> resources;
};