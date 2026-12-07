package com.danikzero.pocketlife.engine

fun interface GameClock {
    fun nowMillis(): Long
}

object SystemGameClock : GameClock {
    override fun nowMillis(): Long = System.currentTimeMillis()
}
