#include "core/Engine.hpp"
#include "core/Log.hpp"

#if defined(ASHEN_PLATFORM_ANDROID)
#include <GLES3/gl3.h>
#else
#include <SDL3/SDL_opengl.h>
#endif

namespace ashen {
int Engine::Run() {
    if (!platform_.Initialize()) return 1;

    Uint64 previous = SDL_GetPerformanceCounter();
    const double frequency = static_cast<double>(SDL_GetPerformanceFrequency());
    Log(LogLevel::Info, "Ashen Engine M0 loop started.");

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

    platform_.Shutdown();
    Log(LogLevel::Info, "Ashen Engine stopped cleanly.");
    return 0;
}

void Engine::Update(const double deltaSeconds) {
    (void)deltaSeconds;
    // M0: platform loop only. Simulation systems arrive in later milestones.
}

void Engine::Render() {
    int width = 0;
    int height = 0;
    SDL_GetWindowSizeInPixels(platform_.Window(), &width, &height);
    glViewport(0, 0, width, height);
    glClearColor(0.12F, 0.24F, 0.16F, 1.0F); // Visible forest-green renderer test background.
    glClear(GL_COLOR_BUFFER_BIT);
}
}
