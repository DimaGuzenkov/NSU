#include "AStar.h"
#pragma once
#include <vector>
#include <queue>
#include <cmath>
#include <algorithm>
#include <limits>
#include "core/Shape.h"
#include <Logger.h>
#include <render/RayCaster.h>

const float INF = 1e9f;
const float EPS = 1e-6f;

// Структура для узла A*


// Основной класс навигации

    // Карта расстояний (rows x cols), где значение - расстояние до ближайшего препятствия в "шагах сетки"
    

    // ----- 1. Построение карты расстояний из препятствий -----
void DistanceMap::buildDistanceMap(const std::vector<std::shared_ptr<GameObject>>& obstacles) 
{
    const int INF_STEPS = 1000000;
    for (int r = 0; r < rows; ++r)
        for (int c = 0; c < cols; ++c)
            distMap[r][c] = INF_STEPS;

    // Закрашиваем препятствия: для каждого препятствия проходим по его AABB
    for (const auto& obs : obstacles) {
        if (obs->getType() != ObjectType::Border) continue;
        auto& form = obs->getForm();
        auto& min = form.getMin();
        auto& max = form.getMax();
        int colStart = std::max(0, (int)(min.x / cellSize));
        int colEnd = std::min(cols - 1, (int)(max.x / cellSize));
        int rowStart = std::max(0, (int)(min.y / cellSize));
        int rowEnd = std::min(rows - 1, (int)(max.y / cellSize));

        for (int r = rowStart; r <= rowEnd; ++r) {
            for (int c = colStart; c <= colEnd; ++c) {
                Point cellCenter = { c * cellSize + cellSize / 2, r * cellSize + cellSize / 2 };
                if (form.inside(cellCenter)) {
                    distMap[r][c] = 0;
                }
            }
        }
    }

    // Два прохода для расстояния до стен (Distance Transform)
    // Прямой проход (слева-направо, сверху-вниз)
    for (int r = 0; r < rows; ++r) {
        for (int c = 0; c < cols; ++c) {
            if (distMap[r][c] != 0) {
                if (r > 0) distMap[r][c] = std::min(distMap[r][c], distMap[r - 1][c] + 1);
                if (c > 0) distMap[r][c] = std::min(distMap[r][c], distMap[r][c - 1] + 1);
            }
        }
    }
    // Обратный проход (справа-налево, снизу-вверх)
    for (int r = rows - 1; r >= 0; --r) {
        for (int c = cols - 1; c >= 0; --c) {
            if (distMap[r][c] != 0) {
                if (r < rows - 1) distMap[r][c] = std::min(distMap[r][c], distMap[r + 1][c] + 1);
                if (c < cols - 1) distMap[r][c] = std::min(distMap[r][c], distMap[r][c + 1] + 1);
            }
        }
    }
}

AStar::AStar(std::unique_ptr<DistanceMap> map, int rows, int cols, float cellSize)
    : rows(rows), cols(cols), cellSize(cellSize), map(std::move(map)),
    g(rows, std::vector<float>(cols, INF)),
    parent(rows, std::vector<Cell>(cols, { -1, -1 })),
    closedStamp(rows, std::vector<uint64_t>(cols, 0))
{
}

