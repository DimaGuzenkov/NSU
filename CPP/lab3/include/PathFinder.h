#pragma once
#include "core/Types.h"
#include <vector>
#include <memory>
#include <queue>

class GameObject;
class Shape3D;


class PathFinder
{
public:
    virtual void findPath(std::deque<Point>& path, const Point& goal, float bbRadius,
        const std::vector<std::shared_ptr<GameObject>>& dynamicObstacles,
        const std::vector<std::shared_ptr<GameObject>>& bbjs) = 0;
    virtual bool isSamePos(const Point& pos1, const Point& pos2) const = 0;
};