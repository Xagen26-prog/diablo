#pragma once

#if !defined(ASHEN_PLATFORM_ANDROID)
#include <SDL3/SDL_opengl.h>
#include <SDL3/SDL_opengl_glext.h>

namespace ashen::gl {
extern PFNGLCREATESHADERPROC CreateShader;
extern PFNGLSHADERSOURCEPROC ShaderSource;
extern PFNGLCOMPILESHADERPROC CompileShader;
extern PFNGLGETSHADERIVPROC GetShaderiv;
extern PFNGLDELETESHADERPROC DeleteShader;
extern PFNGLCREATEPROGRAMPROC CreateProgram;
extern PFNGLATTACHSHADERPROC AttachShader;
extern PFNGLLINKPROGRAMPROC LinkProgram;
extern PFNGLGETPROGRAMIVPROC GetProgramiv;
extern PFNGLGENVERTEXARRAYSPROC GenVertexArrays;
extern PFNGLGENBUFFERSPROC GenBuffers;
extern PFNGLBINDVERTEXARRAYPROC BindVertexArray;
extern PFNGLBINDBUFFERPROC BindBuffer;
extern PFNGLBUFFERDATAPROC BufferData;
extern PFNGLENABLEVERTEXATTRIBARRAYPROC EnableVertexAttribArray;
extern PFNGLVERTEXATTRIBPOINTERPROC VertexAttribPointer;
extern PFNGLUSEPROGRAMPROC UseProgram;
extern PFNGLGETUNIFORMLOCATIONPROC GetUniformLocation;
extern PFNGLUNIFORM1FPROC Uniform1f;
extern PFNGLUNIFORM1IPROC Uniform1i;
extern PFNGLBUFFERSUBDATAPROC BufferSubData;
extern PFNGLDELETEBUFFERSPROC DeleteBuffers;
extern PFNGLDELETEVERTEXARRAYSPROC DeleteVertexArrays;
extern PFNGLDELETEPROGRAMPROC DeleteProgram;

bool LoadFunctions();
}

#define glCreateShader ::ashen::gl::CreateShader
#define glShaderSource ::ashen::gl::ShaderSource
#define glCompileShader ::ashen::gl::CompileShader
#define glGetShaderiv ::ashen::gl::GetShaderiv
#define glDeleteShader ::ashen::gl::DeleteShader
#define glCreateProgram ::ashen::gl::CreateProgram
#define glAttachShader ::ashen::gl::AttachShader
#define glLinkProgram ::ashen::gl::LinkProgram
#define glGetProgramiv ::ashen::gl::GetProgramiv
#define glGenVertexArrays ::ashen::gl::GenVertexArrays
#define glGenBuffers ::ashen::gl::GenBuffers
#define glBindVertexArray ::ashen::gl::BindVertexArray
#define glBindBuffer ::ashen::gl::BindBuffer
#define glBufferData ::ashen::gl::BufferData
#define glEnableVertexAttribArray ::ashen::gl::EnableVertexAttribArray
#define glVertexAttribPointer ::ashen::gl::VertexAttribPointer
#define glUseProgram ::ashen::gl::UseProgram
#define glGetUniformLocation ::ashen::gl::GetUniformLocation
#define glUniform1f ::ashen::gl::Uniform1f
#define glUniform1i ::ashen::gl::Uniform1i
#define glBufferSubData ::ashen::gl::BufferSubData
#define glDeleteBuffers ::ashen::gl::DeleteBuffers
#define glDeleteVertexArrays ::ashen::gl::DeleteVertexArrays
#define glDeleteProgram ::ashen::gl::DeleteProgram
#else
namespace ashen::gl {
inline bool LoadFunctions() { return true; }
}
#endif
