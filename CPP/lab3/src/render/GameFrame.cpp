#include "render/GameFrame.h"
#include "core/Types.h"
#include <algorithm>


GameFrame::GameFrame(int w, int h, uint32_t c) 
    : buf(h * w, c), fon(h * w), width(w), height(h), depthBuf(h, INFINITY), columnStamp(h, 0) 
{
    createFon();
}

uint32_t& GameFrame::get(size_t x, size_t y) {
    return buf[x * height + y];
}

uint32_t GameFrame::get(size_t x, size_t y) const {
    return buf[x * height + y];
}

void GameFrame::set_column(int x, int yStart, int h, float d, float dr, uint32_t c) {
    if (x != curColumn) {
        curColumn = x;
        ++curStamp;
        if (curStamp == 0) { // переполнение (редко)
            std::fill(depthBuf.begin(), depthBuf.end(), INFINITY);
            std::fill(columnStamp.begin(), columnStamp.end(), 0);
            curStamp = 1;
        }
    }

    // Вычисляем цвет один раз для всего столбца (с учётом затенения)
    float n = 0.7f * d / dr;
    if (n > 1.0f) n = 1.0f;
    uint8_t r, g, b, a;
    Color::unpack_color(c, r, g, b, a);
    if (a == 0) return;
    float brightness = 1.0f - n;
    uint32_t finalColor = Color::pack_color(
        static_cast<uint8_t>(r * brightness),
        static_cast<uint8_t>(g * brightness),
        static_cast<uint8_t>(b * brightness),
        a
    );

    // Указатель на начало столбца в буфере
    uint32_t* colPtr = buf.data() + x * height;
    float* depthPtr = depthBuf.data();
    uint64_t* stampPtr = columnStamp.data();

    int endY = yStart + h;
    if (endY > height) endY = height;

    for (int y = yStart; y < endY; ++y) {
        if (stampPtr[y] == curStamp && d >= depthPtr[y])
            continue;
        depthPtr[y] = d;
        stampPtr[y] = curStamp;
        colPtr[y] = finalColor;
    }
}


void GameFrame::createFon() 
{
    for (int x = 0; x < width; ++x) {
        uint32_t* col = fon.data() + x * height;

        // Верхняя половина - небо (как в твоём последнем fill)
        for (int y = 0; y < height / 2; ++y) {
            col[y] = sky_color;
        }

        // Нижняя половина - градиент земли (как в твоём цикле)
        for (int y = height / 2; y < height; ++y) {
            int i = height - 1 - y;  // i от 0 до height/2-1 (снизу вверх)
            float n = 0.7f * static_cast<float>(i) / height * 2.0f;
            if (n > 1.0f) n = 1.0f;
            uint8_t r = static_cast<uint8_t>(254 * (1 - n));
            uint8_t g = static_cast<uint8_t>(220 * (1 - n));
            uint8_t b = static_cast<uint8_t>(150 * (1 - n));
            col[y] = Color::pack_color(r, g, b);
        }
    }
}


void GameFrame::set_fon() {
    //int i = 0;
    //for (; i < height / 2; ++i) {
    //    float n = 0.7 * static_cast<float>(i) / height * 2;
    //    if (n > 1) n = 1;
    //    auto color = Color::pack_color(254 * (1 - n), 220 * (1 - n), 150 * (1 - n));
    //    auto start = buf.begin() + (height - i - 1) * width;
    //    std::fill(start - width, start, color);
    //}
    //std::fill(buf.begin(), buf.begin() + (height - 1)*width / 2, sky_color);
    buf.assign(fon.begin(), fon.end());
}
