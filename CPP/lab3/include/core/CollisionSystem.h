#pragma once
#include "core/Shape.h"

// Структура, содержащая результат столкновения
struct CollisionInfo {
    bool hit = false;
    Point normal = { 0, 0 };   // единичная нормаль от препятствия к движущемуся объекту
    float penetration = 0.0f; // глубина проникновения (положительная)
};

class CollisionSystem {
public:
    //static bool intersects(const Shape3D& a, const Shape3D& b);

    static CollisionInfo getCollisionInfo(const Shape3D& a, const Shape3D& b);

    static void resolveCollision(Shape3D& moving,
        Point& velocity,
        const CollisionInfo& obstacle);
};