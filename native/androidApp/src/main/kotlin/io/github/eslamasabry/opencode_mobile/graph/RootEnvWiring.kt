package io.github.eslamasabry.opencode_mobile.graph

import android.app.Application
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import io.github.eslamasabry.oc.core.common.RootEnvPhrases
import io.github.eslamasabry.oc.feature.chat.composer.presentation.RootEnvActivator
import io.github.eslamasabry.opencode_mobile.BuiltinLinux

/**
 * Lite decisions 6/9: binds the composer's root gate to the built-in Linux runtime.
 *
 * The phrase is checked here as well as in the composer, so [activateFromPhrase] stays
 * honest for any other caller. Everything delegates to `BuiltinLinux`, whose gate is
 * locked by default, in-memory only, and audited to `linux/root-env.log`.
 */
@SingleIn(AppScope::class)
@Inject
@ContributesIntoSet(AppScope::class, binding = binding<RootEnvActivator>())
class AndroidRootEnvActivator(private val application: Application) : RootEnvActivator {
    private fun linux(): BuiltinLinux = BuiltinLinux.get(application)

    override fun activateFromPhrase(text: String): Boolean =
        if (RootEnvPhrases.matches(text)) linux().activateRootEnv("PHRASE") else false

    override fun toggleFromButton(): Boolean = linux().toggleRootEnv()

    override fun lock() {
        linux().lockRootEnv("composer")
    }

    override fun isActive(): Boolean = linux().rootEnvActive()

    override fun auditTail(): String = linux().rootEnvAuditTail()
}
