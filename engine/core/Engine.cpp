#include "core/Engine.hpp"
#include "core/Log.hpp"
#include "render/GlApi.hpp"

#include <algorithm>
#include <array>
#include <filesystem>
#include <cmath>

namespace ashen {
int Engine::Run() {
    if (!platform_.Initialize()) return 1;
    if (!gl::LoadFunctions()) {
        Log(LogLevel::Error, "Failed to load required OpenGL functions.");
        platform_.Shutdown();
        return 2;
    }

#if defined(ASHEN_PLATFORM_ANDROID)
    // SDL 3.2.28 resolves relative read paths against the APK assets directory.
    if (!spriteAtlas_.Load("assets/sprites/forest_atlas.svg")) {
        Log(LogLevel::Warning, "Android sprite atlas is unavailable; continuing with fallback scene.");
    } else if (!spriteRenderer_.Initialize(spriteAtlas_)) {
        Log(LogLevel::Warning, "GPU sprite renderer initialization failed; continuing with fallback scene.");
    }
#else
    const char* basePath = SDL_GetBasePath();
    std::filesystem::path atlasPath = std::filesystem::path(basePath ? basePath : "") /
                                      "assets/sprites/forest_atlas.svg";
    if (!std::filesystem::exists(atlasPath)) {
        atlasPath = std::filesystem::current_path() /
                    "assets/sprites/forest_atlas.svg";
    }
    if (!spriteAtlas_.Load(atlasPath.string())) {
        Log(LogLevel::Warning, "Sprite atlas is not available; continuing with fallback scene.");
    } else if (!spriteRenderer_.Initialize(spriteAtlas_)) {
        Log(LogLevel::Warning, "GPU sprite renderer initialization failed; continuing with fallback scene.");
    }
    if (basePath) SDL_free(const_cast<char*>(basePath));
#endif

    if (!forestScene_.Initialize()) {
        Log(LogLevel::Error, "Forest scene renderer initialization failed.");
        spriteRenderer_.Shutdown();
        spriteAtlas_.Unload();
        platform_.Shutdown();
        return 2;
    }

    Uint64 previous = SDL_GetPerformanceCounter();
    const double frequency = static_cast<double>(SDL_GetPerformanceFrequency());
    Log(LogLevel::Info, "Ashen Engine M1 forest scene started.");

    while (running_) {
        platform_.PollEvents(running_);
        if (!running_) break;

        const Uint64 now = SDL_GetPerformanceCounter();
        const double delta = static_cast<double>(now - previous) / frequency;
        previous = now;

        Update(delta);
        Render();
        SDL_GL_SwapWindow(platform_.Window());
    }

    forestScene_.Shutdown();
    spriteRenderer_.Shutdown();
    spriteAtlas_.Unload();
    platform_.Shutdown();
    Log(LogLevel::Info, "Ashen Engine stopped cleanly.");
    return 0;
}

void Engine::Update(const double deltaSeconds) {
    const float dt = static_cast<float>(std::min(deltaSeconds, 0.05));
    elapsedSeconds_ += dt;
    const bool* keys = SDL_GetKeyboardState(nullptr);
    float moveX = 0.0F;
    float moveY = 0.0F;
    if (keys[SDL_SCANCODE_A] || keys[SDL_SCANCODE_LEFT]) moveX -= 1.0F;
    if (keys[SDL_SCANCODE_D] || keys[SDL_SCANCODE_RIGHT]) moveX += 1.0F;
    if (keys[SDL_SCANCODE_W] || keys[SDL_SCANCODE_UP]) moveY += 1.0F;
    if (keys[SDL_SCANCODE_S] || keys[SDL_SCANCODE_DOWN]) moveY -= 1.0F;
    const float length = std::sqrt(moveX * moveX + moveY * moveY);
    playerMoving_ = length > 0.0F;
    if (playerMoving_) {
        moveX /= length;
        moveY /= length;
        constexpr float moveSpeed = 0.78F;
        playerX_ += moveX * moveSpeed * dt;
        playerY_ += moveY * moveSpeed * dt;
    }
    const float follow = 1.0F - std::exp(-5.5F * dt);
    cameraX_ += (playerX_ - cameraX_) * follow;
    cameraY_ += (playerY_ - cameraY_) * follow;
}

void Engine::Render() {
    int width = 0;
    int height = 0;
    SDL_GetWindowSizeInPixels(platform_.Window(), &width, &height);
    constexpr float cameraZoom = 1.0F;
    forestScene_.Render(width, height, elapsedSeconds_, cameraX_, cameraY_, cameraZoom);
    spriteRenderer_.SetCamera(cameraX_, cameraY_, cameraZoom);
    // Temporary screen-space forest props. Draw far objects first and
    // near objects last, using their ground-contact Y as the depth key.
    struct ForestProp {
        int column;
        int row;
        float x;
        float groundY;
        float width;
        float height;
    };
    std::array<ForestProp, 6> props{{
        {0, 0, -0.92F,  0.02F, 0.34F, 0.50F},
        {1, 0, -0.48F,  0.18F, 0.30F, 0.44F},
        {2, 0,  0.48F,  0.10F, 0.34F, 0.50F},
        {0, 1, -0.12F, -0.72F, 0.22F, 0.20F},
        {2, 1,  0.18F, -0.76F, 0.20F, 0.18F},
        {playerMoving_ ? 1 : 0, 4, playerX_ - 0.105F, playerY_ - 0.20F, 0.21F, 0.27F}
    }};
    std::stable_sort(props.begin(), props.end(),
        [](const ForestProp& a, const ForestProp& b) {
            return a.groundY > b.groundY;
        });
    for (const ForestProp& prop : props) {
        spriteRenderer_.DrawCell(prop.column, prop.row, prop.x, prop.groundY,
                                 prop.width, prop.height);
    }
}
}
