#pragma once

#include <SDL3/SDL.h>

namespace ashen {
class SdlPlatform final {
public:
    bool Initialize();
    void Shutdown();
    bool PollEvents(bool& running);
    SDL_Window* Window() const { return window_; }
    SDL_GLContext GraphicsContext() const { return context_; }

private:
    SDL_Window* window_ = nullptr;
    SDL_GLContext context_ = nullptr;
    bool initialized_ = false;
};
}
