package io.github.eslamasabry.oc.feature.chat.composer.presentation

/**
 * The composer's face of the Lite real-root gate (decisions 6/9): the exact phrase in a sent
 * message or the root chip turns it on; nothing else does. The Android graph binds this to
 * the Linux runtime; builds without built-in Linux simply contribute nobody, and every
 * method here is then a no-op the composer tolerates.
 */
public interface RootEnvActivator {
    /** True when [text] carried the phrase and the gate is now on. */
    public fun activateFromPhrase(text: String): Boolean

    /** The chip's tap: on when off, off when on. Answers the new state. */
    public fun toggleFromButton(): Boolean

    public fun lock()

    public fun isActive(): Boolean

    /** The last audit lines (activate/run/lock) for the composer to show; empty without a runtime. */
    public fun auditTail(): String = ""
}
