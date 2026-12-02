#pragma once
#include <vector>
#include "core/GameObjects.h"
#include <memory>


struct RayHit {
	float distance{ INFINITY };
	Point intersectionPoint{ 0,0 };
	const GameObject* object{};
};


using RayHits = std::vector<RayHit>;

class RayCaster
{
public:
	RayCaster(float fov, int numRays, float maxDistance);

	std::vector<RayHits>& rayCastFov(const Point& origin, float direction,
		const GameObjects& objects);

	void getAllHits(const Point& origin, const Point normalDest,
		const GameObjects& objects, RayHits& hits, float corr = 1.0f) const;

	static RayHit getFirstHit(const Point& origin, const Point normalDest,
		const GameObjects& objects, float corr = 1.0f);
private:
	float fov;
	int numRays;
	float maxDistance;

	std::vector<RayHits> hits;
};