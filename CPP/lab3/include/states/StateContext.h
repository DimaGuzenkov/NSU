#pragma once

#include <optional>
#include <string>


enum class StateName {
    mainmenu,
    levelchoose,
    playing,
    endgame
};


struct StateContext {
    StateContext(StateName state) : state(state) {}
    StateContext(StateName state, std::string level) : state(state), levelName(level) {}
    StateContext(StateName state, bool victory) : state(state), victory(victory) {}

    std::string levelName{};
    bool victory{};
    int score{};
    StateName state;
    
};