package dev.mutwakil.androidide.versioncatalog

import java.io.File

sealed interface VersionCatalogError : VersionCatalogDiagnostic {

    override val severity: DiagnosticSeverity
        get() = DiagnosticSeverity.ERROR

    data class FileNotFound(val file: File) : VersionCatalogError {
        override val message: String
            get() = "Version catalog file '${file.path}' does not exist"
    }

    data class InvalidToml(
        override val message: String,
        val cause: Throwable? = null,
    ) : VersionCatalogError

    data class InvalidVersion(
        val alias: String,
        override val message: String,
    ) : VersionCatalogError

    data class InvalidLibrary(
        val alias: String,
        override val message: String,
    ) : VersionCatalogError

    data class InvalidPlugin(
        val alias: String,
        override val message: String,
    ) : VersionCatalogError

    data class InvalidBundle(
        val alias: String,
        override val message: String,
    ) : VersionCatalogError

    data class UnknownSection(val section: String) : VersionCatalogError {
        override val message: String
            get() = "Unknown version catalog section '$section'"
    }

    data class Unknown(
        override val message: String,
        val cause: Throwable? = null,
    ) : VersionCatalogError
    
    data class UnknownKey(
       val key: String,
       val path: String,
       override val range: SourceRange? = null,
    ) : VersionCatalogError {
    override val message: String
        get() = "Unknown key '$key' in $path"
    }
}
