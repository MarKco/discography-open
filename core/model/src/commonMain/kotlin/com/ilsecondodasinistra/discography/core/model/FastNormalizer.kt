package com.ilsecondodasinistra.discography.core.model

import java.text.Normalizer

/**
 * What `QuizData.normalizeTrack` always did, in one pass over the characters instead of a Unicode decomposition and five regular expressions: bracketed notes ("(Remastered)",
 * "[Live]") are dropped, accents and case are ignored, apostrophes vanish, every other run of characters that are not a-z or 0-9 is one space, no space at the ends.
 * Tens of thousands of names are compared when Last.fm is matched with the collection, so it has to be cheap (the old way took 28 s on a phone-class CPU).
 * `FastNormalizerTest` checks it against the regular-expression version on real and random text.
 */
internal object FastNormalizer {
    fun normalize(title: String): String {
        val out = StringBuilder(title.length)
        var space = false
        var i = 0
        val n = title.length
        while (i < n) {
            val c = title[i]
            when {
                c == '(' || c == '[' -> {
                    val close = title.indexOf(if (c == '(') ')' else ']', i + 1)
                    space = true
                    if (close >= 0) {
                        i = close + 1
                        continue
                    }
                }
                c in 'a'..'z' || c in '0'..'9' -> {
                    if (space && out.isNotEmpty()) out.append(' ')
                    space = false
                    out.append(c)
                }
                c in 'A'..'Z' -> {
                    if (space && out.isNotEmpty()) out.append(' ')
                    space = false
                    out.append(c + 32)
                }
                c == '\'' || c == '’' || c == '`' -> Unit
                c.code < 128 -> space = true
                else -> {
                    // Accents: decompose, drop the marks, keep what is left of the letter.
                    for (d in Normalizer.normalize(c.toString(), Normalizer.Form.NFD)) {
                        if (Character.getType(d) == Character.NON_SPACING_MARK.toInt()) continue
                        val l = d.lowercaseChar()
                        when {
                            l in 'a'..'z' || l in '0'..'9' -> {
                                if (space && out.isNotEmpty()) out.append(' ')
                                space = false
                                out.append(l)
                            }
                            l == '\'' || l == '’' || l == '`' -> Unit
                            else -> space = true
                        }
                    }
                }
            }
            i++
        }
        return out.toString()
    }
}
