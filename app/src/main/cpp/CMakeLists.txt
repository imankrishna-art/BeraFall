cmake_minimum_required(VERSION 3.22.1)
project(berafall_native LANGUAGES C CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

option(BERAFALL_ENABLE_LLAMA "Build bundled llama.cpp (libllama.so + libmtmd.so)" OFF)

if(BERAFALL_ENABLE_LLAMA AND EXISTS "${CMAKE_CURRENT_SOURCE_DIR}/third_party/llama.cpp/CMakeLists.txt")
    set(LLAMA_BUILD_TESTS OFF CACHE BOOL "" FORCE)
    set(LLAMA_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
    set(LLAMA_BUILD_SERVER OFF CACHE BOOL "" FORCE)
    set(LLAMA_BUILD_APP OFF CACHE BOOL "" FORCE)
    set(LLAMA_BUILD_TOOLS OFF CACHE BOOL "" FORCE)
    set(LLAMA_BUILD_COMMON OFF CACHE BOOL "" FORCE)
    set(LLAMA_BUILD_MTMD ON CACHE BOOL "" FORCE)
    set(LLAMA_CURL OFF CACHE BOOL "" FORCE)
    set(LLAMA_SUBPROCESS OFF CACHE BOOL "" FORCE)
    set(MTMD_VIDEO OFF CACHE BOOL "" FORCE)
    set(GGML_OPENMP OFF CACHE BOOL "" FORCE)
    set(BUILD_SHARED_LIBS ON CACHE BOOL "" FORCE)
    add_subdirectory(third_party/llama.cpp)
endif()

add_library(berafall_llama SHARED
    berafall_llama_jni.cpp
)

find_library(log-lib log)
target_link_libraries(berafall_llama ${log-lib})

if(BERAFALL_ENABLE_LLAMA AND TARGET llama)
    target_compile_definitions(berafall_llama PRIVATE BERAFALL_HAS_LLAMA=1)
    target_compile_options(berafall_llama PRIVATE -Wno-deprecated-declarations)
    target_include_directories(berafall_llama PRIVATE
        ${CMAKE_CURRENT_SOURCE_DIR}/third_party/llama.cpp/include
        ${CMAKE_CURRENT_SOURCE_DIR}/third_party/llama.cpp/ggml/include
        ${CMAKE_CURRENT_SOURCE_DIR}/third_party/llama.cpp/tools/mtmd
    )
    target_link_libraries(berafall_llama llama)
    if(TARGET mtmd)
        target_compile_definitions(berafall_llama PRIVATE BERAFALL_HAS_MTMD=1)
        target_link_libraries(berafall_llama mtmd)
    endif()
endif()
