#pragma once

#include <cstdint>
#include <string>
#include <vector>

namespace ashen {
class SpriteAtlas final {
public:
    bool Load(const std::string& path);
    void Unload();
    bool IsLoaded() const { return !pixels_.empty(); }
    int Width() const { return width_; }
    int Height() const { return height_; }
    const std::uint8_t* Pixels() const { return pixels_.data(); }

private:
    int width_ = 0;
    int height_ = 0;
    std::vector<std::uint8_t> pixels_;
};
}
