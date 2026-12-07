package com.danikzero.pocketlife.engine

object PetNameGenerator {
    private val names = listOf(
        "lulu", "pulu", "lolo", "lila", "pilo",
        "mimi", "momo", "nini", "nunu", "kiko",
        "kuki", "toto", "tuti", "bubu", "bibi",
        "popo", "fifi", "zuzu", "dudu", "pipi",
    )

    fun generate(random: RandomSource = SystemRandomSource): String {
        val a = names[random.nextInt(names.size)]
        val b = names[random.nextInt(names.size)]
        val c = names[random.nextInt(names.size)]

        val name = when (random.nextInt(100) + 1) {
            in 1..25 -> a
            in 26..55 -> a + b
            in 56..90 -> a.take(2) + b.takeLast(2)
            else -> a.take(2) + b.take(2) + c.takeLast(2)
        }

        return name.replaceFirstChar { it.uppercase() }
    }
}
