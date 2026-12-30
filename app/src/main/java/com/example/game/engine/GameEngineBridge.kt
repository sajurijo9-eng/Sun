package com.example.game.engine

import com.example.game.model.GameEvent
import com.example.game.model.GameHudSnapshot
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/**
 * Lock-free bridge connecting Compose touch controls & story state to the OpenGL ES render thread.
 */
class GameEngineBridge {
    @Volatile var moveX: Float = 0f
    @Volatile var moveY: Float = 0f
    @Volatile var pendingLookDeltaX: Float = 0f
    @Volatile var pendingLookDeltaY: Float = 0f

    @Volatile var attractMode: Boolean = true
    @Volatile var dialogueFrozen: Boolean = false
    @Volatile var paused: Boolean = false
    @Volatile var cutsceneTargetX: Float? = null
    @Volatile var cutsceneTargetY: Float? = null
    @Volatile var cutsceneTargetZ: Float? = null

    private val jumpRequested = AtomicBoolean(false)
    private val pulseRequested = AtomicBoolean(false)
    private val interactRequested = AtomicBoolean(false)
    private val chapterLoadRequest = AtomicReference<Int?>(null)
    private val portalActivateRequest = AtomicBoolean(false)

    var onHudSnapshot: ((GameHudSnapshot) -> Unit)? = null
    var onGameEvent: ((GameEvent, String) -> Unit)? = null

    fun requestJump() {
        jumpRequested.set(true)
    }

    fun requestPulse() {
        pulseRequested.set(true)
    }

    fun requestInteract() {
        interactRequested.set(true)
    }

    fun requestLoadChapter(chapter: Int) {
        chapterLoadRequest.set(chapter)
    }

    fun requestActivatePortal() {
        portalActivateRequest.set(true)
    }

    fun addLookDelta(dx: Float, dy: Float) {
        pendingLookDeltaX += dx
        pendingLookDeltaY += dy
    }

    fun consumeJump(): Boolean = jumpRequested.getAndSet(false)
    fun consumePulse(): Boolean = pulseRequested.getAndSet(false)
    fun consumeInteract(): Boolean = interactRequested.getAndSet(false)
    fun consumeChapterLoad(): Int? = chapterLoadRequest.getAndSet(null)
    fun consumePortalActivate(): Boolean = portalActivateRequest.getAndSet(false)

    fun consumeLookDelta(): Pair<Float, Float> {
        val dx = pendingLookDeltaX
        val dy = pendingLookDeltaY
        pendingLookDeltaX = 0f
        pendingLookDeltaY = 0f
        return dx to dy
    }
}
