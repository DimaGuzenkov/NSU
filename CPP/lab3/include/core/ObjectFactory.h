#include "GameObjects.h"
#include <nlohmann/json.hpp>

using json = nlohmann::json;

class ObjectFactory {
public:
	ObjectFactory() {}
	//virtual std::vector<std::unique_ptr<GameObject>> createObjects(json objects);
	static std::shared_ptr<GameObject> createObject(json& object);
};