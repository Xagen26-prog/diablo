cmake_minimum_required(VERSION 3.24)
project(AshenEngine VERSION 0.1.0 LANGUAGES C CXX)

option(ASHEN_FETCH_SDL "Download SDL3 when no package is installed" ON)
option(ASHEN_BUILD_TESTS "Build Ashen Engine tests" OFF)

set(CMAKE_CXX_STANDARD 20)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS OFF)

if(ANDROID)
    set(SDL_SHARED ON CACHE BOOL "" FORCE)
    set(SDL_STATIC OFF CACHE BOOL "" FORCE)
    set(SDL_TESTS OFF CACHE BOOL "" FORCE)
    set(SDL_EXAMPLES OFF CACHE BOOL "" FORCE)
endif()

find_package(SDL3 CONFIG QUIET)
if(NOT TARGET SDL3::SDL3)
    if(NOT ASHEN_FETCH_SDL)
        message(FATAL_ERROR "SDL3 was not found. Install SDL3 or set ASHEN_FETCH_SDL=ON.")
    endif()
    include(FetchContent)
    if(ANDROID)
        set(SDL_SHARED ON CACHE BOOL "" FORCE)
        set(SDL_STATIC OFF CACHE BOOL "" FORCE)
    else()
        set(SDL_SHARED OFF CACHE BOOL "" FORCE)
        set(SDL_STATIC ON CACHE BOOL "" FORCE)
    endif()
    set(SDL_TESTS OFF CACHE BOOL "" FORCE)
    set(SDL_EXAMPLES OFF CACHE BOOL "" FORCE)
    FetchContent_Declare(SDL3
        GIT_REPOSITORY https://github.com/libsdl-org/SDL.git
        GIT_TAG release-3.2.28
        GIT_SHALLOW TRUE
    )
    FetchContent_MakeAvailable(SDL3)
endif()

set(ASHEN_ENGINE_SOURCES
    engine/core/Engine.cpp
    engine/render/ForestScene.cpp
    engine/render/GlApi.cpp
    engine/render/SpriteAtlas.cpp
    engine/render/SpriteRenderer.cpp
    engine/core/Log.cpp
    engine/platform/SdlPlatform.cpp
)

if(ANDROID)
    add_library(main SHARED src/main.cpp ${ASHEN_ENGINE_SOURCES})
    set(ASHEN_APP_TARGET main)
    target_compile_definitions(main PRIVATE ASHEN_PLATFORM_ANDROID=1)
    find_library(ANDROID_GLES_LIBRARY GLESv3 REQUIRED)
    target_link_libraries(main PRIVATE SDL3::SDL3 ${ANDROID_GLES_LIBRARY} android log)
else()
    add_executable(ashen_engine src/main.cpp ${ASHEN_ENGINE_SOURCES})
    set(ASHEN_APP_TARGET ashen_engine)
    target_compile_definitions(ashen_engine PRIVATE ASHEN_PLATFORM_DESKTOP=1)
    find_package(OpenGL REQUIRED)
    target_link_libraries(ashen_engine PRIVATE SDL3::SDL3 OpenGL::GL)
    add_custom_command(TARGET ashen_engine POST_BUILD
        COMMAND ${CMAKE_COMMAND} -E copy_directory
                "${CMAKE_SOURCE_DIR}/assets" "$<TARGET_FILE_DIR:ashen_engine>/assets"
        VERBATIM
    )
endif()

target_include_directories(${ASHEN_APP_TARGET} PRIVATE engine third_party/nanosvg)
if(NOT ANDROID)
    target_link_libraries(${ASHEN_APP_TARGET} PRIVATE SDL3::SDL3)
endif()
if(MSVC)
    target_compile_options(${ASHEN_APP_TARGET} PRIVATE /W4 /permissive-)
else()
    target_compile_options(${ASHEN_APP_TARGET} PRIVATE -Wall -Wextra -Wpedantic)
endif()
