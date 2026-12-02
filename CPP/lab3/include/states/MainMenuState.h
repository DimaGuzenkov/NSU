#include "MenuState.h"
#include "StateContext.h"


class MainMenuState : public MenuState<StateContext>
{
public:
	MainMenuState(Renderer& renderer, IGameStateListener<StateContext>& listener, std::string label, int width, int height);
	~MainMenuState() = default;
private:
	std::string selectedLevel = "level1";
};


class LevelChooseState : public MenuState<StateContext>
{
public:
	using MenuState<StateContext>::MenuState;
	void render(Renderer& renderer) override;
};


class EndGameState : public MenuState<StateContext>
{
public:
	EndGameState(Renderer&, IGameStateListener<StateContext>&, bool win, int width, int height);
	~EndGameState() = default;
};
