#include "core/GameScene.h"
#include <nlohmann/json.hpp>


class LevelParser {
public:
	static std::unique_ptr<GameScene> createScene(nlohmann::json& level);
private:
	static std::shared_ptr<GameObject> createObject(nlohmann::json& obj);
};