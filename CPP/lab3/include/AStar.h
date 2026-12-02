#include "PathFinder.h"
#include "core/GameObjects.h"
#include <unordered_set>


class DistanceMap
{
public:
    DistanceMap(int rows, int cols, float cellSize) : rows(rows), cols(cols), cellSize(cellSize) {
        distMap.assign(rows, std::vector<int>(cols, 0));
    }

    void buildDistanceMap(const std::vector<std::shared_ptr<GameObject>>& obstacles);
    bool isWalkable(const Cell& cell, const Point& pos, float bbRadius,
        const std::vector<std::shared_ptr<GameObject>>& dynamicObstacles) const;

    bool hasLineOfSightFast(const Point& a, const Point& b, float radius) const;

    inline int get(const Cell& cell) const { return distMap[cell.x][cell.y]; }
    inline Point getPoint(const Cell& cell) const { return { cell.x * cellSize + cellSize / 2, cell.y * cellSize + cellSize / 2 }; }
    inline Cell getCell(const Point& p) const {
        return { static_cast<int>(p.x / cellSize), static_cast<int>(p.y / cellSize) };
    }
private:
    std::vector<std::vector<int>> distMap;
    int rows, cols;
    float cellSize;
};


class AStar : public PathFinder
{
public:
    AStar(std::unique_ptr<DistanceMap> map, int rows, int cols, float cellSize);

    void findPath(std::deque<Point>& start, const Point& goal, float bbRadius,
        const GameObjects& dynamicObstacles,
        const GameObjects& objs) override;

    bool isSamePos(const Point& pos1, const Point& pos2) const override;
private:
    struct Node {
        Cell pos;
        float g, h, f;
        bool operator>(const Node& other) const { return f > other.f; }
    };

    float heuristic(const Point& a, const Point& b) const;
    void buildPath(std::deque<Point>& path,
        const Cell& goal, float radius);
    bool hasLineOfSight(const Point& a, const Point& b, float radius);

    std::unique_ptr<DistanceMap> map;
    int rows, cols;
    float cellSize;
    const Cell endParent{ -1,-1 };

    std::vector<std::vector<float>> g;          // стоимость от старта
    std::vector<std::vector<Cell>> parent;     // родительская ячейка
    std::vector<std::vector<uint64_t>> closedStamp; // поколение, когда ячейка закрыта
    std::priority_queue<Node, std::vector<Node>, std::greater<Node>> openSet{};
    uint64_t generation = 0;
};