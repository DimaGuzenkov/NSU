#pragma once

#define _USE_MATH_DEFINES
#include <iostream>
#include <SDL2/SDL.h>
#include "core/GameObjects.h"
#include "EventHandler.h"


enum class GameStatus {
    Play,
    Death,
    Win
};


class GameScene {
public:
    GameScene(int map_width = 0, int map_height = 0) : map_width(map_height), map_height(map_height) {}

    void update();
    inline const PlayingEvent& getEvent() { return event; }

    auto& getObjects() const noexcept { return gameObjects; }

    inline const Point& getPlayerPos() const noexcept { return player->getForm().getPos(); }
    inline auto getPlayer() const { return player; }

    inline auto getEnemies() { return enemies; }

    void addObject(std::shared_ptr<GameObject> obj);
    inline int getMapWidth() const noexcept { return map_width; }
    inline int getMapHeight() const noexcept { return map_height; }

    GameStatus getGameStatus() const noexcept { return status; }
private:
    void removeDead();
    void addNewObjects();
    void addNewObject(std::shared_ptr<GameObject> obj);
    void updateGameStatus();

    int map_width;
    int map_height;
    GameStatus status{ GameStatus::Play };
    PlayingEvent event{};

    std::vector<std::shared_ptr<GameObject>> gameObjects;
    std::vector<std::shared_ptr<GameObject>> newObjects;
    std::vector<std::shared_ptr<GameObject>> enemies;
    std::vector<std::shared_ptr<Bullet>> bullets;
    std::shared_ptr<Player> player;

    bool updatable{ true };
};

float distanse(GameScene& scene, float angle, Point& cord);
