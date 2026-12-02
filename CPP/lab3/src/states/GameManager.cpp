#include "states/GameManager.h"
#include "core/SceneCreator.h"
#include "AStar.h"
#include "Config.h"

GameManager::GameManager(Renderer& renderer, IGameStateListener<StateContext>& listener, std::string levelName, int width, int height) : IGameState(listener), width(width), height(height) {
	frameTexture = renderer.createRenderTarget(width, height, true);

	auto gameScene = LevelParser::createScene(renderer.getResourceManager().getLevel(levelName));
	engine = std::make_unique<GameEngine>(std::move(gameScene), std::move(createPathFinder(*gameScene)));
	frameManager = std::make_unique<GameFrameManager>(Config::getInstance().getSettingConfig(), width, height);
	pauseState = std::make_unique<PauseState>(renderer, *this, width, height);
}


void GameManager::applyEvents(EventHandler& eventHandler)
{
	if (eventHandler.isQuit()) {
		run = false;
		return;
	}

	if (eventHandler.getPlayingEvent().modeChange) {
		pause = !pause;
		return;
	}

	if (pause) {
		pauseState->applyEvents(eventHandler);
		return;
	}

	engine->updateScene(eventHandler.getPlayingEvent());
	if (engine->getScene().getGameStatus() != GameStatus::Play) {
		listener.onGameStateChange(StateContext{ StateName::endgame, engine->getScene().getGameStatus() == GameStatus::Win });
	}
}


void GameManager::render(Renderer& renderer)
{
	if (pause) {
		renderer.setCursorEnable();
		pauseState->render(renderer);
		return;
	}
	
	renderer.setCursorDisable();
	frameManager->displayOnFrame(engine->getScene());
	renderer.frameToTexture(frameTexture, frameManager->getFrame());
	renderer.drawTexture(frameTexture, { 0, 0, width, height });
}

void GameManager::onGameStateChange(PauseStates state)
{
	switch (state) {
	case PauseStates::resume:
		pause = false;
		break;
	case PauseStates::exit:
		listener.onGameStateChange(StateContext{ StateName::mainmenu });
		break;
	case PauseStates::saving:
		break;
	}
}

std::unique_ptr<PathFinder> GameManager::createPathFinder(const GameScene& scene) const
{
	auto map = std::make_unique<DistanceMap>(scene.getMapWidth() * 2, scene.getMapHeight() * 2, 0.5f);
	map->buildDistanceMap(scene.getObjects());
	return std::make_unique<AStar>(std::move(map), scene.getMapWidth() * 2, scene.getMapHeight() * 2, 0.5f);
}


GameManager::PauseState::PauseState(Renderer& renderer, IGameStateListener<PauseStates>& listener, int width, int height)
	: MenuState<PauseStates>(renderer, listener, std::string{ "Pause" }, width, height)
{
	std::vector<std::pair<std::string, std::function<void()>>> buttonData = {
		{"Resume", [this]() { this->listener.onGameStateChange(PauseStates::resume); }},
		{"Menu", [this]() { this->listener.onGameStateChange(PauseStates::exit); }}
	};
	createButtons(buttonData);
}
