#include "core/SceneCreator.h"
#include "core/ObjectFactory.h"


std::unique_ptr<GameScene> LevelParser::createScene(nlohmann::json& level) {
	auto gameScene = std::make_unique<GameScene>(level["map"]["width"], level["map"]["height"]);

	for (auto& obj : level["objects"]) {
		gameScene->addObject(createObject(obj));
	}
	gameScene->update();

	return gameScene;
}

std::shared_ptr<GameObject> LevelParser::createObject(nlohmann::json& obj)
{
	std::string type = obj["type"];
	if (type == "player") {
		return std::make_shared<Player>(obj);
	}
	if (type == "enemy")
	{
		return std::make_shared<Enemy>(obj);
	}
	if (type == "bullet")
	{
		return std::make_shared<Bullet>(obj);
	}
	if (type == "wall") {
		return std::make_shared<Border>(shape_factory(obj));
	}
}
