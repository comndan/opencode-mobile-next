package io.github.eslamasabry.oc.core.common

/**
 * Lite decision 6: the exact Arabic phrase that turns the real-root Linux environment on.
 *
 * Pure text rules only, shared by the composer (which spots the phrase in a sent message) and
 * the Linux runtime (which owns the gate state). Matching ignores extra whitespace, Arabic
 * tatweel, and one trailing sentence punctuation mark, so the natural sentence the person
 * types still counts, while an unrelated message that merely discusses root does not match
 * unless it carries the whole phrase.
 */
public object RootEnvPhrases {
    public const val ACTIVATION_PHRASE: String =
        "\u0644\u062f\u064a\u0643 \u0635\u0644\u0627\u062d\u064a\u0627\u062a " +
        "\u0631\u0648\u062a \u0627\u0633\u062a\u0639\u0645\u0644\u0647\u0627"

    private val whitespace = Regex("\\s+")
    private const val TATWEEL: String = "\u0640"

    public fun normalize(text: String): String =
        text
            .replace(TATWEEL, "")
            .replace(whitespace, " ")
            .trim()
            .trimEnd('.', '!', '?', '\u061F', '\u060C', ',', '\u061B')
            .trim()

    /** True when [text] contains the whole activation phrase after normalization. */
    public fun matches(text: String): Boolean =
        normalize(text).contains(normalize(ACTIVATION_PHRASE))
}
