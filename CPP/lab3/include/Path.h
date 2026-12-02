#include "core/Types.h"
#include <deque>
#include <vector>


class Path
{
public:
	Path() = default;
	inline std::deque<Point>& getPath() noexcept { return path; }
	void setPath(std::vector<Point>& newPath);
	void addToPath(std::vector<Point>& newPoints);
	inline bool isDirty() const noexcept { return dirty; }
	Point getDirection();
	inline float getLifeTime() const noexcept { return pathLifeTime; }
	//inline void updateLifeTime(float dt) { pathLifeTime += dt; }
	float getLengthLimit() const;
	inline bool isEmpty() const { return path.size() == 0; }
	bool needUpdate() const;
	void updatePath(Point p, float dt);

	inline void dropLifeTime() { pathLifeTime = 0; }
private:
	std::deque<Point> path;
	size_t nextPoint{ 0 };
	float pathLifeTime{};
	bool dirty{};
	Point curPos;

	const float maxLifeTime = 1.0f;
	const float minLifeTime = 0.5f;
};