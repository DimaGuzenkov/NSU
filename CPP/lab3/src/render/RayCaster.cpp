#include "render/RayCaster.h"
#include "core/GameObjects.h"


RayCaster::RayCaster(float fov, int numRays, float maxDistance) 
    : fov(fov), numRays(numRays), maxDistance(maxDistance), hits(numRays, RayHits())
{
}

std::vector<RayHits>& RayCaster::rayCastFov(const Point& origin, float direction, const GameObjects& objects)
{
    float halfFov = fov / 2.0f;
    float cosD = std::cos(direction);
    float sinD = std::sin(direction);

    for (int i = 0; i < numRays; ++i) {
        float angle = direction - halfFov + i * fov / numRays;
        float cosA = std::cos(angle);
        float sinA = std::sin(angle);
        float corr = cosD * cosA + sinD * sinA;

        hits[i].clear();
        getAllHits(origin, { cosA, sinA }, objects, hits[i], corr);
    }
    return hits;
}

void RayCaster::getAllHits(const Point& origin, const Point normalDest, 
    const GameObjects& objects, RayHits& hits, float corr) const
{
    for (const auto& obj : objects) {
        float dist = obj->getForm().intersection(origin, normalDest) * corr;
        if (dist > 0 && dist < maxDistance) {
            hits.emplace_back(RayHit{ dist, origin + normalDest * dist, obj.get() });
        }
    }
}


RayHit RayCaster::getFirstHit(const Point& origin, const Point normalDest,
    const GameObjects& objects, float corr)
{
    RayHit best{};

    for (const auto& obj : objects) {
        float dist = obj->getForm().intersection(origin, normalDest) * corr;
        if (dist > 0 && (dist < best.distance)) {
            best.distance = dist;
            best.object = obj.get();
        }
    }

    return best;
}