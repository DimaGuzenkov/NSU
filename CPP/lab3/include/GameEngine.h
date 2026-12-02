#pragma once

#include "core/Shape.h"
#include "core/GameObjects.h"
#include "core/GameScene.h"
#include "EventHandler.h"
#include "Action.h"
#include <PathFinder.h>





class GameEngine : public ActionVisitor {
public:
	GameEngine(std::unique_ptr<GameScene> scene, std::unique_ptr<PathFinder> pathFinder);

	void updateScene(const PlayingEvent& event) const;
	inline const GameScene& getScene() const { return *gameScene; }

	virtual bool visit(MoveAction& action) const override;
	virtual bool visit(AttackAction& action) const override;
	virtual bool visit(RequestPathAction& action) const override;
private:
	void stringPulling(std::deque<Point>& path) const;

	

	std::unique_ptr<GameScene> gameScene;
	std::unique_ptr<PathFinder> pathFinder;
};
