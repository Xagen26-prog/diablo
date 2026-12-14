#define NANOSVG_IMPLEMENTATION
#include "nanosvg.h"
#define NANOSVGRAST_IMPLEMENTATION
#include "nanosvgrast.h"

#include "render/SpriteAtlas.hpp"
#include "core/Log.hpp"

#include <SDL3/SDL.h>
#include <limits>
#include <utility>

namespace ashen {
bool SpriteAtlas::Load(const std::string& path) {
    Unload();

    // SDL_LoadFile supports Android APK assets as well as regular desktop files.
    // NanoSVG modifies its input, so it receives its own mutable SDL buffer.
    char* svgData = static_cast<char*>(SDL_LoadFile(path.c_str(), nullptr));
    if (!svgData) {
        Log(LogLevel::Warning, "Could not read sprite atlas SVG: " + path +
                               " (" + SDL_GetError() + ")");
        return false;
    }

    NSVGimage* image = nsvgParse(svgData, "px", 96.0F);
    SDL_free(svgData);
    if (!image) {
        Log(LogLevel::Warning, "Could not parse sprite atlas SVG: " + path);
        return false;
    }

    const int width = static_cast<int>(image->width + 0.5F);
    const int height = static_cast<int>(image->height + 0.5F);
    if (width <= 0 || height <= 0 ||
        static_cast<std::uint64_t>(width) * static_cast<std::uint64_t>(height) >
            (std::numeric_limits<std::size_t>::max() / 4U)) {
        nsvgDelete(image);
        Log(LogLevel::Error, "Sprite atlas has invalid dimensions.");
        return false;
    }

    NSVGrasterizer* rasterizer = nsvgCreateRasterizer();
    if (!rasterizer) {
        nsvgDelete(image);
        Log(LogLevel::Error, "Could not create SVG rasterizer.");
        return false;
    }

    std::vector<std::uint8_t> pixels(static_cast<std::size_t>(width) *
                                     static_cast<std::size_t>(height) * 4U);
    nsvgRasterize(rasterizer, image, 0.0F, 0.0F, 1.0F, pixels.data(),
                  width, height, width * 4);
    nsvgDeleteRasterizer(rasterizer);
    nsvgDelete(image);

    width_ = width;
    height_ = height;
    pixels_ = std::move(pixels);
    Log(LogLevel::Info, "Sprite atlas rasterized: " + std::to_string(width_) +
                        "x" + std::to_string(height_));
    return true;
}

void SpriteAtlas::Unload() {
    pixels_.clear();
    pixels_.shrink_to_fit();
    width_ = 0;
    height_ = 0;
}
}
