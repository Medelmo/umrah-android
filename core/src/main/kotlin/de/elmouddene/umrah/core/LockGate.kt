package de.elmouddene.umrah.core

/**
 * Entscheidet, ob die App gesperrt ist. Die Zeit kommt von einer Uhr, die nicht verstellt werden kann (elapsedRealtime).
 * Im Zeigen-Modus haelt jemand Fremdes das Handy: Verlassen geht nur mit erneutem Entsperren.
 */
class LockGate(private val graceMillis: Long = 60_000) {
    enum class State { LOCKED, OPEN, SHOWING }

    var state = State.LOCKED
        private set
    private var hiddenAt: Long? = null

    fun unlocked() { state = State.OPEN; hiddenAt = null }
    fun lock() { state = State.LOCKED; hiddenAt = null }
    fun startShowing() { check(state == State.OPEN); state = State.SHOWING }

    fun appHidden(now: Long) { if (hiddenAt == null) hiddenAt = now }

    fun appVisible(now: Long) {
        val since = hiddenAt ?: return
        hiddenAt = null
        // Zeigen bleibt beim gezeigten Dokument: Es gibt von dort ohnehin keinen Weg in die App.
        if (state == State.OPEN && now - since >= graceMillis) state = State.LOCKED
    }
}
