#include "core/Engine.hpp"
#include "core/Log.hpp"
#include "render/GlApi.hpp"

#include <algorithm>
#include <array>
#include <vector>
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
    // SDL 3.2.28 searches relative paths from the APK assets root.
    // The file is packaged as app/src/main/assets/sprites/forest_atlas.svg.
    if (!spriteAtlas_.Load("sprites/forest_atlas.svg")) {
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
    // Slightly closer framing makes the hand-painted atlas art readable on phones.
    constexpr float cameraZoom = 1.12F;
    forestScene_.Render(width, height, elapsedSeconds_, cameraX_, cameraY_, cameraZoom);
    spriteRenderer_.SetCamera(cameraX_, cameraY_, cameraZoom);

    struct ForestProp {
        int column;
        int row;
        float x;
        float groundY;
        float width;
        float height;
    };

    // The atlas is the visible art layer: trees frame the clearing, small
    // plants decorate the path, and landmarks/enemies give the player goals.
    std::vector<ForestProp> props{
        // Rear tree line.
        {0, 0, -0.91F,  0.48F, 0.43F, 0.61F},
        {1, 0, -0.48F,  0.58F, 0.39F, 0.56F},
        {2, 0,  0.48F,  0.52F, 0.43F, 0.61F},
        {0, 0,  0.91F,  0.39F, 0.40F, 0.58F},
        {1, 0, -1.02F,  0.02F, 0.38F, 0.55F},
        {2, 0,  1.03F,  0.03F, 0.40F, 0.57F},

        // Forest floor: shrubs, grass, flowers, stones and mushrooms.
        {0, 1, -0.80F, -0.42F, 0.29F, 0.25F},
        {1, 1, -0.51F, -0.65F, 0.27F, 0.23F},
        {2, 1,  0.46F, -0.58F, 0.25F, 0.27F},
        {0, 2,  0.78F, -0.69F, 0.30F, 0.25F},
        {1, 2, -0.91F, -0.78F, 0.32F, 0.19F},
        {2, 2,  0.13F, -0.77F, 0.24F, 0.23F},
        {0, 1, -0.22F, -0.79F, 0.25F, 0.22F},
        {1, 1,  0.28F, -0.76F, 0.26F, 0.22F},
        {2, 1,  0.97F, -0.76F, 0.24F, 0.21F},
        {2, 2, -0.65F, -0.35F, 0.22F, 0.21F},

        // Stream, campfire and portal landmarks.
        {0, 3, -0.77F, -0.19F, 0.47F, 0.36F},
        {1, 3,  0.70F, -0.75F, 0.31F, 0.39F},
        {2, 3,  0.75F,  0.17F, 0.36F, 0.49F},

        // World props and creatures.
        {1, 2, -0.58F, -0.79F, 0.31F, 0.20F},
        {1, 5,  0.88F, -0.79F, 0.28F, 0.28F},
        {2, 5, -0.92F, -0.78F, 0.28F, 0.28F},
        {2, 4,  0.94F, -0.34F, 0.38F, 0.32F},
        {0, 5, -0.91F, -0.22F, 0.29F, 0.39F},

        // Player stays prominent near the center of the clearing.
        {0, 4, playerX_ - 0.16F, playerY_ - 0.25F, 0.32F, 0.43F}
    };

    // Draw distant objects first and foreground plants last.
    props.back().column = playerMoving_ ? 1 : 0;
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
