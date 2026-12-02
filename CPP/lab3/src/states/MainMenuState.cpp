#include "states/MainMenuState.h"
#include "render/Renderer.h"


MainMenuState::MainMenuState(Renderer& renderer, IGameStateListener<StateContext>& listener, std::string label, int width, int height) 
    : MenuState<StateContext>(renderer, listener, label, width, height)
{
    std::vector<std::pair<std::string, std::function<void()>>> buttonData = {
        {"Play", [this]() { this->active = false; this->listener.onGameStateChange(StateContext{StateName::playing, selectedLevel}); }},
        {"Exit", [this]() { run = false; }}
    };
    createButtons(buttonData);
}

//void MainMenuState::render(Renderer& renderer)
//{
//    renderer.beginRenderToTexture(background);
//    //renderer.clear(Color(0, 0, 0, 0)); // прозрачный фон
//
//    // Загружаем фоновое изображение через ResourceManager
//    SDL_Texture* bgTex = renderer.getResourceManager().getTexture("background");
//    if (bgTex) {
//        renderer.drawTexture(bgTex, Rect(0, 0, width, height));
//        SDL_DestroyTexture(bgTex); // можно уничтожить, так как мы уже скопировали
//    }
//    else {
//        SDL_Log("Failed to load background texture");
//    }
//
//    renderer.drawText(label, "title_font", 50, 50, Color(255, 255, 255, 255));
//
//    renderer.endRenderToTexture();
//    renderer.drawTexture(background, Rect(0, 0, width, height));
//
//    for (auto& button : buttons)
//    {
//        renderer.drawButton(*button, "button_font");
//    }
//}


void LevelChooseState::render(Renderer& renderer)
{
}


EndGameState::EndGameState(Renderer& renderer, IGameStateListener<StateContext>& listener, bool win, int width, int height) 
    : MenuState(renderer, listener, win ? "You Win!" : "You Dead!", width, height)
{
    std::vector<std::pair<std::string, std::function<void()>>> buttonData = {
        {"Menu", [this]() { this->active = false; this->listener.onGameStateChange(StateContext{StateName::mainmenu}); }}
    };
    createButtons(buttonData);
}

//void EndGameState::render(Renderer& renderer)
//{
//    renderer.beginRenderToTexture(background);
//    renderer.clear(Color(0, 0, 0, 0));
//
//    SDL_Texture* bgTex = renderer.getResourceManager().getTexture("background");
//    if (bgTex) {
//        renderer.drawTexture(bgTex, Rect(0, 0, width, height));
//        SDL_DestroyTexture(bgTex);
//    }
//    renderer.drawText(label, "title_font", 200, 100, Color(255, 255, 255, 255));
//
//    renderer.endRenderToTexture();
//}
