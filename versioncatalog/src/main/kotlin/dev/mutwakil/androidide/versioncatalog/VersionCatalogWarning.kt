package dev.mutwakil.androidide.versioncatalog

sealed interface VersionCatalogWarning : VersionCatalogDiagnostic {

    override val severity: DiagnosticSeverity
        get() = DiagnosticSeverity.WARNING
}
