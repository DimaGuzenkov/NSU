#define _USE_MATH_DEFINES
#pragma once
#include "core/Shape.h"
#include <nlohmann/json.hpp>
#include "Action.h"
#include "EventHandler.h"
#include "Path.h"


class GameObject {
public:
    GameObject() {}
    virtual ~GameObject() = default;
    virtual std::vector<std::unique_ptr<Action>>& act(const PlayingEvent& event) = 0;
    virtual bool deleted() const noexcept { return false; }
    virtual void hit(int dmg) = 0;
    inline virtual void touch(GameObject& target) {}

    Shape3D& getForm() const noexcept { return *form; }

    inline ObjectType getType() const { return type; }
protected:
    std::shared_ptr<Shape3D> form;
    ObjectType type{ObjectType::Sphear};

    std::vector<std::unique_ptr<Action>> actions{};
};


using GameObjects = std::vector<std::shared_ptr<GameObject>>;


class Border : public GameObject {
public:
    Border(std::shared_ptr<Shape3D> shape);
    std::vector<std::unique_ptr<Action>>& act(const PlayingEvent& event) override { return actions; }
    inline void hit(int dmg) {}
};


class Entity : public GameObject {
public:
    Entity(float sp) : speed(sp) {}
    Entity(nlohmann::json& obj);
    virtual ~Entity() = default;
    bool deleted() const noexcept { return destroy; }
    virtual void hit(int dmg);
    void move(const Point& velocity);
    void move(const Point& velocity, float velocityLimitSq);
protected:
    float speed;
    bool destroy = false;
    int HP = 1;
};


class Bullet : public Entity {
public:
    Bullet(Point start, Point normal, float offset);
    Bullet(nlohmann::json& obj);
    virtual std::vector<std::unique_ptr<Action>>& act(const PlayingEvent& event) override {
        actions.clear();
        move(normal * event.dt); 
        return actions;
    }
    virtual void touch(GameObject& target) { target.hit(1); destroy = true; }
private:
    Point normal{};
};


class Enemy : public Entity {
public:
    Enemy(float x, float y);
    Enemy(nlohmann::json& obj);

    virtual std::vector<std::unique_ptr<Action>>& act(const PlayingEvent& event) override;
private:
    void attack();

    Path path;
    float last_shoot = 0;
    float cooldown = 1;
};


class Player : public Entity {
public:
    Player(float ax, float ay, float d);
    Player(nlohmann::json& obj);

    virtual std::vector<std::unique_ptr<Action>>& act(const PlayingEvent& event) override;

    inline float getDirect() const { return direct; }

private:
    void rotate(float da);
    void attack();

    float direct;
    Point normal{};
    float last_shoot = 0;
    float cooldown = 1.0;
};
