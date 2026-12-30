package dev.mutwakil.versioncatalog

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import dev.mutwakil.androidide.versioncatalog.CatalogVersionConstraint
import dev.mutwakil.androidide.versioncatalog.CatalogVersionSpec
import dev.mutwakil.androidide.versioncatalog.VersionCatalogError
import dev.mutwakil.androidide.versioncatalog.VersionCatalogInfo
import dev.mutwakil.androidide.versioncatalog.VersionCatalogParseResult
import dev.mutwakil.androidide.versioncatalog.VersionCatalogParser
import java.io.File
import org.slf4j.LoggerFactory

class MainActivity : AppCompatActivity() {

    private lateinit var output: TextView
    private lateinit var reparse: Button

    private val log = LoggerFactory.getLogger(MainActivity::class.java)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_main)

        output = findViewById(R.id.output)

        reparse = findViewById(R.id.reparse)

        parse()

        reparse.setOnClickListener {
            android.util.Log.i(
                "MainActivity",
                "reparse clicked",
            )

            parse()
        }
    }

    private fun parse() {
        val file =
            File(
                getExternalFilesDir(null),
                "libs.versions.toml",
            )

        val result = VersionCatalogParser().parse(file)

        output.text = formatResult(result)
    }

    private fun formatResult(result: VersionCatalogParseResult): String {
        return buildString {
            append(formatCatalog(result.catalog))

            appendLine()
            appendLine()
            appendLine("DIAGNOSTICS")
            appendLine("-----------")

            if (result.errors.isEmpty()) {
                appendLine("none")
            } else {
                appendLine("${result.errors.size} error(s)")
                appendLine()

                result.errors.forEachIndexed { index, error ->
                    appendLine("${index + 1}. " + formatError(error))
                    appendLine()
                }
            }
        }
    }

    private fun formatCatalog(catalog: VersionCatalogInfo): String {
        return buildString {
            appendLine("Catalog: ${catalog.catalogName}")

            appendLine()

            appendLine("VERSIONS")
            appendLine("--------")

            catalog.versions.values.forEach {
                appendLine(it.alias)
                appendLine("  accessor: " + it.accessor.accessor)
                appendLine("  normalized: " + it.accessor.normalizedAlias)
                appendLine("  constraint: " + formatConstraint(it.constraint))
                appendLine()
            }

            appendLine("LIBRARIES")
            appendLine("---------")

            catalog.libraries.values.forEach { library ->
                appendLine(library.alias)
                appendLine("  module: " + library.module)
                appendLine("  accessor: " + library.accessor.accessor)
                appendLine("  normalized: " + library.accessor.normalizedAlias)
                appendLine("  version: " + formatVersionSpec(library.version))
                appendLine()
            }

            appendLine("PLUGINS")
            appendLine("-------")

            catalog.plugins.values.forEach { plugin ->
                appendLine(plugin.alias)
                appendLine("  id: ${plugin.id}")
                appendLine("  accessor: " + plugin.accessor.accessor)
                appendLine("  normalized: " + plugin.accessor.normalizedAlias)
                appendLine("  version: " + formatVersionSpec(plugin.version))
                appendLine()
            }

            appendLine("BUNDLES")
            appendLine("-------")

            catalog.bundles.values.forEach { bundle ->
                appendLine(bundle.alias)
                appendLine("  libraries: " + bundle.libraries.joinToString())
                appendLine("  accessor: " + bundle.accessor.accessor)
                appendLine("  normalized: " + bundle.accessor.normalizedAlias)
                appendLine()
            }

            appendLine("ACCESSOR COLLISIONS")
            appendLine("-------------------")

            if (catalog.accessorCollisions.isEmpty()) {
                appendLine("none")
            } else {
                catalog.accessorCollisions.forEach { collision ->
                    appendLine(collision.normalizedAlias)

                    collision.aliases.forEach { alias ->
                        appendLine("  - $alias")
                    }

                    appendLine()
                }
            }
        }
    }

    private fun formatVersionSpec(version: CatalogVersionSpec?): String {
        return when (version) {
            null -> "none"

            is CatalogVersionSpec.Direct -> formatConstraint(version.constraint)

            is CatalogVersionSpec.Reference ->
                "ref=${version.alias}, " +
                    "constraint=" +
                    (version.constraint?.let(::formatConstraint) ?: "<missing>")

            is CatalogVersionSpec.Constraint -> formatConstraint(version.constraint)
        }
    }

    private fun formatConstraint(constraint: CatalogVersionConstraint): String {
        return buildList {
                constraint.require?.let {
                    add("require=$it")
                }

                constraint.strictly?.let {
                    add("strictly=$it")
                }

                constraint.prefer?.let {
                    add("prefer=$it")
                }

                if (constraint.reject.isNotEmpty()) {
                    add("reject=[" + constraint.reject.joinToString() + "]")
                }

                if (constraint.rejectAll) {
                    add("rejectAll=true")
                }
            }
            .joinToString(", ")
    }

    private fun formatError(error: VersionCatalogError): String {
        return when (error) {
            is VersionCatalogError.FileNotFound -> "File not found:\n" + error.file.absolutePath

            is VersionCatalogError.InvalidToml ->
                buildString {
                    appendLine("Invalid TOML")
                    appendLine()
                    appendLine(error.message)
                }

            is VersionCatalogError.InvalidVersion ->
                "Invalid version " + "'${error.alias}':\n" + error.message

            is VersionCatalogError.InvalidLibrary ->
                "Invalid library " + "'${error.alias}':\n" + error.message

            is VersionCatalogError.InvalidPlugin ->
                "Invalid plugin " + "'${error.alias}':\n" + error.message

            is VersionCatalogError.InvalidBundle ->
                "Invalid bundle " + "'${error.alias}':\n" + error.message

            is VersionCatalogError.Unknown -> "Unknown error:\n" + error.message
            is VersionCatalogError.UnknownSection -> "Unknown section: ${error.section}"
            is VersionCatalogError.UnknownKey -> "Umknown key: ${error.message}"
        }
    }
}
