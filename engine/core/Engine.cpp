#include "core/Engine.hpp"
#include "core/Log.hpp"
#include "render/GlApi.hpp"

namespace ashen {
int Engine::Run() {
    if (!platform_.Initialize()) return 1;
    if (!gl::LoadFunctions()) {
        Log(LogLevel::Error, "Failed to load required OpenGL functions.");
        platform_.Shutdown();
        return 2;
    }
    if (!forestScene_.Initialize()) {
        Log(LogLevel::Error, "Forest scene renderer initialization failed.");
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
