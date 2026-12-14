#pragma once

#include "platform/SdlPlatform.hpp"
#include "render/ForestScene.hpp"
#include "render/SpriteAtlas.hpp"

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
    bool running_ = true;
    float elapsedSeconds_ = 0.0F;
};
}
