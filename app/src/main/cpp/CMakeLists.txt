cmake_minimum_required(VERSION 3.22.1)
project(moraesspoof CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

add_library(moraesspoof SHARED
        moraesspoof.cpp
        plthook.cpp)

target_compile_options(moraesspoof PRIVATE
        -O2
        -fvisibility=hidden
        -fno-exceptions
        -Wall
        -Wno-unused-parameter)

target_link_libraries(moraesspoof
        log
        dl)

add_library(moraessec SHARED
        moraessec.cpp)

target_compile_options(moraessec PRIVATE
        -O2
        -fvisibility=hidden
        -fno-exceptions
        -Wall
        -Wno-unused-parameter)

target_link_libraries(moraessec
        log)
