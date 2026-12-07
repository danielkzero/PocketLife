package com.danikzero.pocketlife.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class PetNameGeneratorTest {
    @Test fun generatesSimpleCompoundHybridAndTripleNames() {
        assertEquals("Lulu", PetNameGenerator.generate(SequenceRandomSource(0, 1, 4, 11)))
        assertEquals("Lulupilo", PetNameGenerator.generate(SequenceRandomSource(0, 4, 3, 49)))
        assertEquals("Lulo", PetNameGenerator.generate(SequenceRandomSource(0, 4, 3, 69)))
        assertEquals("Lupimi", PetNameGenerator.generate(SequenceRandomSource(0, 4, 5, 94)))
    }

    @Test fun alwaysReturnsCapitalizedNameFromTheConfiguredPatterns() {
        val result = PetNameGenerator.generate(SequenceRandomSource(0, 4, 5, 94))
        assertEquals("Lupimi", result)
        assertEquals(result.first().uppercase(), result.first().toString())
    }

    private class SequenceRandomSource(private vararg val values: Int) : RandomSource {
        private var index = 0
        override fun nextInt(until: Int): Int {
            val value = values[index++]
            require(value in 0 until until)
            return value
        }
    }
}
