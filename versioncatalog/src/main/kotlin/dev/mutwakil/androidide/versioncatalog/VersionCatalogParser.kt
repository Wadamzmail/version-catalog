package dev.mutwakil.androidide.versioncatalog

import android.util.Log
import java.io.File
import net.vieiro.toml.TOMLParser
import net.vieiro.toml.antlr4.TOMLAntlrParser

class VersionCatalogParser(private val catalogName: String = "libs") {

    companion object {
        private const val TAG = "VersionCatalogParser"

        private val KNOWN_SECTIONS =
            setOf(
                "versions",
                "libraries",
                "plugins",
                "bundles",
            )
    }

    fun parse(file: File): VersionCatalogParseResult {
        Log.d(
            TAG,
            "Parsing version catalog: ${file.absolutePath}",
        )

        if (!file.exists() || !file.isFile) {
            Log.e(
                TAG,
                "File not found: ${file.absolutePath}",
            )

            return VersionCatalogParseResult(
                catalog = emptyCatalog(),
                diagnostics = listOf(VersionCatalogError.FileNotFound(file)),
            )
        }

        return try {
            val content = file.readText()

            Log.d(
                TAG,
                "TOML content length: ${content.length}",
            )

            val sourceTree = TomlSourceParser().parse(content)

            val toml = TOMLParser.parseFromString(content)

            val tomlErrors = toml.getErrors()

            if (!tomlErrors.isNullOrEmpty()) {
                Log.e(
                    TAG,
                    "TOML parsing errors: $tomlErrors",
                )

                return VersionCatalogParseResult(
                    catalog = emptyCatalog(),
                    diagnostics =
                        listOf(
                            VersionCatalogError.InvalidToml(
                                tomlErrors.joinToString("\n") {
                                    it.toString()
                                }
                            )
                        ),
                )
            }

            val root = toml.getRoot()

            Log.d(
                TAG,
                "TOML root type: " + "$root?.javaClass?.name",
            )

            if (root !is Map<*, *>) {
                Log.e(
                    TAG,
                    "TOML root is not a table",
                )

                return VersionCatalogParseResult(
                    catalog = emptyCatalog(),
                    diagnostics =
                        listOf(VersionCatalogError.InvalidToml("TOML root must be a table")),
                )
            }

            Log.d(
                TAG,
                "TOML root keys: ${root.keys}",
            )

            parseCatalog(root, sourceTree)
        } catch (e: Exception) {
            Log.e(
                TAG,
                "Failed to parse version catalog",
                e,
            )

            VersionCatalogParseResult(
                catalog = emptyCatalog(),
                diagnostics =
                    listOf(
                        VersionCatalogError.InvalidToml(
                            e.message ?: e.javaClass.simpleName,
                            e,
                        )
                    ),
            )
        }
    }

    private fun parseCatalog(
        root: Map<*, *>,
        sourceTree: TOMLAntlrParser.DocumentContext,
    ): VersionCatalogParseResult {
        val errors = mutableListOf<VersionCatalogError>()

        /*
         * A Version Catalog only supports these top-level
         * sections:
         *
         * [versions]
         * [libraries]
         * [plugins]
         * [bundles]
         *
         * TOML itself allows arbitrary tables, so an unknown
         * section must be reported by the Version Catalog
         * parser rather than the TOML parser.
         */
        for (key in root.keys) {
            val section = key as? String ?: continue

            if (section !in KNOWN_SECTIONS) {
                Log.e(
                    TAG,
                    "Unknown version catalog section: '$section'",
                )

                errors += VersionCatalogError.UnknownSection(section = section)
            }
        }

        /*
         * Accessor registries belong to a single parse operation.
         * This prevents collisions from leaking between multiple
         * files parsed by the same VersionCatalogParser instance.
         */
        val accessors = VersionCatalogAccessorSet(catalogName)

        return try {
            val versions =
                parseVersions(
                    raw = root["versions"],
                    accessors = accessors,
                    errors = errors,
                )

            val libraries =
                parseLibraries(
                    raw = root["libraries"],
                    versions = versions,
                    accessors = accessors,
                    errors = errors,
                    sourceTree = sourceTree,
                )

            val plugins =
                parsePlugins(
                    raw = root["plugins"],
                    versions = versions,
                    accessors = accessors,
                    errors = errors,
                )

            val bundles =
                parseBundles(
                    raw = root["bundles"],
                    availableLibraries = libraries,
                    accessors = accessors,
                    errors = errors,
                )

            val collisions = buildList {
                addAll(accessors.versions.getCollisions())

                addAll(accessors.libraries.getCollisions())

                addAll(accessors.plugins.getCollisions())

                addAll(accessors.bundles.getCollisions())
            }

            if (collisions.isNotEmpty()) {
                Log.w(
                    TAG,
                    "Accessor collisions: $collisions",
                )
            }

            val catalog =
                VersionCatalogInfo(
                    catalogName = catalogName,
                    versions = versions,
                    libraries = libraries,
                    plugins = plugins,
                    bundles = bundles,
                    accessorCollisions = collisions,
                )

            Log.i(
                TAG,
                "Catalog parsed: " +
                    "versions=${versions.size}, " +
                    "libraries=${libraries.size}, " +
                    "plugins=${plugins.size}, " +
                    "bundles=${bundles.size}, " +
                    "collisions=${collisions.size}, " +
                    "errors=${errors.size}",
            )

            VersionCatalogParseResult(
                catalog = catalog,
                diagnostics = errors.toList(),
            )
        } catch (e: Exception) {
            Log.e(
                TAG,
                "Failed to build version catalog",
                e,
            )

            VersionCatalogParseResult(
                catalog = emptyCatalog(),
                diagnostics =
                    errors +
                        VersionCatalogError.Unknown(
                            e.message ?: e.javaClass.simpleName,
                            e,
                        ),
            )
        }
    }

