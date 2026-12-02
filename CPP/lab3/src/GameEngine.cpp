#include "GameEngine.h"
#include <Logger.h>
#include "core/CollisionSystem.h"
#include <render/RayCaster.h>


GameEngine::GameEngine(std::unique_ptr<GameScene> scene, std::unique_ptr<PathFinder> pathFinder)
	: gameScene(std::move(scene)), pathFinder(std::move(pathFinder))
{
}


void GameEngine::updateScene(const PlayingEvent& event) const
{
    auto& gameObjects = gameScene->getObjects();
    for (auto& object : gameObjects) {
        auto& actions = object->act(event);
        for (auto& action : actions) {
            action->accept(*this);
        }
    }

    gameScene->update();
}

bool GameEngine::visit(MoveAction& action) const
{
    auto& form = action.actor->getForm();
    form.move(action.offset);
    auto& game_objects = gameScene->getObjects();
    for (auto& object : game_objects)
    {
        if (object.get() == action.actor) continue;
        auto info = CollisionSystem::getCollisionInfo(form, object->getForm());
        if (info.hit) {
            CollisionSystem::resolveCollision(form, action.offset, info);
            action.actor->touch(*object);
            object->touch(*action.actor);
        }
    }
    return true;
}

bool GameEngine::visit(AttackAction& action) const
{
    gameScene->addObject(action.target);
    return true;
}

bool GameEngine::visit(RequestPathAction& action) const
{
    action.path.dropLifeTime();
    Point start = action.path.isEmpty() ? action.form.getPos() : action.path.getPath().back();
    if (pathFinder->isSamePos(start, gameScene->getPlayerPos())) {
        return !action.path.isEmpty();
    }
    pathFinder->findPath(
        action.path.getPath(),
        gameScene->getPlayerPos(),
        action.form.getBbRadius(),
        gameScene->getEnemies(),
        gameScene->getObjects());
    return !action.path.isEmpty();
}


void GameEngine::stringPulling(std::deque<Point>& path) const {
    if (path.size() < 3) return;

    for (auto it = path.begin() + 1; it != path.end() - 1; ) {
        auto prev = it - 1;
        auto next = it + 1;
        auto dest = (*next - *prev).normalized();
        auto info = RayCaster::getFirstHit(*prev, dest, gameScene->getObjects());
        if (info.distance * info.distance > (*next - *prev).lengthSq()) {
            it = path.erase(it);
        }
        else {
            ++it;
        }
    }
}
