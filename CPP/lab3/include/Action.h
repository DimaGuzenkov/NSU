#pragma once

#include <memory>   // для std::shared_ptr
#include "core/Types.h"

// Предварительные объявления (вместо #include "core/GameObjects.h")
class GameObject;
//struct Point;       // если Point – структура, можно forward declare
class Path;

class ActionVisitor; // предварительное объявление

// ---------- Базовый класс Action ----------
class Action {
public:
    Action(GameObject* actor) : actor(actor) {}
    virtual bool accept(const ActionVisitor& visitor) = 0; // чисто виртуальный
    virtual ~Action() = default;
    GameObject* actor;
};

// ---------- Производные классы ----------
class MoveAction : public Action {
public:
    MoveAction(GameObject* actor, Point offset) : Action(actor), offset(offset) {}
    Point offset;
    // Только объявление, определение будет после ActionVisitor
    bool accept(const ActionVisitor& visitor) override;
};

class AttackAction : public Action {
public:
    AttackAction(GameObject* actor, std::shared_ptr<GameObject> target)
        : Action(actor), target(target) {
    }
    std::shared_ptr<GameObject> target;
    bool accept(const ActionVisitor& visitor) override;
};

class RequestPathAction : public Action
{
public:
    RequestPathAction(GameObject* actor, Path& path, const Shape3D& form) : Action(actor), path(path), form(form) {}
    Path& path;
    const Shape3D& form;
    bool accept(const ActionVisitor& visitor) override;
};

class ConditionAction : public Action
{
public:
    ConditionAction(GameObject* actor, std::unique_ptr<Action> condition, std::unique_ptr<Action> action) 
        : Action(actor), condition(std::move(condition)), action(std::move(action)) { }
    bool accept(const ActionVisitor& visitor) override;
private:
    std::unique_ptr<Action> condition;
    std::unique_ptr<Action> action;
};

// ---------- Определение посетителя ----------
class ActionVisitor {
public:
    virtual bool visit(MoveAction& action) const = 0;
    virtual bool visit(AttackAction& action) const = 0;
    virtual bool visit(RequestPathAction& action) const = 0;
    virtual ~ActionVisitor() = default;
};

// ---------- Теперь определяем accept, когда ActionVisitor уже полностью известен ----------
inline bool MoveAction::accept(const ActionVisitor& visitor) {
    return visitor.visit(*this);
}

inline bool AttackAction::accept(const ActionVisitor& visitor) {
    return visitor.visit(*this);
}

inline bool RequestPathAction::accept(const ActionVisitor& visitor)
{
    return visitor.visit(*this);
}

inline bool ConditionAction::accept(const ActionVisitor& visitor) 
{
    if (condition->accept(visitor)) {
        return action->accept(visitor);
    }
    return false;
}
