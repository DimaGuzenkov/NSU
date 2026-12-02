#pragma once

#include <SDL2/SDL.h>
#include <SDL2/SDL_ttf.h>
#include <SDL2/SDL_image.h>
#include "Game.h"
#include "Config.h"


// using TexturePtr = std::unique_ptr<SDL_Texture, decltype(&SDL_DestroyTexture)>;
// using SurfacePtr = std::unique_ptr<SDL_Surface, decltype(&SDL_FreeSurface)>;


//void start_game(SDL_Renderer* renderer) {
//    MenuManager manager(renderer);
//    SDL_Event event;
//    while (manager.run()) {
//        while (SDL_PollEvent(&event)) {
//            manager.apply_event(event);
//        }
//        SDL_RenderClear(renderer);
//        manager.render();
//        SDL_RenderPresent(renderer);
//    }
//}


int main(int argc, char* argv[]) {
    Config::getInstance().load();
    Game game{};
    try {
        game.start();
    }
    catch (const std::runtime_error& ex) {
        game.~Game();
    }
    //
    //if (SDL_Init(SDL_INIT_EVERYTHING) != 0) {
    //    SDL_LogError(SDL_LOG_CATEGORY_APPLICATION, "SDL_Init Error: %s", SDL_GetError());
    //    return 1;
    //}
    //if (IMG_Init(IMG_INIT_JPG) != 0) {
    //    SDL_LogError(SDL_LOG_CATEGORY_APPLICATION, "IMG_Init Error: %s", SDL_GetError());
    //    return 1;
    //}
    //if (TTF_Init() != 0) {
    //    SDL_LogError(SDL_LOG_CATEGORY_APPLICATION, "TTF_Init Error: %s", SDL_GetError());
    //    return 1;
    //}
    //SDL_Window* window = SDL_CreateWindow(game_name.c_str(), SDL_WINDOWPOS_CENTERED, SDL_WINDOWPOS_CENTERED, width, height, SDL_WINDOW_SHOWN);
    //SDL_Renderer* renderer = SDL_CreateRenderer(window, -1, SDL_RENDERER_ACCELERATED | SDL_RENDERER_PRESENTVSYNC | SDL_RENDERER_TARGETTEXTURE);
    //
    //start_game(renderer);
    //
    //SDL_DestroyRenderer(renderer);
    //SDL_DestroyWindow(window);
    //TTF_Quit();
    //IMG_Quit();
    //SDL_Quit();
    return 0;
}