    private fun parseVersions(
        raw: Any?,
        accessors: VersionCatalogAccessorSet,
        errors: MutableList<VersionCatalogError>,
    ): Map<String, CatalogVersion> {
        if (raw == null) {
            Log.d(
                TAG,
                "No [versions] section",
            )

            return emptyMap()
        }

        val table =
            try {
                asTable(
                    raw,
                    "versions",
                )
            } catch (e: Exception) {
                errors +=
                    VersionCatalogError.InvalidVersion(
                        alias = "versions",
                        message = e.message ?: "Invalid versions table",
                    )

                return emptyMap()
            }

        Log.d(
            TAG,
            "[versions] entries: ${table.keys}",
        )

        return buildMap {
            for ((key, value) in table) {
                val alias = key as? String ?: continue

                try {
                    Log.d(
                        TAG,
                        "Parsing version '$alias': " +
                            "value=$value " +
                            "type=${value?.javaClass?.name}",
                    )

                    val constraint = parseVersionConstraint(value)

                    val accessor = accessors.versions.register(alias)

                    put(
                        alias,
                        CatalogVersion(
                            alias = alias,
                            constraint = constraint,
                            accessor = accessor,
                        ),
                    )

                    Log.i(
                        TAG,
                        "Version '$alias' parsed: " +
                            "constraint=$constraint, " +
                            "accessor=${accessor.accessor}",
                    )
                } catch (e: InvalidVersionException) {
                    Log.e(
                        TAG,
                        "Invalid version '$alias': " + "$e.message",
                    )

                    errors +=
                        VersionCatalogError.InvalidVersion(
                            alias = alias,
                            message = e.message ?: "Invalid version",
                        )
                }
            }
        }
    }

