package dev.mutwakil.androidide.versioncatalog

import java.io.Serializable

data class SourceRange(
    val start: SourcePosition,
    val end: SourcePosition,
) : Serializable