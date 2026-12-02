#include <gtest/gtest.h>
#include "core/Shape.h"

// При необходимости добавьте утилиты для сравнения с плавающей точкой
const float EPS = 1e-5f;
bool approx(float a, float b) { return std::abs(a - b) < EPS; }
bool approxPoint(const Point& p1, const Point& p2) { return approx(p1.x, p2.x) && approx(p1.y, p2.y); }

TEST(ShapeTest, ParallelepipedBoundingRadius) {
    Parallelepiped rect(0, 0, 4, 6, 2, 1); // ширина 4, глубина 6
    float expected = std::sqrt(4 * 4 + 6 * 6) / 2.0f; // диагональ пополам
    EXPECT_NEAR(rect.getBbRadius(), expected, EPS);
}

TEST(ShapeTest, CylinderBoundingRadius) {
    Cylinder cyl(0, 0, 3.0f, 2, 1);
    EXPECT_NEAR(cyl.getBbRadius(), 3.0f, EPS);
}


TEST(ParallelepipedTest, Intersection_RayHit) {
    Parallelepiped rect(0, 0, 4, 4, 1, 1); // центр 0, размер 4x4 -> от -2 до 2 по X и Y
    Point origin(-5, 0);
    Point direction(1, 0);
    float dist = rect.intersection(origin, direction);
    EXPECT_NEAR(dist, 3.0f, EPS); // от -5 до -2 = 3
}

TEST(ParallelepipedTest, Intersection_RayMiss) {
    Parallelepiped rect(0, 0, 4, 4, 1, 1);
    Point origin(-5, 0); // Y=3 вне прямоугольника
    Point direction(-1, 0);
    float dist = rect.intersection(origin, direction);
    EXPECT_EQ(dist, 0.0f);
}

TEST(ParallelepipedTest, Intersection_Inside) {
    Parallelepiped rect(0, 0, 4, 4, 1, 1);
    Point origin(0, 0);
    Point direction(1, 0);
    float dist = rect.intersection(origin, direction);
    EXPECT_EQ(dist, 0.0f); // начало внутри
}

