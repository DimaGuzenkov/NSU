//#pragma once
//#include <vector>
//#include <memory>
//#include <string>
//#include <functional>
//#include "core/GameScene.h"
//#include "ui/UIElements.h"
//#include "render/Renderer.h"
//#include "states/GameState.h"
//
//enum modes { quit, menu, ingame, pause };
//
//class Modes {
//public:
//    explicit Modes(modes m = menu) : mode(m) {}
//    modes& operator=(const modes& m);
//    bool operator==(const modes& m) const noexcept { return mode == m; }
//    bool operator!=(const modes& m) const noexcept { return mode != m; }
//    modes get_mode() const noexcept { return mode; }
//private:
//    modes mode;
//};
//
//
//template<typename T>
//class MenuManager : public IGameState<T> {
//public:
//    MenuManager(Renderer& renderer);
//    ~MenuManager();
//
//    void init();
//
//    bool run() const noexcept { return mode != quit; }
//    void apply_event(const SDL_Event& event);
//    void render() override;
//
//private:
//    void main_menu();
//    void start_game(const std::string& path);
//    void pause_menu();
//    void endgame_menu();
//    void apply_menu_event(const SDL_Event& event);
//    void create_buttons(const std::vector<std::pair<std::string, std::function<void()>>>& buttonData);
//
//    Modes mode;
//    std::vector<std::unique_ptr<Button>> buttons;
//    SDL_Texture* background;
//    Renderer& renderer;
//
//    int width;
//    int height;
//};