package io.github.eslamasabry.oc.ui.words

/**
 * Lite decision 6 labels for the gated root-environment chip, hand-written instead of
 * generated `Res.string` accessors: runs 50678978116 and 50682159676 compiled desktop
 * with `Res.string.rootEnvOn/Off/Toggle` but Android `compileAndroidMain` and the APK
 * job could not resolve them, although every locale XML is well-formed. The caller
 * passes the resolved app locale tag (`LocalKitLocaleTag` in the composer), so the
 * words follow the app's language selection. Values mirror `strings_root_env.xml`
 * in all 11 locales exactly; English is the fallback, as in the catalogue.
 */
public object RootEnvWords {
    public fun toggle(languageTag: String): String =
        when (language(languageTag)) {
            "ar" -> "بيئة الروت"
            "es" -> "Entorno root"
            "fr" -> "Environnement root"
            "id", "in" -> "Lingkungan root"
            "it" -> "Ambiente root"
            "ja" -> "ルート環境"
            "pt" -> "Ambiente root"
            "ru" -> "Среда root"
            "vi" -> "Môi trường root"
            "zh" -> "Root 环境"
            else -> "Root environment"
        }

    public fun on(languageTag: String): String =
        when (language(languageTag)) {
            "ar" -> "الروت مفعّل"
            "es" -> "Root activado"
            "fr" -> "Root activé"
            "id", "in" -> "Root aktif"
            "it" -> "Root attivo"
            "ja" -> "ルート有効"
            "pt" -> "Root ativo"
            "ru" -> "Root включён"
            "vi" -> "Root bật"
            "zh" -> "Root 已开启"
            else -> "Root on"
        }

    public fun off(languageTag: String): String =
        when (language(languageTag)) {
            "ar" -> "الروت متوقف"
            "es" -> "Root desactivado"
            "fr" -> "Root désactivé"
            "id", "in" -> "Root nonaktif"
            "it" -> "Root disattivo"
            "ja" -> "ルート無効"
            "pt" -> "Root desactivado"
            "ru" -> "Root выключен"
            "vi" -> "Root tắt"
            "zh" -> "Root 已关闭"
            else -> "Root off"
        }

    private fun language(languageTag: String): String =
        languageTag.substringBefore('-').substringBefore('_').lowercase()
}