    private fun parseLibraries(
        raw: Any?,
        versions: Map<String, CatalogVersion>,
        accessors: VersionCatalogAccessorSet,
        errors: MutableList<VersionCatalogError>,
        sourceTree: TOMLAntlrParser.DocumentContext,
    ): Map<String, CatalogLibrary> {
        if (raw == null) {
            Log.d(
                TAG,
                "No [libraries] section",
            )

            return emptyMap()
        }

        val table =
            try {
                asTable(
                    raw,
                    "libraries",
                )
            } catch (e: Exception) {
                errors +=
                    VersionCatalogError.InvalidLibrary(
                        alias = "libraries",
                        message = e.message ?: "Invalid libraries table",
                    )

                return emptyMap()
            }

        Log.d(
            TAG,
            "[libraries] entries: ${table.keys}",
        )

        return buildMap {
            for ((key, value) in table) {
                val alias = key as? String ?: continue

                try {
                    Log.d(
                        TAG,
                        "Parsing library '$alias': raw=$value",
                    )

                    val library =
                        asTable(
                            value,
                            "libraries.$alias",
                        )

                    Log.d(
                        TAG,
                        "Library '$alias' table keys: " + "${library.keys}",
                    )

                    for ((entryKey, entryValue) in library) {
                        Log.d(
                            TAG,
                            "Library '$alias' entry: " +
                                "key=$entryKey, " +
                                "value=$entryValue, " +
                                "type=${entryValue?.javaClass?.name}",
                        )
                    }

                    validateKeys(
                        table = library,
                        allowedKeys =
                            setOf(
                                "module",
                                "group",
                                "name",
                                "version",
                            ),
                        path = "libraries.$alias",
                    )

                    val module = parseModule(library)

                    Log.d(
                        TAG,
                        "Library '$alias' module: " + "${module.first}:${module.second}",
                    )

                    val version =
                        parseVersionSpec(
                            rawVersion = library["version"],
                            versions = versions,
                        )

                    val accessor = accessors.libraries.register(alias)

                    put(
                        alias,
                        CatalogLibrary(
                            alias = alias,
                            group = module.first,
                            artifact = module.second,
                            version = version,
                            accessor = accessor,
                        ),
                    )

                    Log.i(
                        TAG,
                        "Library '$alias' parsed: " +
                            "module=${module.first}:${module.second}, " +
                            "version=$version, " +
                            "accessor=${accessor.accessor}",
                    )
                } catch (e: InvalidLibraryException) {
                    Log.e(
                        TAG,
                        "Invalid library '$alias': " + "$e.message",
                    )

                    errors +=
                        VersionCatalogError.InvalidLibrary(
                            alias = alias,
                            message = e.message ?: "Invalid library",
                        )
                } catch (e: InvalidVersionException) {
                    Log.e(
                        TAG,
                        "Invalid library '$alias' version: " + "$e.message",
                    )

                    errors +=
                        VersionCatalogError.InvalidLibrary(
                            alias = alias,
                            message = e.message ?: "Invalid library version",
                        )
                }
            }
        }
    }

    private fun parsePlugins(
        raw: Any?,
        versions: Map<String, CatalogVersion>,
        accessors: VersionCatalogAccessorSet,
        errors: MutableList<VersionCatalogError>,
    ): Map<String, CatalogPlugin> {
        if (raw == null) {
            Log.d(
                TAG,
                "No [plugins] section",
            )

            return emptyMap()
        }

        val table =
            try {
                asTable(
                    raw,
                    "plugins",
                )
            } catch (e: Exception) {
                errors +=
                    VersionCatalogError.InvalidPlugin(
                        alias = "plugins",
                        message = e.message ?: "Invalid plugins table",
                    )

                return emptyMap()
            }

        Log.d(
            TAG,
            "[plugins] entries: ${table.keys}",
        )

        return buildMap {
            for ((key, value) in table) {
                val alias = key as? String ?: continue

                try {
                    Log.d(
                        TAG,
                        "Parsing plugin '$alias': raw=$value",
                    )

                    val plugin =
                        asTable(
                            value,
                            "plugins.$alias",
                        )

                    Log.d(
                        TAG,
                        "Plugin '$alias' table keys: " + "${plugin.keys}",
                    )

                    for ((entryKey, entryValue) in plugin) {
                        Log.d(
                            TAG,
                            "Plugin '$alias' entry: " +
                                "key=$entryKey, " +
                                "value=$entryValue, " +
                                "type=${entryValue?.javaClass?.name}",
                        )
                    }

                    validateKeys(
                        table = plugin,
                        allowedKeys =
                            setOf(
                                "id",
                                "version",
                            ),
                        path = "plugins.$alias",
                    )

                    val id =
                        (plugin["id"] as? String)?.takeIf { it.isNotBlank() }
                            ?: throw InvalidPluginException("Missing or empty 'id'")

                    val version =
                        parseVersionSpec(
                            rawVersion = plugin["version"],
                            versions = versions,
                        )

                    val accessor = accessors.plugins.register(alias)

                    put(
                        alias,
                        CatalogPlugin(
                            alias = alias,
                            id = id,
                            version = version,
                            accessor = accessor,
                        ),
                    )

                    Log.i(
                        TAG,
                        "Plugin '$alias' parsed: " +
                            "id=$id, " +
                            "version=$version, " +
                            "accessor=${accessor.accessor}",
                    )
                } catch (e: InvalidPluginException) {
                    Log.e(
                        TAG,
                        "Invalid plugin '$alias': " + "$e.message",
                    )

                    errors +=
                        VersionCatalogError.InvalidPlugin(
                            alias = alias,
                            message = e.message ?: "Invalid plugin",
                        )
                } catch (e: InvalidVersionException) {
                    Log.e(
                        TAG,
                        "Invalid plugin '$alias' version: " + "$e.message",
                    )

                    errors +=
                        VersionCatalogError.InvalidPlugin(
                            alias = alias,
                            message = e.message ?: "Invalid plugin version",
                        )
                }
            }
        }
    }

