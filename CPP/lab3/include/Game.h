#pragma once

#include "render/Renderer.h"
#include "core/GameScene.h"
#include "states/GameState.h"
#include "states/StateContext.h"
#include "Config.h"


class Game : public IGameStateListener<StateContext> {
public:
	Game();
	void start();
	~Game();

	void onGameStateChange(StateContext newState) override;
	void checkStateChanging();
private:
	SDL_Window* window{};
	WindowConfig wc{};
	SettingsConfig sc{};

	std::unique_ptr<IGameState<StateContext>> currentState;
	std::unique_ptr<IGameState<StateContext>> newState;
	std::unique_ptr<Renderer> renderer;

	EventHandler eventHandler;
	//std::unique_ptr<GameScene> gameScene;
	//std::unique_ptr<MenuManager> menuManager;
};