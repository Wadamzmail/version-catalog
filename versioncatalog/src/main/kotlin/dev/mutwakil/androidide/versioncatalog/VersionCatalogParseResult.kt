package dev.mutwakil.androidide.versioncatalog

import java.io.Serializable

data class VersionCatalogParseResult(
    val catalog: VersionCatalogInfo,
    val diagnostics: List<VersionCatalogDiagnostic> = emptyList(),
) : Serializable {

    val errors: List<VersionCatalogError>
        get() = diagnostics.filterIsInstance<VersionCatalogError>()

    val warnings: List<VersionCatalogWarning>
        get() = diagnostics.filterIsInstance<VersionCatalogWarning>()

    val isSuccess: Boolean
        get() = errors.isEmpty()

    val hasErrors: Boolean
        get() = errors.isNotEmpty()

    val hasWarnings: Boolean
        get() = warnings.isNotEmpty()
}
