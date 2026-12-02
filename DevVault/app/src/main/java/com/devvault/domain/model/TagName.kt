package com.devvault.domain.model

import java.util.Locale

class TagNameConflictException : IllegalArgumentException("Тег с таким названием уже существует")

/** Returns the canonical name or rejects a name containing only whitespace. */
fun normalizeTagName(name: String): String =
    name.trim().lowercase(Locale.ROOT).also {
        require(it.isNotEmpty()) { "Tag name must not be blank" }
    }
