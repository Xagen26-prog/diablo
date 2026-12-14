#pragma once

#include <cstdint>

namespace ashen {
class ForestScene final {
public:
    bool Initialize();
    void Render(int width, int height, float timeSeconds, float cameraX, float cameraY, float zoom);
    void Shutdown();

private:
    std::uint32_t program_ = 0;
    std::uint32_t vertexArray_ = 0;
    std::uint32_t vertexBuffer_ = 0;
    int vertexCount_ = 0;
};
}
