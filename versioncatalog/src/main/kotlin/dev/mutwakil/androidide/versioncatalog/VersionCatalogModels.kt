package dev.mutwakil.androidide.versioncatalog

import java.io.Serializable

data class VersionCatalogInfo(
    val catalogName: String = "libs",
    val versions: Map<String, CatalogVersion>,
    val libraries: Map<String, CatalogLibrary>,
    val plugins: Map<String, CatalogPlugin>,
    val bundles: Map<String, CatalogBundle>,
    val accessorCollisions: List<CatalogAccessorCollision> = emptyList(),
) : Serializable

data class CatalogVersion(
    val alias: String,
    val constraint: CatalogVersionConstraint,
    val accessor: CatalogAccessor,
) : Serializable

data class CatalogVersionConstraint(
    val require: String? = null,
    val strictly: String? = null,
    val prefer: String? = null,
    val reject: List<String> = emptyList(),
    val rejectAll: Boolean = false,
) : Serializable

data class CatalogLibrary(
    val alias: String,
    val group: String,
    val artifact: String,
    val version: CatalogVersionSpec?,
    val accessor: CatalogAccessor,
) : Serializable {
    val module: String
        get() = "$group:$artifact"
}

data class CatalogPlugin(
    val alias: String,
    val id: String,
    val version: CatalogVersionSpec?,
    val accessor: CatalogAccessor,
) : Serializable

data class CatalogBundle(
    val alias: String,
    val libraries: List<String>,
    val accessor: CatalogAccessor,
) : Serializable

sealed interface CatalogVersionSpec : Serializable {

    data class Direct(val constraint: CatalogVersionConstraint) : CatalogVersionSpec

    data class Reference(
        val alias: String,
        val constraint: CatalogVersionConstraint?,
    ) : CatalogVersionSpec

    data class Constraint(val constraint: CatalogVersionConstraint) : CatalogVersionSpec
}
