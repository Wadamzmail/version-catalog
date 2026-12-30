package dev.mutwakil.androidide.versioncatalog

class VersionCatalogAccessors(private val catalogName: String = "libs") {

    fun library(alias: String): CatalogAccessor {
        return create(alias)
    }

    fun plugin(alias: String): CatalogAccessor {
        return create(alias)
    }

    fun bundle(alias: String): CatalogAccessor {
        return create(alias)
    }

    fun version(alias: String): CatalogAccessor {
        return create(alias)
    }

    private fun create(alias: String): CatalogAccessor {
        val normalized = normalize(alias)

        return CatalogAccessor(
            alias = alias,
            normalizedAlias = normalized,
            accessor = "$catalogName.$normalized",
        )
    }

    private fun normalize(alias: String): String {
        return alias.replace('-', '.').replace('_', '.').replace(Regex("\\.+"), ".").trim('.')
    }
}
