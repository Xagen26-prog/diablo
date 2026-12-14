#include "platform/SdlPlatform.hpp"
#include "core/Log.hpp"

#if defined(ASHEN_PLATFORM_ANDROID)
#include <GLES3/gl3.h>
#else
#include <SDL3/SDL_opengl.h>
#endif

namespace ashen {
bool SdlPlatform::Initialize() {
    if (!SDL_Init(SDL_INIT_VIDEO | SDL_INIT_AUDIO | SDL_INIT_GAMEPAD)) {
        Log(LogLevel::Error, SDL_GetError());
        return false;
    }
    initialized_ = true;

#if defined(ASHEN_PLATFORM_ANDROID)
    SDL_GL_SetAttribute(SDL_GL_CONTEXT_PROFILE_MASK, SDL_GL_CONTEXT_PROFILE_ES);
    SDL_GL_SetAttribute(SDL_GL_CONTEXT_MAJOR_VERSION, 3);
    SDL_GL_SetAttribute(SDL_GL_CONTEXT_MINOR_VERSION, 0);
#else
    SDL_GL_SetAttribute(SDL_GL_CONTEXT_PROFILE_MASK, SDL_GL_CONTEXT_PROFILE_CORE);
    SDL_GL_SetAttribute(SDL_GL_CONTEXT_MAJOR_VERSION, 3);
    SDL_GL_SetAttribute(SDL_GL_CONTEXT_MINOR_VERSION, 3);
#endif
    SDL_GL_SetAttribute(SDL_GL_DOUBLEBUFFER, 1);
    SDL_GL_SetAttribute(SDL_GL_DEPTH_SIZE, 0);
    SDL_GL_SetAttribute(SDL_GL_STENCIL_SIZE, 0);

    const SDL_WindowFlags flags = SDL_WINDOW_OPENGL | SDL_WINDOW_RESIZABLE |
                                  SDL_WINDOW_HIGH_PIXEL_DENSITY;
    window_ = SDL_CreateWindow("Ashen Engine", 960, 600, flags);
    if (!window_) {
        Log(LogLevel::Error, SDL_GetError());
        Shutdown();
        return false;
    }
    context_ = SDL_GL_CreateContext(window_);
    if (!context_) {
        Log(LogLevel::Error, SDL_GetError());
        Shutdown();
        return false;
    }
    if (!SDL_GL_MakeCurrent(window_, context_)) {
        Log(LogLevel::Error, SDL_GetError());
        Shutdown();
        return false;
    }
    SDL_GL_SetSwapInterval(1);
    Log(LogLevel::Info, "Ashen Engine platform initialized.");
    return true;
}

bool SdlPlatform::PollEvents(bool& running) {
    SDL_Event event{};
    while (SDL_PollEvent(&event)) {
        if (event.type == SDL_EVENT_QUIT) running = false;
        if (event.type == SDL_EVENT_KEY_DOWN &&
            event.key.key == SDLK_ESCAPE && !event.key.repeat) running = false;
        if (event.type == SDL_EVENT_WINDOW_CLOSE_REQUESTED) running = false;
    }
    return running;
}

void SdlPlatform::Shutdown() {
    if (context_) {
        SDL_GL_DestroyContext(context_);
        context_ = nullptr;
    }
    if (window_) {
        SDL_DestroyWindow(window_);
        window_ = nullptr;
    }
    if (initialized_) {
        SDL_Quit();
        initialized_ = false;
    }
}
}
