package com.example.wattnext

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform