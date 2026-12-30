package dev.mutwakil.androidide.versioncatalog

import java.io.Serializable

class VersionCatalogAccessorSet(catalogName: String = "libs") : Serializable {

    val libraries = VersionCatalogAccessorRegistry(catalogName)

    val plugins = VersionCatalogAccessorRegistry("$catalogName.plugins")

    val bundles = VersionCatalogAccessorRegistry("$catalogName.bundles")

    val versions = VersionCatalogAccessorRegistry("$catalogName.versions")
}
