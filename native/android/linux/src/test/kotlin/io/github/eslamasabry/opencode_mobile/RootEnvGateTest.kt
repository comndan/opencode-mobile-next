package io.github.eslamasabry.opencode_mobile

import io.github.eslamasabry.oc.core.common.RootEnvPhrases
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class RootEnvGateTest {
    @Before
    fun reset() {
        RootEnvGate.resetForTests()
    }

    @Test
    fun lockedByDefault() {
        assertFalse(RootEnvGate.isUnlocked(nowMonoMs = 1_000L))
        assertEquals(0L, RootEnvGate.remainingMs(nowMonoMs = 1_000L))
    }

    @Test
    fun phraseMatching() {
        val phrase = RootEnvPhrases.ACTIVATION_PHRASE
        assertTrue(RootEnvPhrases.matches(phrase))
        assertTrue(RootEnvPhrases.matches("  $phrase  "))
        assertTrue(RootEnvPhrases.matches("$phrase."))
        assertTrue(RootEnvPhrases.matches("من فضلك $phrase الآن"))
        assertFalse(RootEnvPhrases.matches("صلاحيات روت"))
        assertFalse(RootEnvPhrases.matches("استعمل الروت"))
        assertFalse(RootEnvPhrases.matches(""))
    }

    @Test
    fun phraseActivatesAndLockCloses() {
        assertTrue(RootEnvGate.activateFromPhrase(RootEnvPhrases.ACTIVATION_PHRASE))
        assertTrue(RootEnvGate.isUnlocked())
        assertEquals(RootActivationSource.PHRASE, RootEnvGate.source())
        RootEnvGate.lock("test", atEpochMs = 42L)
        assertFalse(RootEnvGate.isUnlocked())
        assertTrue(RootEnvGate.events().any { it.action == "ACTIVATE" && it.source == "PHRASE" })
        assertTrue(RootEnvGate.events().any { it.action == "LOCK" && it.detail == "test" })
    }

    @Test
    fun nonPhraseDoesNotActivate() {
        assertFalse(RootEnvGate.activateFromPhrase("شغّل الاختبارات", nowMonoMs = 100L))
        assertFalse(RootEnvGate.isUnlocked(nowMonoMs = 101L))
    }

    @Test
    fun activationExpires() {
        RootEnvGate.activate(RootActivationSource.BUTTON, nowMonoMs = 10_000L)
        val justInside = 10_000L + RootEnvGate.TTL_MS - 1
        assertTrue(RootEnvGate.isUnlocked(nowMonoMs = justInside))
        assertFalse(RootEnvGate.isUnlocked(nowMonoMs = justInside + 1))
        assertTrue(RootEnvGate.events().any { it.action == "EXPIRE" })
    }

    @Test
    fun chrootCommandShape() {
        val command =
            RootChrootCommand.build(
                rootfs = "/data/data/app/files/linux/ubuntu",
                guestCwd = "/root",
                program = listOf("/bin/sh", "-c", "echo 'hi there' && id"),
                extraBinds = listOf("/data/data/app/files/linux/projects" to "/root/projects"),
            )
        assertEquals("su", command[0])
        assertEquals("-c", command[1])
        val script = command[2]
        assertTrue(script.contains("mount --bind '/dev'"))
        assertTrue(script.contains("chroot '/data/data/app/files/linux/ubuntu'"))
        assertTrue(script.contains("'/data/data/app/files/linux/ubuntu/root/projects'"))
        assertTrue(script.contains(RootChrootCommand.shellQuote("cd '/root' && exec \"\$@\"")))
        // The guest script survives quoting intact, quotes and spaces included.
        assertTrue(script.contains(RootChrootCommand.shellQuote("echo 'hi there' && id")))
        assertTrue(RootChrootCommand.preview(command).startsWith("su -c"))
    }

    @Test
    fun shellQuoteEscapesSingleQuotes() {
        assertEquals("'a'\\''b'", RootChrootCommand.shellQuote("a'b"))
        assertEquals("''", RootChrootCommand.shellQuote(""))
    }
}
