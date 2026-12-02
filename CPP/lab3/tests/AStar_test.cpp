//#include <gtest/gtest.h>
//#include "AStar.h"           // ваш заголовок с DistanceMap и AStar
//#include "core/Shape.h"      // Cylinder, Parallelepiped, Shape3D
//#include "core/GameObjects.h"      // Border, GameObject
//#include <memory>
//
//// ---- Вспомогательные функции для создания препятствий ----
//
//// Создаём Border с цилиндром (круг в 2D)
//std::shared_ptr<GameObject> makeCircleObstacle(float cx, float cy, float radius, float height = 1.0f) {
//    auto shape = std::make_shared<Cylinder>(cx, cy, radius, height, 0); // texture_id = 0
//    return std::make_shared<Border>(shape);
//}
//
//// Создаём Border с параллелепипедом (прямоугольник в 2D)
//std::shared_ptr<GameObject> makeRectObstacle(float cx, float cy, float width, float depth, float height = 1.0f) {
//    auto shape = std::make_shared<Parallelepiped>(cx, cy, width, depth, height, 0);
//    return std::make_shared<Border>(shape);
//}
//
//// ---- Тест 1: Построение карты расстояний ----
//TEST(NavigationTest, BuildDistanceMap) {
//    const int rows = 20, cols = 20;
//    const float cellSize = 0.5f;
//    DistanceMap map(rows, cols, cellSize);
//
//    std::vector<std::shared_ptr<GameObject>> obstacles;
//    // Добавляем прямоугольное препятствие: центр (5,5), размер 2x2
//    obstacles.push_back(makeRectObstacle(5.0f, 5.0f, 2.0f, 2.0f));
//    map.buildDistanceMap(obstacles);
//
//    // Ячейка, центр которой внутри препятствия → distMap == 0
//    int col = static_cast<int>(5.0f / cellSize);   // 5 / 0.5 = 10
//    int row = static_cast<int>(5.0f / cellSize);
//    EXPECT_EQ(map.get({ row, col }), 0);
//
//    // Ячейка, заведомо свободная (0,0) → distMap > 0
//    EXPECT_GT(map.get({ 0, 0 }), 0);
//
//    // Ячейка рядом с препятствием (на расстоянии 1 шага)
//    // Например, ячейка (6,5) в мировых координатах → индекс (12,10)
//    int colNear = static_cast<int>(6.0f / cellSize);
//    int rowNear = static_cast<int>(5.0f / cellSize);
//    // Расстояние до стены должно быть примерно 1 (шаг) или больше
//    EXPECT_GE(map.get({ rowNear, colNear }), 1);
//}
//
//// ---- Тест 2: Проверка проходимости isWalkable ----
//TEST(NavigationTest, IsWalkable) {
//    const int rows = 20, cols = 20;
//    const float cellSize = 0.5f;
//    DistanceMap map(rows, cols, cellSize);
//
//    std::vector<std::shared_ptr<GameObject>> obstacles;
//    obstacles.push_back(makeRectObstacle(5.0f, 5.0f, 2.0f, 2.0f));
//    map.buildDistanceMap(obstacles);
//
//    // Ячейка внутри стены (центр в (5,5)) – непроходима
//    int col = static_cast<int>(5.0f / cellSize);
//    int row = static_cast<int>(5.0f / cellSize);
//    EXPECT_FALSE(map.isWalkable({ col, row }, 0.1f, {}));
//
//    // Ячейка на расстоянии 1 шага от стены – проходима для маленького радиуса
//    int colNear = static_cast<int>(6.0f / cellSize);
//    int rowNear = static_cast<int>(5.0f / cellSize);
//    EXPECT_TRUE(map.isWalkable(colNear, rowNear, 0.2f, {}, {}));
//
//    // Но для большого радиуса (1.2) – непроходима, так как cellSize=0.5, distMap=1 → 0.5 < 1.2
//    EXPECT_FALSE(map.isWalkable(colNear, rowNear, 1.2f, {}, {}));
//
//    // Угловая ячейка далеко от стены – проходима
//    EXPECT_TRUE(map.isWalkable(0, 0, 0.5f, {}, {}));
//}
//
//// ---- Тест 3: A* без препятствий (прямой путь) ----
//TEST(NavigationTest, AStarSimple) {
//    const int rows = 20, cols = 20;
//    const float cellSize = 0.5f;
//    DistanceMap map(rows, cols, cellSize);
//    std::vector<std::shared_ptr<GameObject>> obstacles; // пусто
//    map.buildDistanceMap(obstacles);
//
//    AStar astar(map, rows, cols, cellSize);
//
//    Point start{ 1.0f, 1.0f };
//    Point goal{ 8.0f, 8.0f };
//    float radius = 0.4f;
//    std::vector<Point> dynPos;
//    std::vector<float> dynRadii;
//
//    auto path = astar.findPath(start, goal, radius, dynPos, dynRadii);
//    ASSERT_FALSE(path.empty());
//
//    // Путь начинается со старта и заканчивается целью
//    EXPECT_NEAR(path.front().x, start.x, cellSize);
//    EXPECT_NEAR(path.front().y, start.y, cellSize);
//    EXPECT_NEAR(path.back().x, goal.x, cellSize);
//    EXPECT_NEAR(path.back().y, goal.y, cellSize);
//
//    // Длина пути должна быть примерно равна манхэттенскому расстоянию в шагах
//    float manhattan = std::abs(start.x - goal.x) + std::abs(start.y - goal.y);
//    float expectedSteps = manhattan / cellSize;
//    // Разрешаем отклонение на 5 шагов (из-за дискретизации)
//    EXPECT_LE(path.size(), expectedSteps + 5);
//}
//
//// ---- Тест 4: A* с препятствием (обход) ----
//TEST(NavigationTest, AStarWithObstacle) {
//    const int rows = 20, cols = 20;
//    const float cellSize = 0.5f;
//    DistanceMap map(rows, cols, cellSize);
//
//    std::vector<std::shared_ptr<GameObject>> obstacles;
//    // Вертикальная стена от (4,2) до (6,8)
//    obstacles.push_back(makeRectObstacle(5.0f, 5.0f, 2.0f, 6.0f));
//    map.buildDistanceMap(obstacles);
//
//    AStar astar(map, rows, cols, cellSize);
//
//    Point start{ 1.0f, 1.0f };
//    Point goal{ 8.0f, 8.0f };
//    float radius = 0.4f;
//    auto path = astar.findPath(start, goal, radius, {}, {});
//
//    ASSERT_FALSE(path.empty());
//    // Проверяем, что путь обходит стену: есть точки слева (x < 4) или справа (x > 6)
//    bool goesAround = false;
//    for (const auto& p : path) {
//        if (p.x < 4.0f || p.x > 6.0f) {
//            goesAround = true;
//            break;
//        }
//    }
//    EXPECT_TRUE(goesAround);
//    // Заканчивается в цели
//    EXPECT_NEAR(path.back().x, goal.x, cellSize);
//    EXPECT_NEAR(path.back().y, goal.y, cellSize);
//}
//
//// ---- Тест 5: Цель внутри препятствия → путь не найден ----
//TEST(NavigationTest, AStarNoPath) {
//    const int rows = 20, cols = 20;
//    const float cellSize = 0.5f;
//    DistanceMap map(rows, cols, cellSize);
//
//    std::vector<std::shared_ptr<GameObject>> obstacles;
//    obstacles.push_back(makeRectObstacle(8.0f, 8.0f, 3.0f, 3.0f));
//    map.buildDistanceMap(obstacles);
//
//    AStar astar(map, rows, cols, cellSize);
//
//    Point start{ 1.0f, 1.0f };
//    Point goal{ 8.0f, 8.0f }; // внутри стены
//    auto path = astar.findPath(start, goal, 0.4f, {}, {});
//    EXPECT_TRUE(path.empty());
//}
//
//// ---- Тест 6: A* с динамическим препятствием ----
//TEST(NavigationTest, AStarWithDynamicObstacle) {
//    const int rows = 20, cols = 20;
//    const float cellSize = 0.5f;
//    DistanceMap map(rows, cols, cellSize);
//    // Статических препятствий нет
//    std::vector<std::shared_ptr<GameObject>> obstacles;
//    map.buildDistanceMap(obstacles);
//
//    AStar astar(map, rows, cols, cellSize);
//
//    Point start{ 1.0f, 1.0f };
//    Point goal{ 8.0f, 8.0f };
//    float radius = 0.4f;
//
//    // Динамический объект (другой враг) в центре
//    std::vector<Point> dynPos = { {5.0f, 5.0f} };
//    std::vector<float> dynRadii = { 0.8f };
//
//    auto path = astar.findPath(start, goal, radius, dynPos, dynRadii);
//    ASSERT_FALSE(path.empty());
//
//    // Проверяем, что путь не проходит через зону динамического объекта
//    bool avoids = true;
//    for (const auto& p : path) {
//        float dx = p.x - 5.0f;
//        float dy = p.y - 5.0f;
//        float minDist = radius + 0.8f;
//        if (dx * dx + dy * dy < minDist * minDist) {
//            avoids = false;
//            break;
//        }
//    }
//    EXPECT_TRUE(avoids);
//}
//
//// ---- Тест 7: A* с несколькими динамическими объектами ----
//TEST(NavigationTest, AStarWithMultipleDynamicObstacles) {
//    const int rows = 20, cols = 20;
//    const float cellSize = 0.5f;
//    DistanceMap map(rows, cols, cellSize);
//    map.buildDistanceMap({}); // без статики
//
//    AStar astar(map, rows, cols, cellSize);
//
//    Point start{ 1.0f, 1.0f };
//    Point goal{ 8.0f, 8.0f };
//    float radius = 0.4f;
//
//    std::vector<Point> dynPos = { {5.0f, 5.0f}, {6.0f, 6.0f} };
//    std::vector<float> dynRadii = { 0.6f, 0.6f };
//
//    auto path = astar.findPath(start, goal, radius, dynPos, dynRadii);
//    ASSERT_FALSE(path.empty());
//
//    // Проверяем, что ни одна точка пути не находится внутри суммы радиусов с динамическими объектами
//    for (const auto& p : path) {
//        for (size_t i = 0; i < dynPos.size(); ++i) {
//            float dx = p.x - dynPos[i].x;
//            float dy = p.y - dynPos[i].y;
//            float minDist = radius + dynRadii[i];
//            EXPECT_GE(dx * dx + dy * dy, minDist * minDist - 0.01f); // с допуском
//        }
//    }
//}
////
////// ---- Тест 8: Проверка корректности эвристики (неотрицательность) ----
//////TEST(NavigationTest, HeuristicNonNegative) {
//////    const int rows = 10, cols = 10;
//////    const float cellSize = 0.5f;
//////    DistanceMap map(rows, cols, cellSize);
//////    AStar astar(map, rows, cols, cellSize);
//////
//////    Point a{ 0,0 }, b{ 1,1 };
//////    float h = astar.heuristic(a, b);
//////    EXPECT_GE(h, 0.0f);
//////    // Манхэттенское расстояние в метрах = (1+1)/0.5 = 4
//////    EXPECT_FLOAT_EQ(h, (std::abs(a.x - b.x) + std::abs(a.y - b.y)) / cellSize);
//////}
////
////// ---- Точка входа ----
//////int main(int argc, char** argv) {
//////    ::testing::InitGoogleTest(&argc, argv);
//////    return RUN_ALL_TESTS();
//////}