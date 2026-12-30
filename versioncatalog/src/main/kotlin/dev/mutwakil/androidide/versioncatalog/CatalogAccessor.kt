package dev.mutwakil.androidide.versioncatalog

import java.io.Serializable

data class CatalogAccessor(
    val alias: String,
    val normalizedAlias: String,
    val accessor: String,
) : Serializable
