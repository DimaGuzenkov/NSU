//#include "ui/MenuManager.h"
//#include <SDL2/SDL.h>
//#include <SDL2/SDL_image.h>
//#include <iostream>
//#include "Config.h"
//
//
//MenuManager::MenuManager(Renderer& renderer) : renderer(renderer) 
//{
//    auto windowConfig = Config::getInstance().getWindowConfig();
//    width = windowConfig.width;
//    height = windowConfig.height;
//
//    background = renderer.createRenderTarget(width, height);
//    if (!background) {
//        SDL_LogError(SDL_LOG_CATEGORY_APPLICATION, "Failed to create render target for background");
//    }
//    main_menu();
//}
//
//MenuManager::~MenuManager() {
//    if (background) SDL_DestroyTexture(background);
//}
//
////void MenuManager::create_buttons(const std::vector<std::pair<std::string, std::function<void()>>>& buttonData) {
////    buttons.clear();
////    int total = buttonData.size();
////    if (total == 0) return;
////
////    // Простая сетка: 2 колонки, но можно сделать как угодно
////    int cols = 2;
////    int rows = (total + cols - 1) / cols;
////    int btnWidth = 200, btnHeight = 50;
////    int spacingX = 50, spacingY = 30;
////    int startX = (width - (cols * btnWidth + (cols - 1) * spacingX)) / 2;
////    int startY = 200;
////
////    for (int i = 0; i < total; ++i) {
////        int col = i % cols;
////        int row = i / cols;
////        int x = startX + col * (btnWidth + spacingX);
////        int y = startY + row * (btnHeight + spacingY);
////        Rect rect(x, y, btnWidth, btnHeight);
////
////        auto& data = buttonData[i];
////        auto button = std::make_unique<Button>(
////            data.first,
////            rect,
////            Color(50, 50, 200),    // normal
////            Color(70, 70, 220),    // hover
////            Color(30, 30, 180),    // pressed
////            Color(100, 100, 100),  // disabled
////            Color(255, 255, 255),  // text color
////            data.second
////        );
////        buttons.push_back(std::move(button));
////    }
////}
//
////void MenuManager::main_menu() {
////    mode = menu;
////
////    std::vector<std::pair<std::string, std::function<void()>>> buttonData = {
////        {"Play", [this]() { start_game("level1"); }},
////        {"Exit", [this]() { mode = quit; }}
////    };
////    create_buttons(buttonData);
////
////    // Создаём фон в текстуре-мишени
////    renderer.beginRenderToTexture(background);
////    renderer.clear(Color(0, 0, 0, 0)); // прозрачный фон
////
////    // Загружаем фоновое изображение через ResourceManager
////    SDL_Texture* bgTex = renderer.getResourceManager().getTexture("background");
////    if (bgTex) {
////        renderer.drawTexture(bgTex, Rect(0, 0, width, height));
////        SDL_DestroyTexture(bgTex); // можно уничтожить, так как мы уже скопировали
////    }
////    else {
////        SDL_Log("Failed to load background texture");
////    }
////
////    // Заголовок
////    renderer.drawText(game_name, "title_font", 50, 50, Color(255, 255, 255, 255));
////
////    renderer.endRenderToTexture();
////}
//
////void MenuManager::start_game(const std::string& path) {
////    mode = ingame;
////    scene.read(path);
////}
//
////void MenuManager::pause_menu() {
////    mode = pause;
////
////    std::vector<std::pair<std::string, std::function<void()>>> buttonData = {
////        {"Resume", [this]() { mode = ingame; }},
////        {"Menu", [this]() { main_menu(); }}
////    };
////    create_buttons(buttonData);
////
////    renderer.beginRenderToTexture(background);
////    renderer.clear(Color(0, 0, 0, 0));
////
////    // Можно просто скопировать старый фон, но для простоты загрузим заново
////    SDL_Texture* bgTex = renderer.getResourceManager().getTexture("resourse/assets/textures/Background.png");
////    if (bgTex) {
////        renderer.drawTexture(bgTex, Rect(0, 0, width, height));
////        SDL_DestroyTexture(bgTex);
////    }
////    renderer.drawText("PAUSE", "title_font", 250, 100, Color(255, 255, 0, 255));
////
////    renderer.endRenderToTexture();
////}
//
////void MenuManager::endgame_menu() {
////    mode = menu;
////
////    std::vector<std::pair<std::string, std::function<void()>>> buttonData = {
////        {"Menu", [this]() { main_menu(); }}
////    };
////    create_buttons(buttonData);
////
////    std::string label = (scene.get_game_status() == win) ? "You Win!" : "You Dead!";
////
////    renderer.beginRenderToTexture(background);
////    renderer.clear(Color(0, 0, 0, 0));
////
////    SDL_Texture* bgTex = renderer.getResourceManager().getTexture("resourse/assets/textures/Background.png");
////    if (bgTex) {
////        renderer.drawTexture(bgTex, Rect(0, 0, width, height));
////        SDL_DestroyTexture(bgTex);
////    }
////    renderer.drawText(label, "title_font", 200, 100, Color(255, 255, 255, 255));
////
////    renderer.endRenderToTexture();
////}
//
//void MenuManager::apply_event(const SDL_Event& event) {
//    if (event.type == SDL_QUIT) {
//        mode = quit;
//        return;
//    }
//
//    if (event.type == SDL_KEYDOWN) {
//        if (mode == ingame && event.key.keysym.sym == SDLK_ESCAPE) {
//            pause_menu();
//            return;
//        }
//        else if (mode == pause && event.key.keysym.sym == SDLK_ESCAPE) {
//            mode = ingame;
//            scene.get_event().clean();
//            return;
//        }
//    }
//
//    if (mode == ingame) {
//        scene.apply_event(event);
//    }
//    else {
//        apply_menu_event(event);
//    }
//}
//
//void MenuManager::apply_menu_event(const SDL_Event& event) {
//    for (auto& button : buttons) {
//        button->handleEvent(event);
//    }
//}
//
//void MenuManager::render() {
//    if (mode == ingame) {
//        scene.render();
//        if (scene.get_game_status() == play) {
//            // Обновляем фоновую текстуру данными из буфера игры
//            SDL_UpdateTexture(background, nullptr,
//                scene.get_frame().get_frame_data(),
//                width * sizeof(uint32_t));
//            renderer.drawTexture(background, Rect(0, 0, width, height));
//        }
//        else {
//            endgame_menu();
//            render(); // рекурсивно отрисовываем меню
//        }
//    }
//    else {
//        // Рисуем подготовленный фон
//        renderer.drawTexture(background, Rect(0, 0, width, height));
//        // Рисуем кнопки поверх
//        for (auto& button : buttons) {
//            renderer.drawButton(*button, "button_font");
//        }
//    }
//}