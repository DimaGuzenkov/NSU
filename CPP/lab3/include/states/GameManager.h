#pragma once

#include "core/GameScene.h"
#include "render/Renderer.h"
#include "GameEngine.h"
#include "states/GameState.h"
#include "states/MenuState.h"
#include "states/StateContext.h"
#include "render/GameFrameManager.h"


enum class PauseStates {
	resume,
	saving,
	exit
};


class GameManager : public IGameState<StateContext>, public IGameStateListener<PauseStates> {
public:
	GameManager(Renderer& renderer, IGameStateListener<StateContext>& listener, std::string levelName, int width, int height);
	void applyEvents(EventHandler& eventHandler) override;
	void render(Renderer& renderer) override;
	inline bool isRunning() override { return run; }

	void onGameStateChange(PauseStates state);
private:

	class PauseState : public MenuState<PauseStates>
	{
	public:
		PauseState(Renderer&, IGameStateListener<PauseStates>&, int width, int height);
	};

	std::unique_ptr<PathFinder> createPathFinder(const GameScene& scene) const;


	std::unique_ptr<GameFrameManager> frameManager;
	std::unique_ptr<GameEngine> engine;
	std::unique_ptr<PauseState> pauseState;

	uint32_t frameTexture;

	int width;
	int height;

	bool pause{};
	bool run{ true };
};
