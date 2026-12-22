package com.example.editz.engine

/**
 * Pure-Kotlin immutable-snapshot undo/redo history stack.
 * Retains up to [maxSteps] transitions (default 30, exceeding the 20-step minimum).
 */
class UndoRedoStack<T>(
    initialState: T,
    val maxSteps: Int = DEFAULT_MAX_STEPS
) {
    init {
        require(maxSteps >= 20) { "maxSteps must be at least 20 (was $maxSteps)" }
    }

    private val history = ArrayDeque<T>().apply { addLast(initialState) }
    private var cursor = 0

    val current: T
        get() = history[cursor]

    val canUndo: Boolean
        get() = cursor > 0

    val canRedo: Boolean
        get() = cursor < history.lastIndex

    val undoCount: Int
        get() = cursor

    val redoCount: Int
        get() = history.lastIndex - cursor

    val totalStates: Int
        get() = history.size

    fun push(newState: T): T {
        if (newState == current) return current
        while (history.lastIndex > cursor) {
            history.removeLast()
        }
        history.addLast(newState)
        cursor = history.lastIndex
        // Keep at most (maxSteps + 1) states so at least maxSteps undo transitions remain available
        while (history.size > maxSteps + 1) {
            history.removeFirst()
            cursor = (cursor - 1).coerceAtLeast(0)
        }
        return current
    }

    fun undo(): T? {
        if (!canUndo) return null
        cursor -= 1
        return current
    }

    fun redo(): T? {
        if (!canRedo) return null
        cursor += 1
        return current
    }

    fun reset(state: T) {
        history.clear()
        history.addLast(state)
        cursor = 0
    }

    companion object {
        const val DEFAULT_MAX_STEPS = 30
    }
}
