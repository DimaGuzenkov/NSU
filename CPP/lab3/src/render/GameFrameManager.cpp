#include "render/GameFrameManager.h"


GameFrameManager::GameFrameManager(SettingsConfig& stg, int w, int h) 
    : width(w), height(h), frame({ w, h }), rayCaster({ stg.fov, w, stg.visibilityRange })
{
}


void GameFrameManager::displayOnFrame(const GameScene& gameScene)
{
	auto& hits = rayCaster.rayCastFov(
		gameScene.getPlayerPos(), 
		gameScene.getPlayer()->getDirect(), 
		gameScene.getObjects());
    updateFrame(hits);
}


void GameFrameManager::updateFrame(std::vector<RayHits>& hits) 
{
    frame.set_fon();
    for (int i = 0; i < hits.size(); ++i)
    {
        auto& column = hits[i];
        for (auto& hit : column) {
            if (hit.distance == INFINITY) continue;
            uint32_t h = height * hit.object->getForm().getHeight() / hit.distance;
            if (h > height)
                h = height - 1;
            frame.set_column(width - i - 1, (height - h) / 2, h, hit.distance, 255, hit.object->getForm().getTexture());
        }

    }
}