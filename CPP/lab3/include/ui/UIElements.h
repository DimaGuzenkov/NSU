#pragma once
#include <string>
#include <functional>
#include "core/Types.h"
#include "EventHandler.h"


class Button {
public:
    Button(const std::string& text,
        const Rect& rect,
        const Color& normalBg,
        const Color& hoverBg,
        const Color& pressedBg,
        const Color& disabledBg,
        const Color& textColor,
        std::function<void()> onClick);

    // Обработка событий (мышь)
    void handleEvent(const MenuEvent& event);

    // Геттеры для Renderer
    const std::string& getText() const { return text; }
    const Rect& getRect() const { return rect; }
    Color getCurrentBgColor() const;
    Color getTextColor() const { return textColor; }
    bool isDisabled() const { return disabled; }

    // Управление состоянием
    void setDisabled(bool disabled) { this->disabled = disabled; }

private:
    std::string text;
    Rect rect;
    Color normalBg, hoverBg, pressedBg, disabledBg;
    Color textColor;
    std::function<void()> onClick;

    bool hovered = false;
    bool pressed = false;
    bool disabled = false;
};
