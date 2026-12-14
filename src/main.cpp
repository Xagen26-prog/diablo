#include "core/Engine.hpp"
#include <SDL3/SDL_main.h>

int main(int argc, char** argv) {
    (void)argc;
    (void)argv;
    ashen::Engine engine;
    return engine.Run();
}
