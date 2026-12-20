package io.github.eslamasabry.opencode_mobile

import io.github.eslamasabry.oc.core.common.RootEnvPhrases

/**
 * Lite decision 6/9 (full-root Linux environment behind an explicit gate).
 *
 * Locked by default: nothing in this file calls `su` until the person activates the gate,
 * either by sending the phrase in [RootEnvPhrases] in the conversation or by pressing the
 * root chip in the composer. Activation is in-memory only and expires after [TTL_MS]; the
 * runtime also locks it on stop. There is deliberately no persisted "always on" state: a
 * process restart starts locked again.
 *
 * The gate itself is pure logic (monotonic clock injected) so JVM tests can prove the
 * locked-by-default, expiry, and lock rules without a device. [RootChrootCommand] only
 * builds argv; running it still needs KernelSU (or another `su`) granting this app root on
 * the phone itself.
 */
internal enum class RootActivationSource {
    PHRASE,
    BUTTON,
}

internal data class RootEnvEvent(
    val atEpochMs: Long,
    val action: String,
    val source: String,
    val detail: String,
)

internal object RootEnvGate {
    const val TTL_MS: Long = 15 * 60 * 1000L

    private const val NANOS_PER_MS: Long = 1_000_000L
    private const val AUDIT_DETAIL_MAX_CHARS: Int = 240
    private const val MAX_AUDIT_EVENTS: Int = 100

    @Volatile private var unlockedUntilMonoMs: Long = 0L

    @Volatile private var activeSource: RootActivationSource? = null

    private val lock = Any()
    private val eventLog = ArrayDeque<RootEnvEvent>()

    fun activate(
        source: RootActivationSource,
        nowMonoMs: Long? = null,
        atEpochMs: Long = System.currentTimeMillis(),
    ): Boolean {
        val now = nowMonoMs ?: (System.nanoTime() / NANOS_PER_MS)
        synchronized(lock) {
            unlockedUntilMonoMs = now + TTL_MS
            activeSource = source
            recordLocked(RootEnvEvent(atEpochMs, "ACTIVATE", source.name, ""))
        }
        return true
    }

    /** Activates only when [text] carries the whole activation phrase. */
    fun activateFromPhrase(
        text: String,
        nowMonoMs: Long? = null,
        atEpochMs: Long = System.currentTimeMillis(),
    ): Boolean =
        if (RootEnvPhrases.matches(text)) activate(RootActivationSource.PHRASE, nowMonoMs, atEpochMs)
        else false

    fun isUnlocked(nowMonoMs: Long? = null): Boolean {
        val now = nowMonoMs ?: (System.nanoTime() / NANOS_PER_MS)
        return synchronized(lock) {
            val until = unlockedUntilMonoMs
            when {
                until == 0L -> false
                now < until -> true
                else -> {
                    // Expired: fall back to locked and say so in the audit trail.
                    unlockedUntilMonoMs = 0L
                    activeSource = null
                    recordLocked(RootEnvEvent(System.currentTimeMillis(), "EXPIRE", "", ""))
                    false
                }
            }
        }
    }

    fun remainingMs(nowMonoMs: Long? = null): Long {
        val now = nowMonoMs ?: (System.nanoTime() / NANOS_PER_MS)
        synchronized(lock) {
            val until = unlockedUntilMonoMs
            if (until == 0L || now >= until) return 0L
            return until - now
        }
    }

    fun source(): RootActivationSource? = if (isUnlocked()) activeSource else null

    fun lock(reason: String = "manual", atEpochMs: Long = System.currentTimeMillis()) {
        synchronized(lock) {
            if (unlockedUntilMonoMs == 0L) return
            unlockedUntilMonoMs = 0L
            val was = activeSource
            activeSource = null
            recordLocked(RootEnvEvent(atEpochMs, "LOCK", was?.name.orEmpty(), reason))
        }
    }

    /** Notes a use (already previewed by the caller) in the in-memory trail. */
    fun record(action: String, detail: String, atEpochMs: Long = System.currentTimeMillis()) {
        synchronized(lock) { recordLocked(RootEnvEvent(atEpochMs, action, activeSource?.name.orEmpty(), detail)) }
    }

    fun events(): List<RootEnvEvent> = synchronized(lock) { eventLog.toList() }

    private fun recordLocked(event: RootEnvEvent) {
        eventLog.addLast(event.copy(detail = event.detail.replace('\n', ' ').take(AUDIT_DETAIL_MAX_CHARS)))
        while (eventLog.size > MAX_AUDIT_EVENTS) eventLog.removeFirst()
    }

    internal fun resetForTests() {
        synchronized(lock) {
            unlockedUntilMonoMs = 0L
            activeSource = null
            eventLog.clear()
        }
    }
}

/**
 * Builds the argv for one command inside the Ubuntu rootfs as real root:
 * `su -c 'mount --bind ...; exec chroot <rootfs> /bin/sh -c "cd <cwd> && exec \"$@\"" …'`.
 *
 * Bind mounts are best-effort (`|| true`): on a phone where the mount namespace or KernelSU
 * policy refuses one, chroot still runs; the missing bind then fails inside the guest the
 * ordinary way instead of failing the launch opaquely. Every argument is single-quoted for
 * the outer `su` shell, so a script may contain quotes, spaces, and newlines safely.
 */
internal object RootChrootCommand {
    fun shellQuote(value: String): String = "'" + value.replace("'", "'\\''") + "'"

    fun build(
        rootfs: String,
        guestCwd: String,
        program: List<String>,
        extraBinds: List<Pair<String, String>> = emptyList(),
        suPath: String = "su",
    ): List<String> {
        require(program.isNotEmpty()) { "Root command program is empty" }
        val mounts = mutableListOf<String>()
        for ((host, guest) in listOf("/dev" to "/dev", "/proc" to "/proc", "/sys" to "/sys") + extraBinds) {
            mounts += "mount --bind ${shellQuote(host)} ${shellQuote(rootfs.trimEnd('/') + guest)} 2>/dev/null || true"
        }
        val inner = "cd ${shellQuote(guestCwd)} && exec \"\$@\""
        val chrootArgs =
            "/bin/sh -c ${shellQuote(inner)} oc-root-env ${program.joinToString(" ") { shellQuote(it) }}"
        val outer = mounts.joinToString("; ") + "; exec chroot ${shellQuote(rootfs)} $chrootArgs"
        return listOf(suPath, "-c", outer)
    }

    /** One-line, length-capped rendering of [command] for the audit log and previews. */
    fun preview(command: List<String>, maxChars: Int = 240): String {
        val joined = command.joinToString(" ").replace('\n', ' ').replace('\r', ' ')
        return if (joined.length <= maxChars) joined else joined.take(maxChars) + "..."
    }
}
