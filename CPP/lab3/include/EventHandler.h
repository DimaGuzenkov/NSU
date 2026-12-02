#pragma once

#include <SDL2/SDL.h>
#include "core/Types.h"


struct MenuEvent
{
	bool mouseDown{};
	bool mouseUp{};
	bool mouseMotion{};
	int x{};
	int y{};
};


struct PlayingEvent
{
	bool shoot{};
	Point offset{};
	float da{};
	float dt{};
	bool modeChange{};
	bool v[4]{false,false,false,false};
};


class EventHandler
{
public:
	EventHandler() = default;

	void updateEvents();

	inline const PlayingEvent& getPlayingEvent() { return playingEvent; };
	inline const MenuEvent& getMenuEvent() { return menuEvent; }

	inline bool isQuit() const { return quit; }
private:
	void handleEvent(SDL_Event& event);

	PlayingEvent playingEvent{};
	MenuEvent menuEvent{};
	bool quit{};

	Uint32 lastUpdate{ SDL_GetTicks() };
};
