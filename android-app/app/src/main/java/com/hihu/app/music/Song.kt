package com.hihu.app.music

data class Song(
    val id: String,
    val title: String,
    val artist: String,
    val thumbnail: String,
    val duration: String = "",
    val streamUrl: String? = null
)
