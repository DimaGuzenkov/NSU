#include "core/GameScene.h"
#include "core/Shape.h"
#include "Logger.h"
#include <algorithm>


void GameScene::update()
{
    removeDead();
    addNewObjects();
    updateGameStatus();
}

void GameScene::addObject(std::shared_ptr<GameObject> obj) 
{
    newObjects.push_back(obj);
}

void GameScene::addNewObjects() 
{
    for (auto& obj : newObjects) {
        addNewObject(obj);
    }

    newObjects.clear();
}

void GameScene::addNewObject(std::shared_ptr<GameObject> obj)
{
    gameObjects.push_back(obj);
    switch (obj->getType()) {
        case ObjectType::Player:
            player = std::static_pointer_cast<Player>(obj);
            break;
        case ObjectType::Enemy:
            enemies.push_back(obj);
            break;
        case ObjectType::Bullet:
            bullets.push_back(std::static_pointer_cast<Bullet>(obj));
            break;
        default: break;
    }
}

void GameScene::updateGameStatus()
{
    if (player && player->deleted()) {
        status = GameStatus::Death;
        return;
    }

    if (enemies.empty()) {
        status = GameStatus::Win;
    }
}

void GameScene::removeDead()
{
    gameObjects.erase(
        std::remove_if(gameObjects.begin(), gameObjects.end(),
            [](const auto& obj) { return obj->deleted(); }),
        gameObjects.end()
    );

    enemies.erase(
        std::remove_if(enemies.begin(), enemies.end(),
            [](const auto& obj) { return obj->deleted(); }),
        enemies.end()
    );

    bullets.erase(
        std::remove_if(bullets.begin(), bullets.end(),
            [](const auto& obj) { return obj->deleted(); }),
        bullets.end()
    );
}
