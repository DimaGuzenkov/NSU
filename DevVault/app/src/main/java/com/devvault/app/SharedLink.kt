package com.devvault.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import java.net.URI
import java.net.URISyntaxException
import java.util.UUID

data class SharedLink(val id: String, val url: String, val text: String = "", val uris: List<String> = emptyList(), val error: String? = null) {
    fun toBundle() = Bundle().apply {
        putString("id", id); putString("url", url); putString("text", text)
        putStringArrayList("uris", ArrayList(uris)); putString("error", error)
    }
    companion object {
        fun fromBundle(b: Bundle) = SharedLink(b.getString("id").orEmpty(), b.getString("url").orEmpty(),
            b.getString("text").orEmpty(), b.getStringArrayList("uris").orEmpty(), b.getString("error"))
    }
}

internal fun Intent.toSharedLink(): SharedLink? {
    if (action !in setOf(Intent.ACTION_SEND, Intent.ACTION_SEND_MULTIPLE)) return null
    val texts = mutableListOf<String>()
    val uris = linkedSetOf<String>()
    var failure: String? = null
    fun read(block: () -> Unit) {
        try { block() } catch (_: Exception) { failure = "Не удалось прочитать часть отправленных данных. Повторите отправку из исходного приложения." }
    }
    read { getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()?.takeIf { it.isNotBlank() }?.let(texts::add) }
    read {
        @Suppress("DEPRECATION")
        val streams = if (action == Intent.ACTION_SEND_MULTIPLE) getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM).orEmpty()
            else listOfNotNull(getParcelableExtra<Uri>(Intent.EXTRA_STREAM))
        streams.forEach { uris.add(it.toString()) }
    }
    read { clipData?.let { clip ->
        repeat(clip.itemCount) { index ->
            val item = clip.getItemAt(index)
            item.uri?.let { uris.add(it.toString()) }
            item.text?.toString()?.takeIf { it.isNotBlank() && it !in texts }?.let(texts::add)
        }
    } }
    val text = texts.joinToString("\n\n")
    if (text.isBlank() && uris.isEmpty() && failure == null) failure = "Приложение не передало текст или файлы. Повторите отправку."
    return SharedLink(UUID.randomUUID().toString(), extractSharedUrl(text).orEmpty(), text, uris.toList(), failure)
}

private fun extractSharedUrl(text: String): String? {
    val candidates = Regex("https?://[^\\s<>\"']+", RegexOption.IGNORE_CASE)
    for (match in candidates.findAll(text)) {
        // A bare URL may legitimately end in query punctuation; keep it exactly as sent.
        if (match.value == text.trim()) {
            try {
                if (!URI(match.value).host.isNullOrBlank()) return match.value
            } catch (_: URISyntaxException) {
                // Fall through to prose delimiter handling.
            }
        }
        var candidate = match.value.trimEnd('.', ',', ';', ':', '!', '?', '…', '»', '”')
        // Remove prose delimiters while preserving balanced parentheses in the URL itself.
        while (candidate.endsWith(')') && candidate.count { it == ')' } > candidate.count { it == '(' }) {
            candidate = candidate.dropLast(1)
        }
        while (candidate.endsWith(']') && candidate.count { it == ']' } > candidate.count { it == '[' }) {
            candidate = candidate.dropLast(1)
        }
        try {
            if (!URI(candidate).host.isNullOrBlank()) return candidate
        } catch (_: URISyntaxException) {
            // Continue to the next URL if the text contains a malformed candidate.
        }
    }
    return null
}
