#include "core/CollisionSystem.h"
#include <algorithm>
#include <cmath>

// ---------- Вспомогательные геометрические функции (2D) ----------

// Пересечение двух прямоугольников (центры, размеры)
static bool rectRectOverlap(const Parallelepiped& a, const Parallelepiped& b,
    Point& normal, float& penetration) {
    float ax = a.getPos().x, ay = a.getPos().y;
    float bx = b.getPos().x, by = b.getPos().y;
    float aw = a.getWidth(), ah = a.getDepth();
    float bw = b.getWidth(), bh = b.getDepth();

    float dx = ax - bx;
    float dy = ay - by;
    float overlapX = (aw + bw) / 2.0f - std::abs(dx);
    float overlapY = (ah + bh) / 2.0f - std::abs(dy);
    if (overlapX <= 0 || overlapY <= 0) return false;

    // Выбираем ось с минимальным перекрытием
    if (overlapX < overlapY) {
        normal = { (dx > 0) ? 1.0f : -1.0f, 0.0f };
        penetration = overlapX;
    }
    else {
        normal = { 0.0f, (dy > 0) ? 1.0f : -1.0f };
        penetration = overlapY;
    }
    return true;
}

// Пересечение круга и прямоугольника (круг – параметры cx, cy, r; прямоугольник – rx, ry, rw, rh)
// Возвращает нормаль от прямоугольника к кругу и глубину
static bool circleRectOverlap(const Cylinder& circle, const Parallelepiped& rect,
    Point& normal, float& penetration) {
    float cx = circle.getPos().x, cy = circle.getPos().y;
    float rx = rect.getPos().x, ry = rect.getPos().y;
    float r = circle.getRadius();
    float hw = rect.getWidth() / 2.0f, hh = rect.getDepth() / 2.0f;

    // Ближайшая точка прямоугольника к центру круга
    float nearestX = std::max(rx - hw, std::min(cx, rx + hw));
    float nearestY = std::max(ry - hh, std::min(cy, ry + hh));
    float dx = cx - nearestX;
    float dy = cy - nearestY;
    float dist2 = dx * dx + dy * dy;

    if (dist2 >= r * r) return false; // нет пересечения

    float dist = std::sqrt(dist2);
    if (dist < 1e-6f) {
        // Центр круга внутри прямоугольника – выбираем ближайшую сторону
        float left = cx - (rx - hw);
        float right = (rx + hw) - cx;
        float bottom = cy - (ry - hh);
        float top = (ry + hh) - cy;
        float minDist = std::min({ left, right, bottom, top });
        if (minDist == left)   normal = { -1.0f, 0.0f };
        else if (minDist == right)  normal = { 1.0f, 0.0f };
        else if (minDist == bottom) normal = { 0.0f, -1.0f };
        else if (minDist == top)    normal = { 0.0f, 1.0f };
        penetration = r + minDist; // глубина = радиус + расстояние до стороны
    }
    else {
        normal = { dx / dist, dy / dist }; // нормаль от прямоугольника к кругу
        penetration = r - dist;
    }
    return true;
}

// Пересечение двух кругов
static bool circleCircleOverlap(const Cylinder& a, const Cylinder& b,
    Point& normal, float& penetration) {
    float dx = a.getPos().x - b.getPos().x;
    float dy = a.getPos().y - b.getPos().y;
    float dist2 = dx * dx + dy * dy;
    float sumR = a.getRadius() + b.getRadius();
    if (dist2 >= sumR * sumR) return false;

    float dist = std::sqrt(dist2);
    if (dist < 1e-6f) {
        normal = { 1.0f, 0.0f };
        penetration = sumR;
    }
    else {
        normal = { dx / dist, dy / dist }; // от второго круга к первому
        penetration = sumR - dist;
    }
    return true;
}

// ---------- Реализация методов CollisionSystem ----------

