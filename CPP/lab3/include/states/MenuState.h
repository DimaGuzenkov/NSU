#pragma once

#include "states/GameState.h"
#include "Logger.h"


template<typename T>
class MenuState : public IGameState<T>
{
public:
	MenuState(Renderer& renderer, IGameStateListener<T>& listener, const std::string& label, int width, int height);
    ~MenuState() { Logger::info("MenuState deleted"); };

	void applyEvents(EventHandler& eventHandler) override;
    virtual void render(Renderer& renderer) override;
	inline bool isRunning() override { return run; }
protected:
	void createButtons(const std::vector<std::pair<std::string, std::function<void()>>>& buttonData);

	std::vector<std::unique_ptr<Button>> buttons;
	uint32_t background;

	int width;
	int height;
    const std::string label;

	bool run{ true };
    bool active{ true };
};


template<typename T>
MenuState<T>::MenuState(Renderer& renderer, IGameStateListener<T>& listener, const std::string& label, int width, int height) 
    : IGameState<T>(listener), label(label), width(width), height(height)
{
	background = renderer.createRenderTarget(width, height);
    renderer.setCursorEnable();
}


template<typename T>
void MenuState<T>::applyEvents(EventHandler& eventHandler)
{
    if (eventHandler.isQuit()) {
        run = false;
        return;
    }

    auto event = eventHandler.getMenuEvent();
    for (auto& button : buttons)
    {
        if (!active) {
            return;
        }
        button->handleEvent(event);
        
    }
}


template<typename T>
void MenuState<T>::render(Renderer& renderer) {
    renderer.beginRenderToTexture(background);
    renderer.drawTexture("background", Rect(0, 0, width, height));
    //SDL_Texture* bgTex = renderer.getResourceManager().getTexture("background");
    //if (bgTex) {
    //    renderer.drawTexture(bgTex, Rect(0, 0, width, height));
    //    SDL_DestroyTexture(bgTex);
    //}
    //else {
    //    SDL_Log("Failed to load background texture");
    //}

    renderer.drawText(label, "title_font", 50, 50, Color(255, 255, 255, 255));

    renderer.endRenderToTexture();
    renderer.drawTexture(background, Rect(0, 0, width, height));

    for (auto& button : buttons)
    {
        renderer.drawButton(*button, "button_font");
    }
}


template<typename T>
void MenuState<T>::createButtons(const std::vector<std::pair<std::string, std::function<void()>>>& buttonData)
{
    buttons.clear();
    int total = buttonData.size();
    if (total == 0) return;

    // Простая сетка: 2 колонки, но можно сделать как угодно
    int cols = 2;
    int rows = (total + cols - 1) / cols;
    int btnWidth = 200, btnHeight = 50;
    int spacingX = 50, spacingY = 30;
    int startX = (width - (cols * btnWidth + (cols - 1) * spacingX)) / 2;
    int startY = 200;

    for (int i = 0; i < total; ++i) {
        int col = i % cols;
        int row = i / cols;
        int x = startX + col * (btnWidth + spacingX);
        int y = startY + row * (btnHeight + spacingY);
        Rect rect(x, y, btnWidth, btnHeight);

        auto& data = buttonData[i];
        auto button = std::make_unique<Button>(
            data.first,
            rect,
            Color(50, 50, 200),    // normal
            Color(70, 70, 220),    // hover
            Color(30, 30, 180),    // pressed
            Color(100, 100, 100),  // disabled
            Color(255, 255, 255),  // text color
            data.second
        );
        buttons.push_back(std::move(button));
    }
}
