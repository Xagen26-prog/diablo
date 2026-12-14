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

    // The atlas is now used for the visible forest layout, not just a tiny
    // test sample. Positions are world-space and sorted by ground contact.
    struct ForestProp {
        int column;
        int row;
        float x;
        float groundY;
        float width;
        float height;
    };
    std::array<ForestProp, 23> props{{
        // Background tree line.
        {0, 0, -0.94F,  0.38F, 0.34F, 0.50F},
        {1, 0, -0.53F,  0.52F, 0.31F, 0.46F},
        {2, 0,  0.53F,  0.45F, 0.34F, 0.50F},
        {0, 0,  0.91F,  0.30F, 0.31F, 0.46F},
        // Ground cover and natural details.
        {0, 1, -0.78F, -0.40F, 0.23F, 0.21F},
        {1, 1, -0.48F, -0.67F, 0.22F, 0.18F},
        {2, 1,  0.43F, -0.61F, 0.22F, 0.19F},
        {0, 2,  0.77F, -0.71F, 0.20F, 0.18F},
        {1, 2, -0.91F, -0.79F, 0.27F, 0.15F},
        {2, 2,  0.10F, -0.79F, 0.18F, 0.17F},
        {0, 3,  0.64F, -0.31F, 0.34F, 0.20F},
        // Interactive-world placeholders and landmarks.
        {2, 3,  0.78F,  0.08F, 0.25F, 0.37F},
        {1, 3, -0.69F, -0.76F, 0.20F, 0.23F},
        {2, 4,  0.87F, -0.80F, 0.25F, 0.25F},
        {0, 5, -0.88F, -0.28F, 0.22F, 0.30F},
        {1, 5,  0.72F, -0.78F, 0.20F, 0.20F},
        {2, 5, -0.72F, -0.78F, 0.18F, 0.20F},
        // More trees frame the playable clearing.
        {1, 0, -1.02F, -0.04F, 0.30F, 0.44F},
        {2, 0,  1.02F, -0.08F, 0.31F, 0.46F},
        // Player sprite is drawn among the world objects.
        {0, 4, playerX_ - 0.105F, playerY_ - 0.20F, 0.21F, 0.27F},
        // Extra vegetation to make the clearing feel populated.
        {0, 1, -0.24F, -0.78F, 0.20F, 0.18F},
        {2, 1,  0.27F, -0.76F, 0.20F, 0.18F},
        {0, 2,  0.96F, -0.76F, 0.18F, 0.17F}
    }};

    // Select the walking placeholder while moving; full frame animation is
    // a separate next milestone and is not faked by this two-pose atlas.
    props[19].column = playerMoving_ ? 1 : 0;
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