void AStar::findPath(std::deque<Point>& path, 
    const Point& goal, float bbradius,
    const GameObjects& dynamicObstacles,
    const GameObjects& objs)
{
    if (path.empty()) return;
    Point& start = path.back();

    Cell startC = map->getCell(start);
    Cell goalC = map->getCell(goal);

    if (!map->isWalkable(startC, start, bbradius, dynamicObstacles) ||
        !map->isWalkable(goalC, start, bbradius, dynamicObstacles))
    {
        return;
    }

    Point startCenter = map->getPoint(startC);
    Point goalCenter = map->getPoint(goalC);

    ++generation;
    if (generation == std::numeric_limits<uint64_t>::max()) {
        generation = 1;
        for (auto& row : closedStamp) std::fill(row.begin(), row.end(), 0);
    }

    g[startC.x][startC.y] = 0;
    parent[startC.x][startC.y] = { -1, -1 };
    float hStart = heuristic(startCenter, goalCenter);
    openSet.push({ startC, 0, hStart });

    while (!openSet.empty()) {
        Node current = openSet.top();
        openSet.pop();

        auto cur = current.pos;

        if (closedStamp[cur.x][cur.y] == generation)
            continue;

        closedStamp[cur.x][cur.y] = generation;

        if (cur == goalC) {
            buildPath(path, goalC, bbradius);
            return;
        }

        const int dx[4] = { 1, -1, 0, 0 };
        const int dy[4] = { 0, 0, 1, -1 };

        for (int i = 0; i < 4; ++i) {
            int nr = cur.y + dy[i];
            int nc = cur.x + dx[i];

            if (nr < 0 || nr >= rows || nc < 0 || nc >= cols)
                continue;

            if (closedStamp[nc][nr] == generation)
                continue;

            if (!map->isWalkable({ nc, nr }, start, bbradius, dynamicObstacles))
                continue;

            float stepCost = 1.0f;
            float newG = g[cur.x][cur.y] + stepCost;

            if (newG < g[nc][nr]) {
                g[nc][nr] = newG;
                parent[nc][nr] = cur;

                Point neighborPos = map->getPoint({nc, nr});
                float h = heuristic(neighborPos, goalCenter);
                openSet.push({ {nc, nr}, newG, newG + h });
                
            }
        }
        g[cur.x][cur.y] = INF;
    }

    return;
}


void AStar::buildPath(std::deque<Point>& path,
    const Cell& goal, float radius)
{
    g[goal.x][goal.y] = INF;
    Cell start;
    bool findStart = false;
    for (auto it = path.begin(); it != path.end(); ++it) {
        Cell temp = goal;
        while (temp != endParent) {
            Point ne = map->getPoint(temp);
            if (map->hasLineOfSightFast(*it, ne, radius)) {
                start = temp;
                auto len = it - path.begin();
                path.erase(it + 1, path.end());
                path.emplace_back(ne);
                it = path.begin() + len + 1;
                break;
            }
            temp = parent[temp.x][temp.y];
        }
    }
    while (start != goal) {
        Cell farthest = start;
        Cell temp = goal;
        Point nee = map->getPoint(start);
        while (temp != start) {
            Point ne = map->getPoint(temp);
            if (map->hasLineOfSightFast(nee, ne, radius)) {
                farthest = temp;
                path.emplace_back(ne);
                break;
            }
            temp = parent[temp.x][temp.y];
        }
        if (start == farthest) return;
        start = farthest;
    }

    while (!openSet.empty()) {
        auto& node = openSet.top();
        g[node.pos.x][node.pos.y] = INF;
        openSet.pop();
    }
}


bool DistanceMap::hasLineOfSightFast(const Point& a, const Point& b, float radius) const {
    float dist = (b - a).length();
    if (dist < EPS) return true;

    // Шаг дискретизации – половина размера ячейки (для точности)
    float step = cellSize * 0.5f;
    int steps = static_cast<int>(dist / step) + 1;

    for (int i = 0; i < steps; ++i) {
        float t = static_cast<float>(i) / (steps - 1);
        Point p = a + (b - a) * t;
        Cell cell = getCell(p);
        // Если расстояние до стены меньше радиуса – точка непроходима
        if (get(cell) * cellSize < radius) {
            return false;
        }
    }
    return true;
}


bool AStar::isSamePos(const Point& pos1, const Point& pos2) const {
    return map->getCell(pos1) == map->getCell(pos2);
}

float AStar::heuristic(const Point& a, const Point& b) const
{
    float dx = std::abs(a.x - b.x);
    float dy = std::abs(a.y - b.y);
    return (dx + dy) / cellSize;
}

bool DistanceMap::isWalkable(const Cell& cell, const Point& pos, float bbRadius,
    const GameObjects& dynObs) const
{
    if (distMap[cell.x][cell.y] * cellSize < bbRadius) return false;

    Point cellCenter = getPoint(cell);
    for (auto& obs : dynObs) {
        if (pos == obs->getForm().getPos()) continue;
        auto d = cellCenter - obs->getForm().getPos();
        float minDist = bbRadius + obs->getForm().getBbRadius();
        if (d.lengthSq() < minDist * minDist) return false;
    }
    return true;
}
