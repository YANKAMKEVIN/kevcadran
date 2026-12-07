package dev.kevin.kevcadran.ui.text

/**
 * Espace insécable devant la ponctuation haute à la française (« bon ! », « prêt ? ») : un grand titre
 * au pochoir ne laisse jamais son point d'exclamation seul sur une ligne.
 */
fun keepPunctuation(text: String): String = HIGH_PUNCTUATION.replace(text) { " " + it.groupValues[1] }

private val HIGH_PUNCTUATION = Regex(" ([!?:;»])")
