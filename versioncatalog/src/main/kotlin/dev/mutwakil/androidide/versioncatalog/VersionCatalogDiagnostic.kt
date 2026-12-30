package dev.mutwakil.androidide.versioncatalog

import java.io.Serializable

enum class DiagnosticSeverity {
    ERROR,
    WARNING,
}

sealed interface VersionCatalogDiagnostic : Serializable {
    val severity: DiagnosticSeverity
    val message: String

    val range: SourceRange?
        get() = null
}
