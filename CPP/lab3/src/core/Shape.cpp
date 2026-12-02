#include "core/Shape.h"
#include <cmath>
#include <Logger.h>


std::shared_ptr<Shape3D> shape_factory(nlohmann::json& shape) {
    if (shape["shape"] == "parallelepiped") 
    {
        return std::make_shared<Parallelepiped>(shape);
    }
    if (shape["shape"] == "cylinder")
    {
        return std::make_shared<Cylinder>(shape);
    }
}


Parallelepiped::Parallelepiped(nlohmann::json& shape) : Shape3D(shape), vert(4) {
    size = { shape["width"], shape["depth"] };
    min = pos - size / 2;
    max = pos + size / 2;
    vert[0] = min;
    vert[1] = {max.x, min.y};
    vert[2] = max;
    vert[3] = {min.x, max.y};
    type = Type::rect;
    bbRadius = (max - min).length() / 2;
}


Cylinder::Cylinder(nlohmann::json& shape) : Shape3D(shape) {
    radius = shape["radius"];
    bbRadius = radius;
    min = pos - Point{ radius, radius };
    max = pos + Point{ radius, radius };
    type = Type::circle;
}


float Cylinder::intersection(const Point& pt, const Point& normal) const {
    auto p = pos - pt;
    float d = (radius - p.x * normal.y + p.y * normal.x) * (radius + p.x * normal.y - p.y * normal.x);
    if (d < 0) {
        return 0;
    }
    d = std::sqrt(d);
    float t = p.dot(normal) - d;
    return std::max(t, 0.0f);
}

bool Cylinder::inside(const Point& p) const
{
    return (p - pos).lengthSq() <= radius * radius;
}


float Parallelepiped::intersection(const Point& origin, const Point& direction) const {
    float tMin = -std::numeric_limits<float>::infinity();
    float tMax = std::numeric_limits<float>::infinity();

    if (std::abs(direction.x) < 1e-8f) {
        if (origin.x < min.x || origin.x > max.x) return 0.0f; // нет пересечения
    }
    else {
        float t1 = (min.x - origin.x) / direction.x;
        float t2 = (max.x - origin.x) / direction.x;
        if (t1 > t2) std::swap(t1, t2);
        tMin = std::max(tMin, t1);
        tMax = std::min(tMax, t2);
        if (tMin > tMax) return 0.0f;
    }

    // Проверяем направление по оси Y
    if (std::abs(direction.y) < 1e-8f) {
        if (origin.y < min.y || origin.y > max.y) return 0.0f;
    }
    else {
        float t1 = (min.y - origin.y) / direction.y;
        float t2 = (max.y - origin.y) / direction.y;
        if (t1 > t2) std::swap(t1, t2);
        tMin = std::max(tMin, t1);
        tMax = std::min(tMax, t2);
        if (tMin > tMax) return 0.0f;
    }

    return std::max(tMin, 0.0f);
}

bool Parallelepiped::inside(const Point& point) const
{
    auto p = (point - pos).abs();
    return p <= size / 2;
}



Cylinder::Cylinder(float x, float y, float r, float h, uint32_t t, float z) : Shape3D(x, y, h, t) {
    type = Type::circle;
    radius = r;
    bbRadius = radius;
    min = pos - Point{ radius, radius };
    max = pos + Point{ radius, radius };
}


Parallelepiped::Parallelepiped(float x, float y, float a_size, float b_size, float h, uint32_t t, float z) : Shape3D(x, y, h, t), vert(4) {
    size = { a_size, b_size };
    min = pos - size / 2;
    max = pos + size / 2;
    vert[0] = min;
    vert[1] = { max.x, min.y };
    vert[2] = max;
    vert[3] = { min.x, max.y };
    bbRadius = (max - min).length() / 2;
    type = Type::rect;
}

Shape3D::Shape3D(nlohmann::json& shape)
{
    pos = { shape["x"], shape["y"] };
    height = shape["height"];
    texture_id = shape["texture"];
}
