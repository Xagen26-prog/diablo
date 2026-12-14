#include "render/SpriteRenderer.hpp"
#include "render/SpriteAtlas.hpp"

#if defined(ASHEN_PLATFORM_ANDROID)
#include <GLES3/gl3.h>
#else
#include <SDL3/SDL_opengl.h>
#endif

#include <cstddef>

namespace ashen {
namespace {
GLuint CompileSpriteShader(GLenum type, const char* source) {
    const GLuint shader = glCreateShader(type);
    glShaderSource(shader, 1, &source, nullptr);
    glCompileShader(shader);
    GLint ok = GL_FALSE;
    glGetShaderiv(shader, GL_COMPILE_STATUS, &ok);
    if (ok != GL_TRUE) {
        glDeleteShader(shader);
        return 0;
    }
    return shader;
}
}

bool SpriteRenderer::Initialize(const SpriteAtlas& atlas) {
    if (!atlas.IsLoaded()) return false;
#if defined(ASHEN_PLATFORM_ANDROID)
    const char* vertexSource =
        "#version 300 es\nprecision highp float; layout(location=0) in vec2 aPos; "
        "layout(location=1) in vec2 aUv; out vec2 vUv; "
        "void main(){ gl_Position=vec4(aPos,0.0,1.0); vUv=aUv; }";
    const char* fragmentSource =
        "#version 300 es\nprecision highp float; in vec2 vUv; uniform sampler2D uAtlas; "
        "out vec4 color; void main(){ color=texture(uAtlas,vUv); }";
#else
    const char* vertexSource =
        "#version 330 core\nlayout(location=0) in vec2 aPos; "
        "layout(location=1) in vec2 aUv; out vec2 vUv; "
        "void main(){ gl_Position=vec4(aPos,0.0,1.0); vUv=aUv; }";
    const char* fragmentSource =
        "#version 330 core\nin vec2 vUv; uniform sampler2D uAtlas; "
        "out vec4 color; void main(){ color=texture(uAtlas,vUv); }";
#endif
    const GLuint vs = CompileSpriteShader(GL_VERTEX_SHADER, vertexSource);
    const GLuint fs = CompileSpriteShader(GL_FRAGMENT_SHADER, fragmentSource);
    if (!vs || !fs) {
        if (vs) glDeleteShader(vs);
        if (fs) glDeleteShader(fs);
        return false;
    }

    program_ = glCreateProgram();
    glAttachShader(program_, vs);
    glAttachShader(program_, fs);
    glLinkProgram(program_);
    glDeleteShader(vs);
    glDeleteShader(fs);
    GLint linked = GL_FALSE;
    glGetProgramiv(program_, GL_LINK_STATUS, &linked);
    if (linked != GL_TRUE) {
        Shutdown();
        return false;
    }

    glGenTextures(1, &texture_);
    glBindTexture(GL_TEXTURE_2D, texture_);
    glPixelStorei(GL_UNPACK_ALIGNMENT, 1);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
    glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, atlas.Width(), atlas.Height(),
                 0, GL_RGBA, GL_UNSIGNED_BYTE, atlas.Pixels());

    const float vertices[] = {
        // position       // UV; source SVG's first row is at texture v=0
        0, 0, 0, 1,
        1, 0, 1, 1,
        1, 1, 1, 0,
        0, 0, 0, 1,
        1, 1, 1, 0,
        0, 1, 0, 0
    };
    glGenVertexArrays(1, &vertexArray_);
    glGenBuffers(1, &vertexBuffer_);
    glBindVertexArray(vertexArray_);
    glBindBuffer(GL_ARRAY_BUFFER, vertexBuffer_);
    glBufferData(GL_ARRAY_BUFFER, sizeof(vertices), vertices, GL_STATIC_DRAW);
    glEnableVertexAttribArray(0);
    glVertexAttribPointer(0, 2, GL_FLOAT, GL_FALSE, sizeof(float) * 4,
                          reinterpret_cast<void*>(0));
    glEnableVertexAttribArray(1);
    glVertexAttribPointer(1, 2, GL_FLOAT, GL_FALSE, sizeof(float) * 4,
                          reinterpret_cast<void*>(sizeof(float) * 2));
    glBindVertexArray(0);
    atlasWidth_ = atlas.Width();
    atlasHeight_ = atlas.Height();
    return glGetError() == GL_NO_ERROR;
}

void SpriteRenderer::DrawCell(int column, int row, float x, float y,
                              float width, float height) {
    if (!program_ || !texture_ || column < 0 || column >= 3 || row < 0 || row >= 6)
        return;

    const float cellU = 1.0F / 3.0F;
    const float cellV = 1.0F / 6.0F;
    const float u0 = static_cast<float>(column) * cellU;
    const float u1 = u0 + cellU;
    const float v0 = static_cast<float>(row) * cellV;
    const float v1 = v0 + cellV;
    const float vertices[] = {
        x, y, u0, v1,
        x + width, y, u1, v1,
        x + width, y + height, u1, v0,
        x, y, u0, v1,
        x + width, y + height, u1, v0,
        x, y + height, u0, v0
    };

    glUseProgram(program_);
    glActiveTexture(GL_TEXTURE0);
    glBindTexture(GL_TEXTURE_2D, texture_);
    const GLint sampler = glGetUniformLocation(program_, "uAtlas");
    if (sampler >= 0) glUniform1i(sampler, 0);
    glBindVertexArray(vertexArray_);
    glBindBuffer(GL_ARRAY_BUFFER, vertexBuffer_);
    glBufferSubData(GL_ARRAY_BUFFER, 0, sizeof(vertices), vertices);
    glEnable(GL_BLEND);
    glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
    glDrawArrays(GL_TRIANGLES, 0, 6);
    glDisable(GL_BLEND);
    glBindVertexArray(0);
}

void SpriteRenderer::Shutdown() {
    if (vertexBuffer_) glDeleteBuffers(1, &vertexBuffer_);
    if (vertexArray_) glDeleteVertexArrays(1, &vertexArray_);
    if (texture_) glDeleteTextures(1, &texture_);
    if (program_) glDeleteProgram(program_);
    vertexBuffer_ = vertexArray_ = texture_ = program_ = 0;
    atlasWidth_ = atlasHeight_ = 0;
}
}
