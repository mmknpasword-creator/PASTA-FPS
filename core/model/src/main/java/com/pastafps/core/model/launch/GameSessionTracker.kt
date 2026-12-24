package com.pastafps.core.model.launch

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Holds the game PASTA FPS most recently started. Architecture hook for the future Game Turbo
 * overlay, which will observe this flow.
 *
 * PASTA FPS cannot tell when the game closes without usage-access permission, which is not
 * requested in this phase. A session therefore means "launch requested", not "game running".
 * The state is in memory and is lost when the process ends.
 */
interface GameSessionTracker {
    val activeSession: StateFlow<GameSession?>
    fun start(session: GameSession)
    fun clear()
}

class InMemoryGameSessionTracker : GameSessionTracker {
    private val state = MutableStateFlow<GameSession?>(null)

    override val activeSession: StateFlow<GameSession?> = state.asStateFlow()

    override fun start(session: GameSession) {
        state.value = session
    }

    override fun clear() {
        state.value = null
    }
}
