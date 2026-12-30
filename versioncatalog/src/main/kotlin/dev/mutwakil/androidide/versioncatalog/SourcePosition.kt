package dev.mutwakil.androidide.versioncatalog

import java.io.Serializable

data class SourcePosition(
    val line: Int,
    val column: Int,
    val offset: Int,
) : Serializable