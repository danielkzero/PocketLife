package com.danikzero.pocketlife.engine

import kotlin.random.Random

fun interface RandomSource {
    fun nextInt(until: Int): Int
}

object SystemRandomSource : RandomSource {
    override fun nextInt(until: Int): Int = Random.nextInt(until)
}
