package com.luminalabs.datestamp.data

import org.junit.Assert.assertEquals
import org.junit.Test

class SelectionTest {

    @Test fun addsInOrderAndSkipsDuplicates() {
        val out = Selection.add(listOf("a", "b"), listOf("b", "c", "c", "d"))
        assertEquals(listOf("a", "b", "c", "d"), out.selection)
        assertEquals(2, out.added)
        assertEquals(2, out.duplicates)
        assertEquals(0, out.overLimit)
    }

    @Test fun capsAtTheLimit() {
        val out = Selection.add(listOf("a"), listOf("b", "c", "d"), max = 3)
        assertEquals(listOf("a", "b", "c"), out.selection)
        assertEquals(2, out.added)
        assertEquals(1, out.overLimit)
    }

    @Test fun hundredIsTheDefaultLimit() {
        val out = Selection.add(emptyList(), (1..130).map { "p$it" })
        assertEquals(100, out.selection.size)
        assertEquals(30, out.overLimit)
    }

    @Test fun remaining() {
        assertEquals(100, Selection.remaining(0))
        assertEquals(1, Selection.remaining(99))
        assertEquals(0, Selection.remaining(100))
        assertEquals(0, Selection.remaining(120))
    }
}
