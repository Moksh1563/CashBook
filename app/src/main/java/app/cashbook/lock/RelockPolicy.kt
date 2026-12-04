package app.cashbook.lock

/** When the app lock asks again after the user leaves the app. */
object RelockPolicy {
    /** Quick switches (like the voice mic or a phone call glance) don't re-lock. */
    const val RELOCK_AFTER_MS = 30_000L

    fun shouldRelock(backgroundedAtMs: Long?, nowMs: Long): Boolean =
        backgroundedAtMs != null && nowMs - backgroundedAtMs >= RELOCK_AFTER_MS
}
