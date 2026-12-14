#pragma once

#include <string_view>

namespace ashen {
enum class LogLevel { Info, Warning, Error };
void Log(LogLevel level, std::string_view message);
}
