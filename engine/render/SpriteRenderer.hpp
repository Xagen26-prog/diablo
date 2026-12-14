#pragma once

#include <cstdint>

namespace ashen {
class SpriteAtlas;

class SpriteRenderer final {
public:
    bool Initialize(const SpriteAtlas& atlas);
    void SetCamera(float x, float y, float zoom);\n    void DrawCell(int column, int row, float x, float y, float width, float height);
    void Shutdown();

private:
    std::uint32_t program_ = 0;
    std::uint32_t vertexArray_ = 0;
    std::uint32_t vertexBuffer_ = 0;
    std::uint32_t texture_ = 0;
    int atlasWidth_ = 0;
    int atlasHeight_ = 0;\n    float cameraX_ = 0.0F;\n    float cameraY_ = 0.0F;\n    float zoom_ = 1.0F;
};
}
