#pragma once

#include "render/Renderer.h"
#include "EventHandler.h"


struct StateData;


template<typename T>
class IGameStateListener
{
public:
	virtual void onGameStateChange(T newState) = 0;
};


template<typename T>
class IGameState 
{
public:
	IGameState(IGameStateListener<T>& listener) : listener(listener) {}
	virtual ~IGameState() = default;

	virtual void render(Renderer& renderer) = 0;
	virtual void applyEvents(EventHandler& eventHandler) = 0;
	virtual bool isRunning() = 0;
protected:
	IGameStateListener<T>& listener;
};
