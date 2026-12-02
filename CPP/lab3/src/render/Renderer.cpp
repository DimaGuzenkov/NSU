#include "render/Renderer.h"
#include <SDL2/SDL_image.h>
#include <SDL2/SDL_ttf.h>
#include <Logger.h>

Renderer::Renderer(SDL_Window* window, int w, int h)
    : window(window), width(w), height(h) {
    sdlRenderer = SDL_CreateRenderer(window, -1, SDL_RENDERER_ACCELERATED | SDL_RENDERER_PRESENTVSYNC | SDL_RENDERER_TARGETTEXTURE);
    if (!sdlRenderer) {
        SDL_LogError(SDL_LOG_CATEGORY_APPLICATION, "SDL_CreateRenderer failed: %s", SDL_GetError());
        return;
    }
    resources = std::make_unique<ResourceManager>(sdlRenderer);
}

Renderer::~Renderer() {
    for (auto texture : textures) {
        SDL_DestroyTexture(texture);
    }
    if (sdlRenderer) SDL_DestroyRenderer(sdlRenderer);
}

void Renderer::clear(const Color& color) {
    
    SDL_RenderClear(sdlRenderer);
}

void Renderer::present() {
    SDL_RenderPresent(sdlRenderer);
}

void Renderer::setCursorEnable()
{
    SDL_SetRelativeMouseMode(SDL_FALSE);
    SDL_ShowCursor(SDL_ENABLE);
}

void Renderer::setCursorDisable()
{
    SDL_SetRelativeMouseMode(SDL_TRUE);
    SDL_ShowCursor(SDL_DISABLE);
}

void Renderer::drawRect(int x, int y, int w, int h, const Color& color) {
    SDL_SetRenderDrawColor(sdlRenderer, color.r, color.g, color.b, color.a);
    SDL_Rect rect = { x, y, w, h };
    SDL_RenderFillRect(sdlRenderer, &rect);
}

void Renderer::drawTexture(uint32_t tex, int x, int y, int w, int h) {
    SDL_Rect dest = { x, y, w, h };
    auto texture = textures[tex];
    SDL_RenderCopy(sdlRenderer, texture, nullptr, &dest);
}

void Renderer::drawTexture(uint32_t tex, const Rect& dest) {
    drawTexture(tex, dest.x, dest.y, dest.w, dest.h);
}

void Renderer::drawTexture(uint32_t tex, const Rect& src, const Rect& dest) {
    SDL_Rect srcRect = { src.x, src.y, src.h, src.w };
    SDL_Rect destRect = { dest.x, dest.y, dest.h, dest.w };
    auto texture = textures[tex];
    SDL_RenderCopy(sdlRenderer, texture, &srcRect, &destRect);
}

void Renderer::drawTexture(const std::string& name, const Rect& dest)
{
    auto texture = resources->getTexture(name);
    SDL_Rect destRect = { dest.x, dest.y, dest.h, dest.w };
    SDL_RenderCopy(sdlRenderer, texture, nullptr, &destRect);
}

void Renderer::drawText(const std::string& text, const std::string& fontName, int x, int y, const Color& color) {
    SDL_Texture* tex = resources->getTextTexture(text, fontName, { color.r, color.g, color.b, color.a });
    if (!tex) return;
    int w, h;
    SDL_QueryTexture(tex, nullptr, nullptr, &w, &h);
    SDL_Rect dest = { x, y, w, h };
    SDL_RenderCopy(sdlRenderer, tex, nullptr, &dest);
}


void Renderer::drawButton(const Button& button, const std::string& fontName) {
    const Rect& rect = button.getRect();
    Color bg = button.getCurrentBgColor();
    drawRect(rect, bg);

    // Текст
    Color textColor = button.getTextColor();
    drawText(button.getText(), fontName, rect.x + 10, rect.y + (rect.h - 20) / 2, textColor);
}


void Renderer::frameToTexture(uint32_t textureId, const GameFrame& frame) const {
    auto texture = textures[textureId];
    void* pixels;
    int pitch;
    if (SDL_LockTexture(texture, nullptr, &pixels, &pitch) != 0) {
        Logger::error("Cant lock frame texture");
        return;
    }
    uint32_t* dst = static_cast<uint32_t*>(pixels);
    const uint32_t* src = frame.get_frame_data();
    for (int y = 0; y < height; ++y) {
        for (int x = 0; x < width; ++x) {
            dst[y * width + x] = src[x * height + y];
        }
    }
    SDL_UnlockTexture(texture);
}


void Renderer::beginRenderToTexture(uint32_t target) {
    auto texture = textures[target];
    SDL_SetRenderTarget(sdlRenderer, texture);
    //SDL_SetRenderDrawColor(sdlRenderer, 0, 0, 0, 0);
}

void Renderer::endRenderToTexture() {
    SDL_SetRenderTarget(sdlRenderer, nullptr);
}


uint32_t Renderer::createRenderTarget(int w, int h, bool streaming) {
    
    auto texture = SDL_CreateTexture(sdlRenderer,
        SDL_PIXELFORMAT_RGBA8888,
        streaming ? SDL_TEXTUREACCESS_STREAMING : SDL_TEXTUREACCESS_TARGET,
        w, h);

    if (!texture) {
        SDL_LogError(SDL_LOG_CATEGORY_APPLICATION, "Failed to create render target for background. Width and height %d %d", width, height);
    }
    textures.push_back(texture);
    return textures.size() - 1;
}
