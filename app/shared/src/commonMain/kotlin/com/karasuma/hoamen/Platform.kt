package com.karasuma.hoamen

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform