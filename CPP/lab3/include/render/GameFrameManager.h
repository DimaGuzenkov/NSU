#pragma once
#include "render/RayCaster.h"
#include "render/GameFrame.h"
#include "render/Renderer.h"
#include "Config.h"


class GameFrameManager
{
public:
	GameFrameManager(SettingsConfig& stg, int w, int h);
	void displayOnFrame(const GameScene& gameScene);
	inline const GameFrame& getFrame() const { return frame; }
private:
	void updateFrame(std::vector<RayHits>& hits);

	RayCaster rayCaster;
	GameFrame frame;

	const int width;
	const int height;
};