    private fun parseBundles(
        raw: Any?,
        availableLibraries: Map<String, CatalogLibrary>,
        accessors: VersionCatalogAccessorSet,
        errors: MutableList<VersionCatalogError>,
    ): Map<String, CatalogBundle> {
        if (raw == null) {
            Log.d(
                TAG,
                "No [bundles] section",
            )

            return emptyMap()
        }

        val table =
            try {
                asTable(
                    raw,
                    "bundles",
                )
            } catch (e: Exception) {
                errors +=
                    VersionCatalogError.InvalidBundle(
                        alias = "bundles",
                        message = e.message ?: "Invalid bundles table",
                    )

                return emptyMap()
            }

        Log.d(
            TAG,
            "[bundles] entries: ${table.keys}",
        )

        return buildMap {
            for ((key, value) in table) {
                val alias = key as? String ?: continue

                try {
                    Log.d(
                        TAG,
                        "Parsing bundle '$alias': raw=$value",
                    )

                    if (value !is List<*>) {
                        throw InvalidBundleException(
                            "Bundle must be an array " + "of library aliases"
                        )
                    }

                    val libraries = value.mapIndexed { index, item ->
                        item as? String
                            ?: throw InvalidBundleException(
                                "libraries[$index] " + "must be a string"
                            )
                    }

                    for (libraryAlias in libraries) {
                        if (libraryAlias !in availableLibraries) {
                            Log.e(
                                TAG,
                                "Bundle '$alias' references " + "unknown library '$libraryAlias'",
                            )

                            errors +=
                                VersionCatalogError.InvalidBundle(
                                    alias = alias,
                                    message = "Library '$libraryAlias' " + "does not exist",
                                )
                        }
                    }

                    val accessor = accessors.bundles.register(alias)

                    put(
                        alias,
                        CatalogBundle(
                            alias = alias,
                            libraries = libraries,
                            accessor = accessor,
                        ),
                    )

                    Log.i(
                        TAG,
                        "Bundle '$alias' parsed: " +
                            "libraries=$libraries, " +
                            "accessor=${accessor.accessor}",
                    )
                } catch (e: InvalidBundleException) {
                    Log.e(
                        TAG,
                        "Invalid bundle '$alias': " + "$e.message",
                    )

                    errors +=
                        VersionCatalogError.InvalidBundle(
                            alias = alias,
                            message = e.message ?: "Invalid bundle",
                        )
                }
            }
        }
    }

    private fun parseModule(table: Map<*, *>): Pair<String, String> {
        val module = table["module"]

        if (module != null) {
            val value =
                module as? String ?: throw InvalidLibraryException("'module' must be a string")

            val parts = value.split(":")

            if (parts.size != 2 || parts[0].isBlank() || parts[1].isBlank()) {
                throw InvalidLibraryException("Invalid module '$value', expected group:artifact")
            }

            return parts[0] to parts[1]
        }

        val group =
            table["group"] as? String
                ?: throw InvalidLibraryException("Missing 'module' or 'group'")

        val name =
            table["name"] as? String ?: throw InvalidLibraryException("Missing 'module' or 'name'")

        if (group.isBlank()) {
            throw InvalidLibraryException("'group' must not be empty")
        }

        if (name.isBlank()) {
            throw InvalidLibraryException("'name' must not be empty")
        }

        return group to name
    }

