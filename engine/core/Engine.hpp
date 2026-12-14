#pragma once

#include "platform/SdlPlatform.hpp"
#include "render/ForestScene.hpp"
#include "render/SpriteAtlas.hpp"
#include "render/SpriteRenderer.hpp"

namespace ashen {
class Engine final {
public:
    int Run();

private:
    void Update(double deltaSeconds);
    void Render();

    SdlPlatform platform_;
    ForestScene forestScene_;
    SpriteAtlas spriteAtlas_;
    SpriteRenderer spriteRenderer_;
    bool running_ = true;
    float elapsedSeconds_ = 0.0F;\n    float playerX_ = 0.0F;\n    float playerY_ = -0.48F;\n    float cameraX_ = 0.0F;\n    float cameraY_ = 0.0F;\n    bool playerMoving_ = false;
};
}
