package com.esnupi.vergelauncher.gesture

enum class WheelPhase {
    /** Strip hidden, nothing to do. */
    Idle,

    /** Finger is down and the strip is open (or opening). */
    Active,

    /** Finger is up, dismissed, or the app launched; the strip is animating out. */
    Collapsing,
}

/** Immutable snapshot the UI renders from. Distances are dp along the list axis. */
data class WheelState(
    val phase: WheelPhase = WheelPhase.Idle,
    /** Eased strip visibility, 0 (hidden) to 1 (fully open). */
    val reveal: Float = 0f,
    /** Visible list position. Item `i` sits on the target line when this equals `i * pitch`. */
    val scrollDp: Float = 0f,
    /** Position the list is heading for. */
    val targetScrollDp: Float = 0f,
    /** Item currently nearest the target line. */
    val activeIndex: Int = 0,
    /** Ring fill, 0 (not filling) to 1 (launch). */
    val ringProgress: Float = 0f,
)

/** One-shot events the UI must act on. Collected with [WheelGestureController.drainEffects]. */
sealed interface WheelEffect {
    /** The active target app changed; play one light haptic tick. */
    object HapticTick : WheelEffect

    /** The ring completed; launch the app at [index] in the list. */
    data class Launch(val index: Int) : WheelEffect
}
