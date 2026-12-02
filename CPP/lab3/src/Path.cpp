#include "Path.h"

void Path::setPath(std::vector<Point>& newPath)
{
	path.clear();
	addToPath(newPath);
}

void Path::addToPath(std::vector<Point>& newPoints) {
	path.insert(path.end(), newPoints.begin(), newPoints.end());
	nextPoint = 0;
	pathLifeTime = 0;
	dirty = false;
}

void Path::updatePath(Point p, float dt) 
{
	pathLifeTime += dt;
	if (!isEmpty()) {
		path.front() = p;
	}
	else {
		path.emplace_back(p);
	}
}

Point Path::getDirection()
{
	if (path.size() < 2) {
		return Point{ 0,0 };
	}
	if ((path[1] - path.front()).lengthSq() < 1e-8) {
		path.pop_front();
	}
	if (path.size() < 2) {
		return Point{ 0,0 };
	}
	return (path[1] - path.front()).normalized();
}

float Path::getLengthLimit() const
{
	if (path.size() < 2) {
		return 0.0f;
	}
	return (path[1] - path.front()).length();
}

bool Path::needUpdate() const
{
	return ((isEmpty() || isDirty()) && pathLifeTime > minLifeTime) || (pathLifeTime > maxLifeTime);
}