//bool CollisionSystem::intersects(const Shape3D& a, const Shape3D& b) {
//    // Быстрое отсечение по ограничивающим окружностям
//    float dx = a.getPos().x - b.getPos().x;
//    float dy = a.getPos().y - b.getPos().y;
//    float dist2 = dx * dx + dy * dy;
//    float radSum = a.getBbRadius() + b.getBbRadius();
//    if (dist2 > radSum * radSum) return false;
//
//    // Определяем типы через getType() и dynamic_cast для доступа к специфическим геттерам
//    if (a.getType() == Shape3D::Type::rect && b.getType() == Shape3D::Type::rect) {
//        const auto& pa = dynamic_cast<const Parallelepiped&>(a);
//        const auto& pb = dynamic_cast<const Parallelepiped&>(b);
//        Point dummyNormal;
//        float dummyPen;
//        return rectRectOverlap(pa, pb, dummyNormal, dummyPen);
//        
//    }
//    else if (a->getType() == Shape3D::Type::circle && b->getType() == Shape3D::Type::circle) {
//        const auto* ca = dynamic_cast<const Cylinder*>(a.get());
//        const auto* cb = dynamic_cast<const Cylinder*>(b.get());
//        if (ca && cb) {
//            Point dummyNormal;
//            float dummyPen;
//            return circleCircleOverlap(*ca, *cb, dummyNormal, dummyPen);
//        }
//    }
//    else if (a->getType() == Shape3D::Type::rect && b->getType() == Shape3D::Type::circle) {
//        const auto* pa = dynamic_cast<const Parallelepiped*>(a.get());
//        const auto* cb = dynamic_cast<const Cylinder*>(b.get());
//        if (pa && cb) {
//            Point dummyNormal;
//            float dummyPen;
//            return circleRectOverlap(*cb, *pa, dummyNormal, dummyPen);
//        }
//    }
//    else if (a->getType() == Shape3D::Type::circle && b->getType() == Shape3D::Type::rect) {
//        const auto* ca = dynamic_cast<const Cylinder*>(a.get());
//        const auto* pb = dynamic_cast<const Parallelepiped*>(b.get());
//        if (ca && pb) {
//            Point dummyNormal;
//            float dummyPen;
//            return circleRectOverlap(*ca, *pb, dummyNormal, dummyPen);
//        }
//    }
//    return false;
//}

CollisionInfo CollisionSystem::getCollisionInfo(const Shape3D& a, const Shape3D& b) 
{
    CollisionInfo info;

    // Быстрое отсечение
    float dx = a.getPos().x - b.getPos().x;
    float dy = a.getPos().y - b.getPos().y;
    float dist2 = dx * dx + dy * dy;
    float radSum = a.getBbRadius() + b.getBbRadius();
    if (dist2 > radSum * radSum) return info;

    // Нормаль всегда направлена от препятствия (b) к движущемуся объекту (a)
    if (a.getType() == Shape3D::Type::rect && b.getType() == Shape3D::Type::rect) {
        const auto& pa = dynamic_cast<const Parallelepiped&>(a);
        const auto& pb = dynamic_cast<const Parallelepiped&>(b);
        
        info.hit = rectRectOverlap(pa, pb, info.normal, info.penetration);
    }
    else if (a.getType() == Shape3D::Type::circle && b.getType() == Shape3D::Type::circle) {
        const auto& ca = dynamic_cast<const Cylinder&>(a);
        const auto& cb = dynamic_cast<const Cylinder&>(b);
        
        info.hit = circleCircleOverlap(ca, cb, info.normal, info.penetration);
    }
    else if (a.getType() == Shape3D::Type::rect && b.getType() == Shape3D::Type::circle) {
        // a - прямоугольник, b - круг. circleRectOverlap даёт нормаль от прямоугольника к кругу.
        // Нам нужна нормаль от b (круг) к a (прямоугольник) – инвертируем.
        const auto& pa = dynamic_cast<const Parallelepiped&>(a);
        const auto& cb = dynamic_cast<const Cylinder&>(b);
        Point norm;
        float pen;
        if (circleRectOverlap(cb, pa, norm, pen)) {
            info.hit = true;
            info.normal = -norm;
            info.penetration = pen;
        }
        
    }
    else if (a.getType() == Shape3D::Type::circle && b.getType() == Shape3D::Type::rect) {
        // a - круг, b - прямоугольник. circleRectOverlap даёт нормаль от прямоугольника к кругу – то, что нужно.
        const auto& ca = dynamic_cast<const Cylinder&>(a);
        const auto& pb = dynamic_cast<const Parallelepiped&>(b);
        info.hit = circleRectOverlap(ca, pb, info.normal, info.penetration);
        
    }
    return info;
}

void CollisionSystem::resolveCollision(Shape3D& moving,
    Point& velocity,
    const CollisionInfo& info) {

    if (!info.hit) return;

    // 1. Выталкивание (коррекция позиции) с небольшим зазором
    const float epsilon = 0.01f;
    Point offset = info.normal * (info.penetration + epsilon);
    moving.move(offset);

    // 2. Коррекция скорости – скольжение
    float velAlongNormal = velocity.x * info.normal.x + velocity.y * info.normal.y;
    if (velAlongNormal < 0.0f) { // только если движемся навстречу стене
        velocity.x -= velAlongNormal * info.normal.x;
        velocity.y -= velAlongNormal * info.normal.y;
    }
}
