#include "core/ObjectFactory.h"

std::shared_ptr<GameObject> ObjectFactory::createObject(json& object) {
	std::string type = object["type"];
	if (type == "player") return std::make_shared<Player>(object);
	if (type == "enemy") return std::make_shared<Enemy>(object);
	if (type == "bullet") return std::make_shared<Bullet>(object);
	if (type == "wall") return std::make_shared<Border>(shape_factory(object));
	return nullptr;
}


//std::unique_ptr<GameObject> createPlayer(json obj) {
//	float x = obj["x"];
//	float y = obj["y"];
//	float angle = obj["angle"];
//	int hp = obj.value("hp", 5);
//	return std::make_unique<Player>(x, y, angle);
//}
//
//
//std::unique_ptr<GameObject> createEnemy(json obj) {
//	float x = obj["x"];
//	float y = obj["y"];
//	uint32_t cooldown = obj.value("cooldown", 1000);
//	return std::make_unique<Enemy>(x, y);
//}
//
//
//std::unique_ptr<GameObject> createBoundary(json obj) {
//	std::string shape = obj["shape"];
//	float x = obj["x"];
//	float y = obj["y"];
//	float height = obj["height"];
//	uint32_t texture = obj["texture"];
//	return nullptr;

	//std::unique_ptr<Shape3D> shapePtr;
	//if (shape == "parallelepiped") {
	//	float w = obj["width"];
	//	float d = obj["depth"];
	//	shapePtr = std::make_unique<Parallelepiped>(x, y, w, d, height, texture);
	//}
	//else if (shape == "cylinder") {
	//	float radius = obj["radius"];
	//	shapePtr = std::make_unique<Cylinder>(x, y, radius, height, texture);
	//}
	//else {
	//	SDL_LogError(SDL_LOG_CATEGORY_APPLICATION, "Unknown shape: %s", shape.c_str());
	//	continue;
	//}

	//auto border = std::make_unique<Boundary>(std::move(shapePtr));
//}