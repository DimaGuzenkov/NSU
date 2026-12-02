#include "core/GameObjects.h"
#include "core/Types.h"
#include <Logger.h>


Entity::Entity(nlohmann::json& obj)
{
    speed = obj["speed"];
    HP = obj["hp"];
}

void Entity::hit(int dmg) {
    HP -= dmg;
    if (HP <= 0) {
        destroy = true;
    }
}

void Entity::move(const Point& velocity)
{
    Point v = velocity * speed;
    if (v.x == 0 && v.y == 0) return;
    actions.push_back(std::make_unique<MoveAction>(this, v));
}

void Entity::move(const Point& velocity, float lengthLimit)
{
    Point v = velocity * speed;
    if (v.lengthSq() > lengthLimit * lengthLimit) {
        v = v.normalized() * lengthLimit;
    }
    if (v.x == 0 && v.y == 0) return;
    actions.push_back(std::make_unique<MoveAction>( this, v ));
}


Player::Player(float ax, float ay, float d) : Entity(.5) {
    type = ObjectType::Player;
    form = std::make_unique<Cylinder>(ax, ay, 2, 1, 0);
    direct = d;
    normal = { std::cos(direct), std::sin(direct) };
    HP = 5;
}


Player::Player(nlohmann::json& obj) : Entity(obj)
{
    type = ObjectType::Player;
    float x, y;
    x = obj["x"];
    y = obj["y"];
    direct = obj["angle"];
    normal = { std::cos(direct), std::sin(direct) };
    form = std::make_unique<Cylinder>(x, y, 1, 10, 0);
}


Bullet::Bullet(Point start, Point normal, float offset) : Entity(20), normal(normal)
{
    type = ObjectType::Bullet;
    auto pos = start + normal * (offset + .5 + 1);
    form = std::make_unique<Cylinder>(pos.x, pos.y, .25, 0.8, Color::pack_color(0, 0, 255));
}


Bullet::Bullet(nlohmann::json& obj) : Entity(obj)
{
    type = ObjectType::Bullet;
    float x, y;
    x = obj["x"];
    y = obj["y"];
    normal = { obj["cos"], obj["sin"] };
    form = std::make_unique<Cylinder>(x, y, .5, 1, Color::pack_color(0, 0, 255));
}


Enemy::Enemy(float x, float y) : Entity(.5) {
    type = ObjectType::Enemy;
    form = std::make_unique<Cylinder>(x, y, 1, 10, Color::pack_color(0,255,0));
}

Enemy::Enemy(nlohmann::json& obj) : Entity(obj)
{
    type = ObjectType::Enemy;
    float x, y;
    x = obj["x"];
    y = obj["y"];
    form = std::make_unique<Cylinder>(x, y, 1, 10, Color::pack_color(0, 255, 0));
}

std::vector<std::unique_ptr<Action>>& Enemy::act(const PlayingEvent& event)
{
    actions.clear();

    path.updatePath(form->getPos(), event.dt);
    if (path.needUpdate()) {
        actions.push_back(std::make_unique<RequestPathAction>(this, path, *form));
    }
    move(path.getDirection() * event.dt, path.getLengthLimit());

    return actions;
}


void Player::rotate(float da) {
    direct -= da;
    normal = { std::cos(direct), std::sin(direct) };
}


std::vector<std::unique_ptr<Action>>& Player::act(const PlayingEvent& event)
{
    actions.clear();
    if (event.da) {
        rotate(event.da);
    }

    if (event.dt > 0.5f) {
        Logger::info("Lot of time");
    }
    move(event.offset.rotate(normal) * event.dt);

    last_shoot += event.dt;
    if (event.shoot && last_shoot >= cooldown) {
        attack();
    }

    return actions;
}


void Player::attack() 
{
    const Point& pos = form->getPos();
    actions.push_back(std::make_unique<AttackAction>(this, std::make_shared<Bullet>(pos, normal, form->getBbRadius())));
    last_shoot = 0;
}


void Enemy::attack() 
{
    //last_shoot += scene.getEvent().dt;
    //if (last_shoot < cooldown) return;

    //
    //const Point& e_pos = form->getPos();
    //float x = e_pos.x, y = e_pos.y;
    //const Point& p_pos = scene.getPlayerPos();
    //auto normal = (p_pos - e_pos).normalized();

    //scene.addObject(std::make_shared<Bullet>(e_pos, normal * (-1), form->getBbRadius()));
    //last_shoot = 0;
}

Border::Border(std::shared_ptr<Shape3D> shape)
{
    form = std::move(shape); 
    type = ObjectType::Border;
}
