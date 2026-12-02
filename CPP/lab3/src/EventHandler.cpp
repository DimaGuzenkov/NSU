#include "EventHandler.h"
#include "Logger.h"
#include <algorithm>


void EventHandler::updateEvents()
{
	SDL_Event event;
	playingEvent.modeChange = false;
	playingEvent.da = 0;
	while (SDL_PollEvent(&event)) {
		handleEvent(event);
	}

	auto newTime = SDL_GetTicks();
	playingEvent.dt = std::min((newTime - lastUpdate) / 1000.0f, 0.05f);
	//Logger::info("Dt %f", playingEvent.dt);
	lastUpdate = newTime;
}


void EventHandler::handleEvent(SDL_Event& event)
{
	if (event.type == SDL_QUIT) {
		quit = true;
	}

	if (event.type == SDL_MOUSEMOTION) {
		playingEvent.da = event.motion.xrel * 0.005;

		menuEvent.mouseMotion = true;
		menuEvent.x = event.motion.x;
		menuEvent.y = event.motion.y;
	}

	if (event.type == SDL_MOUSEBUTTONDOWN && event.button.button == SDL_BUTTON_LEFT) {
		menuEvent.mouseDown = true;
		menuEvent.mouseUp = false;
		menuEvent.x = event.button.x;
		menuEvent.y = event.button.y;
	}

	if (event.type == SDL_MOUSEBUTTONUP && event.button.button == SDL_BUTTON_LEFT) {
		menuEvent.mouseUp = true;
		menuEvent.mouseDown = false;
	}

	bool flag = event.type == SDL_KEYDOWN;
	
	switch (event.key.keysym.sym) {
		case SDLK_d: playingEvent.v[0] = flag; break;
		case SDLK_a: playingEvent.v[1] = flag; break;
		case SDLK_w: playingEvent.v[2] = flag; break;
		case SDLK_s: playingEvent.v[3] = flag; break;
		case SDLK_SPACE: playingEvent.shoot = flag; break;
		default: break;
	}
	playingEvent.offset.x = playingEvent.v[0] - playingEvent.v[1];
	playingEvent.offset.y = playingEvent.v[2] - playingEvent.v[3];

	if (event.type == SDL_KEYUP && event.key.keysym.sym == SDLK_ESCAPE) {
		playingEvent.modeChange = true;
	}
}
