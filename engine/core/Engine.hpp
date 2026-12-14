#pragma once

#include "platform/SdlPlatform.hpp"

namespace ashen {
class Engine final {
public:
    int Run();

private:
    void Update(double deltaSeconds);
    void Render();

    SdlPlatform platform_;
    bool running_ = true;
};
}
