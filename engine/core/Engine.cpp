#include "core/Engine.hpp"
#include "core/Log.hpp"
#include "render/GlApi.hpp"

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
    }
    if (basePath) SDL_free(const_cast<char*>(basePath));
#else
    Log(LogLevel::Warning, "SVG atlas packaging for Android is not enabled yet.");
#endif

    if (!forestScene_.Initialize()) {
        Log(LogLevel::Error, "Forest scene renderer initialization failed.");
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
}
}
