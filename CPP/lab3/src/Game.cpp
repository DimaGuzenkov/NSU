#include "Game.h"
#include <SDL2/SDL.h>
#include <SDL2/SDL_ttf.h>
#include <SDL2/SDL_image.h>
#include <string>
#include "Config.h"
#include "states/MainMenuState.h"
#include "states/GameManager.h"
#include "states/StateContext.h"



Game::Game() {
    if (SDL_Init(SDL_INIT_EVERYTHING) != 0) {
        SDL_LogError(SDL_LOG_CATEGORY_APPLICATION, "SDL_Init Error: %s", SDL_GetError());
        return;
    }
    if (IMG_Init(IMG_INIT_JPG | IMG_INIT_AVIF) != 0) {
        SDL_LogError(SDL_LOG_CATEGORY_APPLICATION, "IMG_Init Error: %s", SDL_GetError());
        return;
    }
    if (TTF_Init() != 0) {
        SDL_LogError(SDL_LOG_CATEGORY_APPLICATION, "TTF_Init Error: %s", SDL_GetError());
        return;
    }

    wc = Config::getInstance().getWindowConfig();
    sc = Config::getInstance().getSettingConfig();
    window = SDL_CreateWindow(wc.title.c_str(), SDL_WINDOWPOS_CENTERED, SDL_WINDOWPOS_CENTERED, wc.width, wc.height, SDL_WINDOW_SHOWN);
    renderer = std::make_unique<Renderer>(window, wc.width, wc.height);
    onGameStateChange(StateContext{ StateName::mainmenu });
    checkStateChanging();
}


Game::~Game() {
    renderer.reset();
    SDL_DestroyWindow(window);
    TTF_Quit();
    IMG_Quit();
    SDL_Quit();
}

void Game::onGameStateChange(StateContext newStateContext)
{
    switch (newStateContext.state) {
        case StateName::mainmenu:
            newState = std::make_unique<MainMenuState>(*renderer, *this, wc.title, wc.width, wc.height);
            break;
        case StateName::levelchoose:
            break;
        case StateName::playing:
            newState = std::make_unique<GameManager>(*renderer, *this, newStateContext.levelName, wc.width, wc.height);
            break;
        case StateName::endgame:
            newState = std::make_unique<EndGameState>(*renderer, *this, newStateContext.victory, wc.width, wc.height);
    }
}


void Game::checkStateChanging()
{
    if (newState) {
        currentState = std::move(newState);
        newState = nullptr;
    }
}


void Game::start() {
    while (currentState->isRunning()) {
        eventHandler.updateEvents();
        currentState->applyEvents(eventHandler);
        checkStateChanging();
        renderer->clear();
        currentState->render(*renderer);
        renderer->present();
    }
}
