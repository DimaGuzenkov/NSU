#include <gtest/gtest.h>
#include "core/Shape.h"
#include "core/CollisionSystem.h"

const float EPS = 1e-5f;


//TEST(CollisionTest, RectRect_NoOverlap) {
//    auto a = std::make_shared<Parallelepiped>(0, 0, 2, 2, 1, 1);
//    auto b = std::make_shared<Parallelepiped>(5, 0, 2, 2, 1, 1);
//    EXPECT_FALSE(CollisionSystem::intersects(a, b));
//}
//
//TEST(CollisionTest, RectRect_Overlap) {
//    auto a = std::make_shared<Parallelepiped>(0, 0, 4, 4, 1, 1);
//    auto b = std::make_shared<Parallelepiped>(1, 1, 4, 4, 1, 1);
//    EXPECT_TRUE(CollisionSystem::intersects(a, b));
//}
//
//TEST(CollisionTest, RectRect_Touch) {
//    auto a = std::make_shared<Parallelepiped>(0, 0, 2, 2, 1, 1);
//    auto b = std::make_shared<Parallelepiped>(2, 0, 2, 2, 1, 1); // касание по границе
//    EXPECT_TRUE(CollisionSystem::intersects(a, b)); // обычно считаем касание пересечением
//}
//
//TEST(CollisionTest, CircleCircle_NoOverlap) {
//    auto a = std::make_shared<Cylinder>(0, 0, 1, 1, 1);
//    auto b = std::make_shared<Cylinder>(3, 0, 1, 1, 1);
//    EXPECT_FALSE(CollisionSystem::intersects(a, b));
//}
//
//TEST(CollisionTest, CircleCircle_Overlap) {
//    auto a = std::make_shared<Cylinder>(0, 0, 1.5f, 1, 1);
//    auto b = std::make_shared<Cylinder>(2, 0, 1.5f, 1, 1); // расстояние 2, сумма радиусов 3 -> пересечение
//    EXPECT_TRUE(CollisionSystem::intersects(a, b));
//}
//
//TEST(CollisionTest, CircleRect_Overlap) {
//    auto a = std::make_shared<Cylinder>(0, 0, 1, 1, 1);
//    auto b = std::make_shared<Parallelepiped>(2, 0, 2, 2, 1, 1); // прямоугольник 1x1, центр в (2,0), круг касается
//    EXPECT_TRUE(CollisionSystem::intersects(a, b));
//}
//
//TEST(CollisionTest, CircleRect_NoOverlap) {
//    auto a = std::make_shared<Cylinder>(0, 0, 1, 1, 1);
//    auto b = std::make_shared<Parallelepiped>(3, 0, 1, 1, 1, 1);
//    EXPECT_FALSE(CollisionSystem::intersects(a, b));
//}


TEST(CollisionTest, CircleRect_NormalAndPenetration) {
    auto a = Cylinder(1, 0, 1, 1, 1);
    auto b = Parallelepiped(2, 0, 1, 1, 1, 1);
    auto info = CollisionSystem::getCollisionInfo(a, b);
    EXPECT_TRUE(info.hit);
    // Ожидаем нормаль от прямоугольника к кругу: (-1,0)
    EXPECT_NEAR(info.normal.x, -1.0f, EPS);
    EXPECT_NEAR(info.normal.y, 0.0f, EPS);
    // Глубина: круг заходит на 0.5 (центр в x=1, прямоугольник начинается с 1.5? Считаем:
    // прямоугольник: x от 1.5 до 2.5, круг: центр 1, радиус 1 -> левая граница 0, правая 2.
    // Пересечение по X: 1.5 - 1 = 0.5, но реально глубина должна быть = 0.5
    // Возможно, из-за того, что круг не полностью внутри, глубина = радиус - расстояние до стороны = 1 - 0.5 = 0.5.
    EXPECT_NEAR(info.penetration, 0.5f, EPS);
}


TEST(CollisionTest, ResolveCircleRect_Slide) {
    auto a = Cylinder(0, 0, 1, 1, 1);
    auto b = Parallelepiped(2, 0, 0.5f, 4, 1, 1); // стена справа, x=2, ширина 0.5 -> граница x=1.75
    Point velocity(10.0f, 5.0f); // движется вправо-вверх

    // Имитация движения: сначала переместим на dt
    float dt = 0.1f;
    Point newPos = velocity * dt;
    a.move(newPos);
    // Теперь разрешаем
    auto& info = CollisionSystem::getCollisionInfo(a, b);
    CollisionSystem::resolveCollision(a, velocity, info);

    // Ожидаем, что позиция не выходит за границу стены: x <= 1.75 - радиус(1) = 0.75
    // Но поскольку мы вызвали resolve, который выталкивает, x станет 0.75 + epsilon
    float expectedX = b.getPos().x - b.getWidth() / 2 - a.getRadius();
    EXPECT_NEAR(a.getPos().x, expectedX, EPS);
    // Скорость по X должна стать 0, по Y остаться 0.5 (скольжение)
    EXPECT_NEAR(velocity.x, 0.0f, EPS);
    EXPECT_NEAR(velocity.y, 5.0f, EPS);
}
