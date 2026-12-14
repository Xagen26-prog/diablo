#include "core/Log.hpp"
#include <SDL3/SDL_log.h>
#include <string>

namespace ashen {
void Log(const LogLevel level, const std::string_view message) {
    const std::string owned(message);
    switch (level) {
        case LogLevel::Info: SDL_LogInfo(SDL_LOG_CATEGORY_APPLICATION, "%s", owned.c_str()); break;
        case LogLevel::Warning: SDL_LogWarn(SDL_LOG_CATEGORY_APPLICATION, "%s", owned.c_str()); break;
        case LogLevel::Error: SDL_LogError(SDL_LOG_CATEGORY_APPLICATION, "%s", owned.c_str()); break;
    }
}
}
