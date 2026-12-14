#include "render/GlApi.hpp"
#include <SDL3/SDL.h>

#if !defined(ASHEN_PLATFORM_ANDROID)
namespace ashen::gl {
PFNGLCREATESHADERPROC CreateShader = nullptr;
PFNGLSHADERSOURCEPROC ShaderSource = nullptr;
PFNGLCOMPILESHADERPROC CompileShader = nullptr;
PFNGLGETSHADERIVPROC GetShaderiv = nullptr;
PFNGLDELETESHADERPROC DeleteShader = nullptr;
PFNGLCREATEPROGRAMPROC CreateProgram = nullptr;
PFNGLATTACHSHADERPROC AttachShader = nullptr;
PFNGLLINKPROGRAMPROC LinkProgram = nullptr;
PFNGLGETPROGRAMIVPROC GetProgramiv = nullptr;
PFNGLGENVERTEXARRAYSPROC GenVertexArrays = nullptr;
PFNGLGENBUFFERSPROC GenBuffers = nullptr;
PFNGLBINDVERTEXARRAYPROC BindVertexArray = nullptr;
PFNGLBINDBUFFERPROC BindBuffer = nullptr;
PFNGLBUFFERDATAPROC BufferData = nullptr;
PFNGLENABLEVERTEXATTRIBARRAYPROC EnableVertexAttribArray = nullptr;
PFNGLVERTEXATTRIBPOINTERPROC VertexAttribPointer = nullptr;
PFNGLUSEPROGRAMPROC UseProgram = nullptr;
PFNGLGETUNIFORMLOCATIONPROC GetUniformLocation = nullptr;
PFNGLUNIFORM1FPROC Uniform1f = nullptr;
PFNGLUNIFORM1IPROC Uniform1i = nullptr;
PFNGLBUFFERSUBDATAPROC BufferSubData = nullptr;
PFNGLDELETEBUFFERSPROC DeleteBuffers = nullptr;
PFNGLDELETEVERTEXARRAYSPROC DeleteVertexArrays = nullptr;
PFNGLDELETEPROGRAMPROC DeleteProgram = nullptr;

bool LoadFunctions() {
#define ASHEN_LOAD_GL(name) name = reinterpret_cast<decltype(name)>(SDL_GL_GetProcAddress("gl" #name)); if (!name) return false
    ASHEN_LOAD_GL(CreateShader);
    ASHEN_LOAD_GL(ShaderSource);
    ASHEN_LOAD_GL(CompileShader);
    ASHEN_LOAD_GL(GetShaderiv);
    ASHEN_LOAD_GL(DeleteShader);
    ASHEN_LOAD_GL(CreateProgram);
    ASHEN_LOAD_GL(AttachShader);
    ASHEN_LOAD_GL(LinkProgram);
    ASHEN_LOAD_GL(GetProgramiv);
    ASHEN_LOAD_GL(GenVertexArrays);
    ASHEN_LOAD_GL(GenBuffers);
    ASHEN_LOAD_GL(BindVertexArray);
    ASHEN_LOAD_GL(BindBuffer);
    ASHEN_LOAD_GL(BufferData);
    ASHEN_LOAD_GL(EnableVertexAttribArray);
    ASHEN_LOAD_GL(VertexAttribPointer);
    ASHEN_LOAD_GL(UseProgram);
    ASHEN_LOAD_GL(GetUniformLocation);
    ASHEN_LOAD_GL(Uniform1f);
    ASHEN_LOAD_GL(Uniform1i);
    ASHEN_LOAD_GL(BufferSubData);
    ASHEN_LOAD_GL(DeleteBuffers);
    ASHEN_LOAD_GL(DeleteVertexArrays);
    ASHEN_LOAD_GL(DeleteProgram);
#undef ASHEN_LOAD_GL
    return true;
}
}
#endif
