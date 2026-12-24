package de.elmouddene.umrah.core

/**
 * Entscheidet, ob die App gesperrt ist. Die Zeit kommt von einer Uhr, die nicht verstellt werden kann (elapsedRealtime).
 * Ein gezeigtes Dokument laesst sich kurz nach dem Oeffnen einfach schliessen. Danach haelt vielleicht jemand Fremdes das Handy:
 * Dann geht Verlassen nur mit erneutem Entsperren.
 */
class LockGate(private val graceMillis: Long = 60_000) {
    enum class State { LOCKED, OPEN, SHOWING }

    var state = State.LOCKED
        private set
    private var hiddenAt: Long? = null
    private var shownAt = 0L

    fun unlocked() { state = State.OPEN; hiddenAt = null }
    fun lock() { state = State.LOCKED; hiddenAt = null }
    fun startShowing(now: Long) { check(state == State.OPEN); state = State.SHOWING; shownAt = now }

    /** Schliesst das gezeigte Dokument. Liefert false, wenn es dafuer schon zu lange offen ist. */
    fun stopShowing(now: Long): Boolean {
        if (state != State.SHOWING || now - shownAt >= graceMillis) return false
        unlocked()
        return true
    }

    fun appHidden(now: Long) { if (hiddenAt == null) hiddenAt = now }

    fun appVisible(now: Long) {
        val since = hiddenAt ?: return
        hiddenAt = null
        // Zeigen bleibt beim gezeigten Dokument: Nach der Frist gibt es von dort ohnehin keinen Weg in die App.
        if (state == State.OPEN && now - since >= graceMillis) state = State.LOCKED
    }
}
