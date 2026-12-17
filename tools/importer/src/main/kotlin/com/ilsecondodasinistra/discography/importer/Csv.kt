package com.ilsecondodasinistra.discography.importer

import java.io.File

/** Minimal RFC 4180 parser: quoted fields, escaped quotes, newlines inside quotes. */
fun readCsv(file: File): List<Map<String, String>> {
    val text = file.readText(Charsets.UTF_8).removePrefix("﻿")
    val rows = mutableListOf<List<String>>()
    var row = mutableListOf<String>()
    val field = StringBuilder()
    var inQuotes = false
    var i = 0
    while (i < text.length) {
        val c = text[i]
        when {
            inQuotes && c == '"' && text.getOrNull(i + 1) == '"' -> { field.append('"'); i++ }
            c == '"' -> inQuotes = !inQuotes
            !inQuotes && c == ',' -> { row += field.toString(); field.clear() }
            !inQuotes && (c == '\n' || c == '\r') -> {
                if (c == '\r' && text.getOrNull(i + 1) == '\n') i++
                row += field.toString(); field.clear()
                if (row.any { it.isNotEmpty() }) rows += row
                row = mutableListOf()
            }
            else -> field.append(c)
        }
        i++
    }
    if (field.isNotEmpty() || row.isNotEmpty()) {
        row += field.toString()
        rows += row
    }
    val header = rows.first()
    return rows.drop(1).map { values -> header.indices.associate { header[it] to values.getOrElse(it) { "" } } }
}
