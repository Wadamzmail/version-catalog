package dev.mutwakil.androidide.versioncatalog

import java.io.Serializable
import java.util.LinkedHashMap

class VersionCatalogAccessorRegistry(private val prefix: String) : Serializable {

    private val accessors = LinkedHashMap<String, CatalogAccessor>()

    private val collisions = LinkedHashMap<String, MutableList<String>>()

    fun register(alias: String): CatalogAccessor {
        val normalized = normalize(alias)

        val existing = accessors[normalized]

        if (existing != null) {
            val aliases =
                collisions.getOrPut(normalized) {
                    mutableListOf(existing.alias)
                }

            if (alias !in aliases) {
                aliases += alias
            }

            return CatalogAccessor(
                alias = alias,
                normalizedAlias = normalized,
                accessor = "$prefix.$normalized",
            )
        }

        val accessor =
            CatalogAccessor(
                alias = alias,
                normalizedAlias = normalized,
                accessor = "$prefix.$normalized",
            )

        accessors[normalized] = accessor

        return accessor
    }

    fun get(alias: String): CatalogAccessor? {
        return accessors[normalize(alias)]
    }

    fun getCollisions(): List<CatalogAccessorCollision> {
        return collisions.map { (normalized, aliases) ->
            CatalogAccessorCollision(
                normalizedAlias = normalized,
                aliases = aliases.toList(),
            )
        }
    }

    fun hasCollisions(): Boolean {
        return collisions.isNotEmpty()
    }

    private fun normalize(alias: String): String {
        return alias.replace('-', '.').replace('_', '.').replace(Regex("\\.+"), ".").trim('.')
    }
}
