package com.example.editz

import com.example.editz.engine.UndoRedoStack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UndoRedoStackTest {

    @Test
    fun initialState_cannotUndoOrRedo() {
        val stack = UndoRedoStack("S0", maxSteps = 25)
        assertEquals("S0", stack.current)
        assertFalse(stack.canUndo)
        assertFalse(stack.canRedo)
        assertEquals(0, stack.undoCount)
        assertEquals(0, stack.redoCount)
        assertNull(stack.undo())
        assertNull(stack.redo())
    }

    @Test
    fun supportsAtLeast20UndoRedoSteps() {
        val stack = UndoRedoStack(0, maxSteps = 30)
        for (i in 1..25) {
            stack.push(i)
        }
        assertEquals(25, stack.current)
        assertEquals(25, stack.undoCount)
        assertTrue(stack.canUndo)

        for (expected in 24 downTo 0) {
            assertEquals(expected, stack.undo())
        }
        assertFalse(stack.canUndo)
        assertEquals(25, stack.redoCount)

        for (expected in 1..25) {
            assertEquals(expected, stack.redo())
        }
        assertFalse(stack.canRedo)
        assertEquals(25, stack.current)
    }

    @Test
    fun pushingPastMaxSteps_evictsOldestStates() {
        val stack = UndoRedoStack(0, maxSteps = 20)
        for (i in 1..25) {
            stack.push(i)
        }
        assertEquals(25, stack.current)
        assertEquals(20, stack.undoCount)

        var stepsUndone = 0
        while (stack.undo() != null) {
            stepsUndone++
        }
        assertEquals(20, stepsUndone)
        assertEquals(5, stack.current)
    }

    @Test
    fun pushingAfterUndo_clearsForwardRedoBranch() {
        val stack = UndoRedoStack("A", maxSteps = 20)
        stack.push("B")
        stack.push("C")
        assertEquals("B", stack.undo())
        assertTrue(stack.canRedo)

        stack.push("D")
        assertEquals("D", stack.current)
        assertFalse(stack.canRedo)
        assertEquals(0, stack.redoCount)
        assertEquals("B", stack.undo())
        assertEquals("A", stack.undo())
    }

    @Test
    fun pushingDuplicateState_isIgnored() {
        val stack = UndoRedoStack("A", maxSteps = 20)
        stack.push("A")
        assertEquals(0, stack.undoCount)
        assertEquals(1, stack.totalStates)
    }

    @Test(expected = IllegalArgumentException::class)
    fun maxStepsBelow20_throws() {
        UndoRedoStack("A", maxSteps = 10)
    }
}
