package dev.mutwakil.androidide.versioncatalog

import java.io.Serializable

data class CatalogAccessorCollision(
    val normalizedAlias: String,
    val aliases: List<String>,
) : Serializable