    private fun parseVersionSpec(
        rawVersion: Any?,
        versions: Map<String, CatalogVersion>,
    ): CatalogVersionSpec? {
        Log.d(
            TAG,
            "parseVersionSpec: version=$rawVersion",
        )

        if (rawVersion == null) {
            Log.d(
                TAG,
                "No version specified",
            )

            return null
        }

        /*
         * The TOML parser represents:
         *
         * version.ref = "foo"
         *
         * as:
         *
         * version = {
         *     ref = "foo"
         * }
         */

        if (rawVersion is Map<*, *>) {
            Log.d(
                TAG,
                "Version table keys: ${rawVersion.keys}",
            )

            val reference = rawVersion["ref"]

            if (reference != null) {
                val referenceAlias =
                    reference as? String
                        ?: throw InvalidVersionException("'version.ref' must be a string")

                Log.d(
                    TAG,
                    "Resolving version.ref='$referenceAlias'",
                )

                val referencedVersion =
                    versions[referenceAlias]
                        ?: throw InvalidVersionException(
                            "Version reference " + "'$referenceAlias' does not exist"
                        )

                Log.d(
                    TAG,
                    "Resolved version.ref='$referenceAlias': " + "${referencedVersion.constraint}",
                )

                return CatalogVersionSpec.Reference(
                    alias = referenceAlias,
                    constraint = referencedVersion.constraint,
                )
            }
        }

        val constraint = parseVersionConstraint(rawVersion)

        return CatalogVersionSpec.Direct(constraint = constraint)
    }

    private fun parseVersionConstraint(value: Any?): CatalogVersionConstraint {
        Log.d(
            TAG,
            "Parsing version constraint: " + "value=$value, " + "type=${value?.javaClass?.name}",
        )

        if (value is String) {
            if (value.isBlank()) {
                throw InvalidVersionException("Version constraint must not be empty")
            }

            return CatalogVersionConstraint(require = value)
        }

        if (value !is Map<*, *>) {
            throw InvalidVersionException("Expected a string or version table")
        }

        Log.d(
            TAG,
            "Version constraint table keys: " + "${value.keys}",
        )

        validateKeys(
            table = value,
            allowedKeys =
                setOf(
                    "require",
                    "strictly",
                    "prefer",
                    "reject",
                    "rejectAll",
                ),
            path = "version",
        )

        val require =
            value["require"]?.let {
                it as? String ?: throw InvalidVersionException("'require' must be a string")
            }

        val strictly =
            value["strictly"]?.let {
                it as? String ?: throw InvalidVersionException("'strictly' must be a string")
            }

        val prefer =
            value["prefer"]?.let {
                it as? String ?: throw InvalidVersionException("'prefer' must be a string")
            }

        val reject =
            when (val rawReject = value["reject"]) {
                null -> emptyList()

                is List<*> ->
                    rawReject.mapIndexed { index, item ->
                        item as? String
                            ?: throw InvalidVersionException(
                                "'reject[$index]' " + "must be a string"
                            )
                    }

                else -> throw InvalidVersionException("'reject' must be an array " + "of strings")
            }

        val rejectAll =
            when (val rawRejectAll = value["rejectAll"]) {
                null -> false

                is Boolean -> rawRejectAll

                else -> throw InvalidVersionException("'rejectAll' must be a boolean")
            }

        if (
            require == null && strictly == null && prefer == null && reject.isEmpty() && !rejectAll
        ) {
            throw InvalidVersionException("Version constraint is empty")
        }

        return CatalogVersionConstraint(
            require = require,
            strictly = strictly,
            prefer = prefer,
            reject = reject,
            rejectAll = rejectAll,
        )
    }

    private fun validateKeys(
        table: Map<*, *>,
        allowedKeys: Set<String>,
        path: String,
    ) {
        for (key in table.keys) {
            val keyName = key as? String ?: continue

            if (keyName !in allowedKeys) {
                throw InvalidVersionException("Unknown key '$keyName' in $path")
            }
        }
    }

    private fun asTable(
        value: Any?,
        path: String,
    ): Map<*, *> {
        return value as? Map<*, *> ?: throw IllegalArgumentException("'$path' must be a table")
    }

    private fun emptyCatalog(): VersionCatalogInfo {
        return VersionCatalogInfo(
            catalogName = catalogName,
            versions = emptyMap(),
            libraries = emptyMap(),
            plugins = emptyMap(),
            bundles = emptyMap(),
        )
    }

    private class InvalidVersionException(message: String) : RuntimeException(message)

    private class InvalidLibraryException(message: String) : RuntimeException(message)

    private class InvalidPluginException(message: String) : RuntimeException(message)

    private class InvalidBundleException(message: String) : RuntimeException(message)
}
