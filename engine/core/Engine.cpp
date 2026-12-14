#include "core/Engine.hpp"
#include "core/Log.hpp"
#include "render/GlApi.hpp"

#include <algorithm>
#include <array>
#include <filesystem>

namespace ashen {
int Engine::Run() {
    if (!platform_.Initialize()) return 1;
    if (!gl::LoadFunctions()) {
        Log(LogLevel::Error, "Failed to load required OpenGL functions.");
        platform_.Shutdown();
        return 2;
    }

#if !defined(ASHEN_PLATFORM_ANDROID)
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
#else
    Log(LogLevel::Warning, "SVG atlas packaging for Android is not enabled yet.");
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
    elapsedSeconds_ += static_cast<float>(deltaSeconds);
}

void Engine::Render() {
    int width = 0;
    int height = 0;
    SDL_GetWindowSizeInPixels(platform_.Window(), &width, &height);
    forestScene_.Render(width, height, elapsedSeconds_);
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
    std::array<ForestProp, 5> props{{
        {0, 0, -0.92F,  0.02F, 0.34F, 0.50F},
        {1, 0, -0.48F,  0.18F, 0.30F, 0.44F},
        {2, 0,  0.48F,  0.10F, 0.34F, 0.50F},
        {0, 1, -0.12F, -0.72F, 0.22F, 0.20F},
        {2, 1,  0.18F, -0.76F, 0.20F, 0.18F}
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
