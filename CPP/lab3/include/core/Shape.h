#pragma once

#include <vector>
#include <cstdint>
#include <cmath>
#include <memory>
#include <fstream>
#include <nlohmann/json.hpp>
#include "core/Types.h"


enum class ObjectType {
    Parallelepiped,
    Sphear,
    Cylinder,
    Player,
    Enemy,
    Bullet,
    Border
};


class Shape3D {
public:
    Shape3D(float x, float y, float h, uint32_t t) : pos(x, y), height(h), texture_id(t) {}
    Shape3D(nlohmann::json& shape);
    virtual ~Shape3D() = default;
    //virtual float get_h(const Point& p, float angle) const;
    virtual float getBbRadius() const { return bbRadius; }
    inline float getHeight() const { return height; }

    virtual bool inside(const Point& p) const = 0;

    virtual float intersection(const Point& p, const Point& normalDest) const = 0;
    virtual void move(Point offset) = 0;
    virtual void moveTo(Point newPos) = 0;
    uint32_t getTexture() const noexcept { return texture_id; }
    const Point& getPos() const noexcept { return pos; }
    const Point& getMin() const noexcept { return min; }
    const Point& getMax() const noexcept { return max; }

    enum class Type { rect, circle };

    inline Type getType() const { return type; }
protected:
    Shape3D::Type type;
    uint32_t texture_id;
    Point pos;
    Point min;
    Point max;
    float height;
    float bbRadius{0};
};


class Cylinder : public Shape3D {
public:
    Cylinder(float x, float y, float r, float h, uint32_t t, float z = 0);
    Cylinder(nlohmann::json& shape);
    float intersection(const Point& p, const Point& normalDest) const override;
    inline void move(Point offset) override { pos += offset; }
    inline void moveTo(Point newPos) override { pos = newPos; }
    inline float getRadius() const { return radius; }
    virtual bool inside(const Point& p) const;
private:
    float radius;
};


class Parallelepiped : public Shape3D {
public:
    Parallelepiped(float x, float y, float a_size, float b_size, float h, uint32_t t, float z = 0);
    Parallelepiped(nlohmann::json& shape);
    float intersection(const Point& p, const Point& normalDest) const override;
    void move(Point offset) override {}
    void moveTo(Point newPos) override {}
    inline float getWidth() const { return size.x; }
    inline float getDepth() const { return size.y; }
    virtual bool inside(const Point& p) const;
private:
    Point size{};
    std::vector<Point> vert;
};


// class Sphear : public Round {
// public:
//     Sphear(float x, float y, float r, uint32_t t, float z = 0) :  {
//         // top = std::make_unique<Circle>(x, y, r);
        
//         height = 2 * r;
//         pos = {x, y};
//         type = circle;
//         texture_id = t;
//         Shape3D::z = z;
//     }
//     Sphear(std::ifstream& in);
// };


std::shared_ptr<Shape3D> shape_factory(nlohmann::json& shape);
