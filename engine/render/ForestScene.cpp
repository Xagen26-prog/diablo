#include "render/ForestScene.hpp"
#include "render/GlApi.hpp"

#include <vector>
#include <cmath>

#if defined(ASHEN_PLATFORM_ANDROID)
#include <GLES3/gl3.h>
#else
#include <SDL3/SDL_opengl.h>
#endif

namespace ashen {
namespace {
struct Vertex {
    float x, y;
    float r, g, b;
    float sway = 0.0F;
};

void Triangle(std::vector<Vertex>& out, float ax, float ay, float bx, float by,
              float cx, float cy, float r, float g, float b, float sway = 0.0F) {
    out.push_back({ax, ay, r, g, b, sway});
    out.push_back({bx, by, r, g, b, sway});
    out.push_back({cx, cy, r, g, b, sway});
}

void Quad(std::vector<Vertex>& out, float x, float y, float w, float h,
          float r, float g, float b) {
    Triangle(out, x, y, x + w, y, x + w, y + h, r, g, b);
    Triangle(out, x, y, x + w, y + h, x, y + h, r, g, b);
}

void Diamond(std::vector<Vertex>& out, float x, float y, float rx, float ry,
             float r, float g, float b) {
    Triangle(out, x, y + ry, x + rx, y, x, y - ry, r, g, b);
    Triangle(out, x, y + ry, x, y - ry, x - rx, y, r, g, b);
}

void LeafBlob(std::vector<Vertex>& out, float x, float y, float rx, float ry,
              float r, float g, float b) {
    constexpr int segments = 12;
    for (int i = 0; i < segments; ++i) {
        const float a0 = 6.2831853F * static_cast<float>(i) / segments;
        const float a1 = 6.2831853F * static_cast<float>(i + 1) / segments;
        Triangle(out, x, y, x + std::cos(a0) * rx, y + std::sin(a0) * ry,
                 x + std::cos(a1) * rx, y + std::sin(a1) * ry, r, g, b, 1.0F);
    }
}

void Tree(std::vector<Vertex>& out, float x, float y, float s) {
    Diamond(out, x, y - 0.015F * s, 0.075F * s, 0.025F * s, 0.025F, 0.055F, 0.035F);
    Quad(out, x - 0.018F * s, y, 0.036F * s, 0.19F * s, 0.27F, 0.13F, 0.065F);
    Quad(out, x - 0.055F * s, y + 0.105F * s, 0.055F * s, 0.018F * s, 0.31F, 0.16F, 0.075F);
    Quad(out, x + 0.012F * s, y + 0.145F * s, 0.050F * s, 0.016F * s, 0.31F, 0.16F, 0.075F);
    LeafBlob(out, x, y + 0.29F * s, 0.105F * s, 0.13F * s, 0.045F, 0.18F, 0.085F);
    LeafBlob(out, x - 0.075F * s, y + 0.24F * s, 0.080F * s, 0.095F * s, 0.065F, 0.25F, 0.105F);
    LeafBlob(out, x + 0.075F * s, y + 0.25F * s, 0.082F * s, 0.10F * s, 0.075F, 0.28F, 0.115F);
    LeafBlob(out, x - 0.025F * s, y + 0.39F * s, 0.085F * s, 0.105F * s, 0.10F, 0.34F, 0.13F);
    LeafBlob(out, x + 0.035F * s, y + 0.34F * s, 0.082F * s, 0.095F * s, 0.12F, 0.38F, 0.15F);
    LeafBlob(out, x - 0.045F * s, y + 0.31F * s, 0.025F * s, 0.035F * s, 0.18F, 0.43F, 0.18F);
}

GLuint Compile(GLenum type, const char* source) {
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

bool ForestScene::Initialize() {
#if defined(ASHEN_PLATFORM_ANDROID)
    const char* vertexSource =
        "#version 300 es\nprecision highp float;\n"
        "layout(location=0) in vec2 aPosition; layout(location=1) in vec3 aColor; "
        "layout(location=2) in float aSway; uniform float uTime; out vec3 vColor; "
        "uniform float uCameraX; uniform float uCameraY; uniform float uZoom; "
        "void main(){ vec2 p=aPosition; p.x += sin(uTime*1.7 + aPosition.y*8.0 + aPosition.x*5.0)*0.028*aSway; p.y += cos(uTime*1.2 + aPosition.x*6.0)*0.010*aSway; p=(p-vec2(uCameraX,uCameraY))*uZoom; "
        "gl_Position=vec4(p,0.0,1.0); vColor=aColor; }";
    const char* fragmentSource =
        "#version 300 es\nprecision highp float;\n"
        "in vec3 vColor; out vec4 color; void main(){ color=vec4(vColor,1.0); }";
#else
    const char* vertexSource =
        "#version 330 core\n"
        "layout(location=0) in vec2 aPosition; layout(location=1) in vec3 aColor; "
        "layout(location=2) in float aSway; uniform float uTime; out vec3 vColor; "
        "uniform float uCameraX; uniform float uCameraY; uniform float uZoom; "
        "void main(){ vec2 p=aPosition; p.x += sin(uTime*1.35 + p.y*7.0 + aPosition.x*4.0)*0.010*aSway; p.y += cos(uTime*1.05 + p.x*5.0)*0.004*aSway; p=(p-vec2(uCameraX,uCameraY))*uZoom; "
        "gl_Position=vec4(p,0.0,1.0); vColor=aColor; }";
    const char* fragmentSource =
        "#version 330 core\n"
        "in vec3 vColor; out vec4 color; void main(){ color=vec4(vColor,1.0); }";
#endif

    const GLuint vertexShader = Compile(GL_VERTEX_SHADER, vertexSource);
    const GLuint fragmentShader = Compile(GL_FRAGMENT_SHADER, fragmentSource);
    if (!vertexShader || !fragmentShader) {
        if (vertexShader) glDeleteShader(vertexShader);
        if (fragmentShader) glDeleteShader(fragmentShader);
        return false;
    }

    program_ = glCreateProgram();
    glAttachShader(program_, vertexShader);
    glAttachShader(program_, fragmentShader);
    glLinkProgram(program_);
    glDeleteShader(vertexShader);
    glDeleteShader(fragmentShader);

    GLint linked = GL_FALSE;
    glGetProgramiv(program_, GL_LINK_STATUS, &linked);
    if (linked != GL_TRUE) {
        Shutdown();
        return false;
    }

    std::vector<Vertex> vertices;
    // Continuous forest floor.
    Quad(vertices, -1.0F, -1.0F, 2.0F, 2.0F, 0.075F, 0.16F, 0.105F);

    // Large irregular mossy clearings made from isometric ground tiles.
    const float tiles[][4] = {
        {-0.62F, -0.48F, 0.34F, 0.18F}, {-0.24F, -0.36F, 0.32F, 0.17F},
        {0.15F, -0.52F, 0.35F, 0.18F}, {0.55F, -0.34F, 0.34F, 0.18F},
        {-0.55F, 0.02F, 0.36F, 0.19F}, {-0.12F, 0.10F, 0.37F, 0.19F},
        {0.31F, 0.04F, 0.36F, 0.19F}, {0.68F, 0.18F, 0.30F, 0.16F},
        {-0.72F, 0.48F, 0.31F, 0.16F}, {-0.30F, 0.53F, 0.34F, 0.18F},
        {0.12F, 0.49F, 0.34F, 0.18F}, {0.53F, 0.56F, 0.34F, 0.18F}
    };
    for (const auto& t : tiles) Diamond(vertices, t[0], t[1], t[2], t[3], 0.12F, 0.235F, 0.13F);

    // A winding pale dirt path across the clearing.
    Diamond(vertices, -0.42F, -0.30F, 0.22F, 0.075F, 0.34F, 0.27F, 0.16F);
    Diamond(vertices, -0.12F, -0.20F, 0.22F, 0.075F, 0.39F, 0.31F, 0.19F);
    Diamond(vertices, 0.18F, -0.27F, 0.22F, 0.075F, 0.34F, 0.27F, 0.16F);
    Diamond(vertices, 0.48F, -0.17F, 0.22F, 0.075F, 0.39F, 0.31F, 0.19F);

    // Trees are placed at different depths; their lower trunks remain visible.
    Tree(vertices, -0.78F, -0.12F, 0.82F);
    Tree(vertices, -0.48F, 0.31F, 0.92F);
    Tree(vertices, -0.12F, 0.38F, 0.72F);
    Tree(vertices, 0.25F, 0.34F, 0.90F);
    Tree(vertices, 0.62F, 0.39F, 0.82F);
    Tree(vertices, 0.88F, 0.02F, 0.78F);
    Tree(vertices, -0.88F, 0.66F, 0.72F);
    Tree(vertices, -0.48F, 0.72F, 0.66F);
    Tree(vertices, -0.03F, 0.72F, 0.70F);
    Tree(vertices, 0.40F, 0.76F, 0.68F);
    Tree(vertices, 0.82F, 0.70F, 0.72F);

    // Small grass accents.
    for (int i = 0; i < 18; ++i) {
        const float x = -0.88F + static_cast<float>((i * 37) % 170) / 100.0F;
        const float y = -0.72F + static_cast<float>((i * 23) % 125) / 100.0F;
        Triangle(vertices, x - 0.012F, y, x + 0.012F, y, x, y + 0.045F,
                 0.24F, 0.43F, 0.18F, 1.0F);
    }


    // Forest settlement details, drawn as independent animated layers.
    // Blue stream and waterfall: moving highlights use the vertex sway channel.
    Diamond(vertices, 0.73F, -0.62F, 0.36F, 0.13F, 0.035F, 0.20F, 0.27F);
    Diamond(vertices, 0.78F, -0.67F, 0.29F, 0.075F, 0.055F, 0.34F, 0.42F);
    for (int i = 0; i < 7; ++i) {
        const float x = 0.54F + static_cast<float>(i) * 0.065F;
        Triangle(vertices, x, -0.59F, x + 0.045F, -0.61F, x + 0.025F, -0.65F,
                 0.30F, 0.66F, 0.72F, 1.0F);
    }
    // A small waterfall and bright falling water ribbons.
    Quad(vertices, 0.77F, 0.48F, 0.19F, 0.30F, 0.10F, 0.31F, 0.38F);
    for (int i = 0; i < 5; ++i) {
        const float x = 0.79F + static_cast<float>(i) * 0.035F;
        Quad(vertices, x, 0.43F, 0.012F, 0.32F, 0.34F, 0.70F, 0.76F);
        Triangle(vertices, x - 0.006F, 0.43F, x + 0.018F, 0.43F,
                 x + 0.006F, 0.39F, 0.48F, 0.82F, 0.82F, 1.0F);
    }

    // Wooden footbridge over the stream.
    Quad(vertices, 0.60F, -0.12F, 0.34F, 0.055F, 0.25F, 0.13F, 0.065F);
    Quad(vertices, 0.60F, -0.055F, 0.34F, 0.018F, 0.49F, 0.29F, 0.12F);
    for (int i = 0; i < 8; ++i) {
        const float x = 0.61F + static_cast<float>(i) * 0.043F;
        Quad(vertices, x, -0.125F, 0.018F, 0.060F, 0.58F, 0.36F, 0.16F);
    }

    // Cabin, roof, glowing windows and lantern.
    Quad(vertices, -0.91F, -0.02F, 0.25F, 0.23F, 0.25F, 0.16F, 0.10F);
    Triangle(vertices, -0.96F, 0.21F, -0.79F, 0.40F, -0.65F, 0.21F,
             0.16F, 0.075F, 0.045F);
    Triangle(vertices, -0.96F, 0.21F, -0.79F, 0.40F, -0.83F, 0.19F,
             0.32F, 0.13F, 0.07F);
    Quad(vertices, -0.86F, 0.055F, 0.055F, 0.105F, 0.95F, 0.49F, 0.12F);
    Quad(vertices, -0.70F, 0.06F, 0.020F, 0.035F, 1.0F, 0.72F, 0.24F);

    // Portal: stone plinth, blue rune and animated magical core.
    Diamond(vertices, 0.48F, 0.35F, 0.19F, 0.085F, 0.24F, 0.25F, 0.23F);
    Diamond(vertices, 0.48F, 0.36F, 0.125F, 0.055F, 0.08F, 0.42F, 0.55F);
    Triangle(vertices, 0.48F, 0.43F, 0.52F, 0.35F, 0.48F, 0.27F,
             0.25F, 0.80F, 1.0F, 1.0F);
    Triangle(vertices, 0.48F, 0.43F, 0.44F, 0.35F, 0.48F, 0.27F,
             0.10F, 0.45F, 0.95F, 1.0F);

    // Campfire: layered flames wobble independently from the ground.
    Diamond(vertices, -0.43F, -0.47F, 0.105F, 0.045F, 0.18F, 0.12F, 0.075F);
    Triangle(vertices, -0.49F, -0.43F, -0.42F, -0.43F, -0.455F, -0.27F,
             1.0F, 0.30F, 0.035F, 1.0F);
    Triangle(vertices, -0.45F, -0.43F, -0.38F, -0.43F, -0.415F, -0.31F,
             1.0F, 0.62F, 0.08F, 1.0F);
    Triangle(vertices, -0.455F, -0.42F, -0.405F, -0.42F, -0.43F, -0.34F,
             1.0F, 0.88F, 0.32F, 1.0F);
    // Warm sparks rising from the fire.
    for (int i = 0; i < 6; ++i) {
        const float x = -0.47F + static_cast<float>(i) * 0.018F;
        const float y = -0.25F + static_cast<float>(i % 3) * 0.035F;
        Triangle(vertices, x, y, x + 0.009F, y, x + 0.004F, y + 0.018F,
                 1.0F, 0.72F, 0.20F, 1.0F);
    }

    // Mossy rocks, flowers and extra grass tufts to break up empty ground.
    const float rocks[][3] = {
        {-0.68F, -0.63F, 0.045F}, {-0.12F, -0.58F, 0.035F},
        {0.24F, -0.69F, 0.050F}, {0.57F, 0.06F, 0.040F},
        {-0.30F, 0.03F, 0.032F}, {0.88F, -0.38F, 0.040F}
    };
    for (const auto& rock : rocks) {
        Diamond(vertices, rock[0], rock[1], rock[2], rock[2] * 0.55F,
                0.28F, 0.31F, 0.25F);
        Triangle(vertices, rock[0] - rock[2] * 0.5F, rock[1],
                 rock[0], rock[1] + rock[2] * 0.45F,
                 rock[0] + rock[2] * 0.5F, rock[1],
                 0.43F, 0.46F, 0.37F);
    }
    for (int i = 0; i < 24; ++i) {
        const float x = -0.82F + static_cast<float>((i * 29) % 158) / 100.0F;
        const float y = -0.78F + static_cast<float>((i * 17) % 145) / 100.0F;
        const float r = (i % 3 == 0) ? 0.86F : 0.42F;
        const float g = (i % 3 == 0) ? 0.25F : 0.66F;
        Triangle(vertices, x - 0.008F, y, x + 0.008F, y,
                 x, y + 0.020F, r, g, 0.36F);
    }
    // Additional reeds along the stream sway in the breeze.
    for (int i = 0; i < 12; ++i) {
        const float x = 0.58F + static_cast<float>(i) * 0.035F;
        const float y = -0.48F + static_cast<float>(i % 4) * 0.045F;
        Triangle(vertices, x, y, x + 0.010F, y, x - 0.006F, y + 0.060F,
                 0.20F, 0.48F, 0.18F, 1.0F);
    }

    vertexCount_ = static_cast<int>(vertices.size());
    glGenVertexArrays(1, &vertexArray_);
    glGenBuffers(1, &vertexBuffer_);
    glBindVertexArray(vertexArray_);
    glBindBuffer(GL_ARRAY_BUFFER, vertexBuffer_);
    glBufferData(GL_ARRAY_BUFFER, static_cast<GLsizeiptr>(vertices.size() * sizeof(Vertex)),
                 vertices.data(), GL_STATIC_DRAW);
    glEnableVertexAttribArray(0);
    glVertexAttribPointer(0, 2, GL_FLOAT, GL_FALSE, sizeof(Vertex),
                          reinterpret_cast<void*>(0));
    glEnableVertexAttribArray(1);
    glVertexAttribPointer(1, 3, GL_FLOAT, GL_FALSE, sizeof(Vertex),
                          reinterpret_cast<void*>(sizeof(float) * 2));
    glEnableVertexAttribArray(2);
    glVertexAttribPointer(2, 1, GL_FLOAT, GL_FALSE, sizeof(Vertex),
                          reinterpret_cast<void*>(sizeof(float) * 5));
    glBindVertexArray(0);
    return glGetError() == GL_NO_ERROR;
}

void ForestScene::Render(int width, int height, float timeSeconds, float cameraX, float cameraY, float zoom) {
    if (!program_ || !vertexArray_) return;
    glViewport(0, 0, width, height);
    glClearColor(0.055F, 0.105F, 0.07F, 1.0F);
    glClear(GL_COLOR_BUFFER_BIT);
    glUseProgram(program_);
    const GLint timeLocation = glGetUniformLocation(program_, "uTime");
    if (timeLocation >= 0) glUniform1f(timeLocation, timeSeconds);\n    const GLint cameraXLocation = glGetUniformLocation(program_, "uCameraX");\n    const GLint cameraYLocation = glGetUniformLocation(program_, "uCameraY");\n    const GLint zoomLocation = glGetUniformLocation(program_, "uZoom");\n    if (cameraXLocation >= 0) glUniform1f(cameraXLocation, cameraX);\n    if (cameraYLocation >= 0) glUniform1f(cameraYLocation, cameraY);\n    if (zoomLocation >= 0) glUniform1f(zoomLocation, zoom);
    glBindVertexArray(vertexArray_);
    glDrawArrays(GL_TRIANGLES, 0, vertexCount_);
    glBindVertexArray(0);
}

void ForestScene::Shutdown() {
    if (vertexBuffer_) glDeleteBuffers(1, &vertexBuffer_);
    if (vertexArray_) glDeleteVertexArrays(1, &vertexArray_);
    if (program_) glDeleteProgram(program_);
    vertexBuffer_ = vertexArray_ = program_ = 0;
    vertexCount_ = 0;
}
}
