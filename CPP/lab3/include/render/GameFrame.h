#pragma once

#include <vector>
#include "core/Types.h"


class GameFrame {
public:
    GameFrame(int w, int h, uint32_t c = ground_color);

    uint32_t& get(size_t x, size_t y);
    uint32_t get(size_t x, size_t y) const;

    void set_column(int i, int y, int h, float d, float dr, uint32_t c);
    void set_fon();
    void createFon();

    const uint32_t* get_frame_data() const noexcept { return buf.data(); }
    int get_width() const noexcept { return width; }
    int get_height() const noexcept { return height; }
    int getRowSize() const noexcept { return width * sizeof(uint32_t); }
private:

    

    std::vector<uint32_t> buf;
    std::vector<uint32_t> fon;
    std::vector<float> depthBuf;
    std::vector<uint64_t> columnStamp;
    uint64_t curStamp{ 1 };
    int curColumn = 0;
    int width;
    int height;
};
