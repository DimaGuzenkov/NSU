#include "ui/UIElements.h"
#include "Logger.h"


Button::Button(const std::string& text,
    const Rect& rect,
    const Color& normalBg,
    const Color& hoverBg,
    const Color& pressedBg,
    const Color& disabledBg,
    const Color& textColor,
    std::function<void()> onClick)
    : text(text), rect(rect),
    normalBg(normalBg), hoverBg(hoverBg),
    pressedBg(pressedBg), disabledBg(disabledBg),
    textColor(textColor), onClick(onClick) {
}

void Button::handleEvent(const MenuEvent& event) {
    if (disabled) return;

    if (event.mouseMotion) {
        hovered = (event.x >= rect.x && event.x < rect.x + rect.w &&
            event.y >= rect.y && event.y < rect.y + rect.h);
    }

    if (event.mouseDown) {
        if (event.x >= rect.x && event.x < rect.x + rect.w &&
            event.y >= rect.y && event.y < rect.y + rect.h) {
            pressed = true;
        }
    }

    if (event.mouseUp) {
        if (pressed && hovered && onClick) {
            onClick();
        }
        pressed = false;
    }
}

Color Button::getCurrentBgColor() const {
    if (disabled) return disabledBg;
    if (pressed) return pressedBg;
    if (hovered) return hoverBg;
    return normalBg;
}
