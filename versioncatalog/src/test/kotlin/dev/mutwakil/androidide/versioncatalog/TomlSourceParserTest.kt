package dev.mutwakil.androidide.versioncatalog

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import net.vieiro.toml.antlr4.TOMLAntlrParser
import net.vieiro.toml.antlr4.TOMLAntlrParserBaseListener
import org.antlr.v4.runtime.tree.ParseTreeWalker

class TomlSourceParserTest {

    @Test
    fun `should get source range of inline table key`() {
        val content =
            """
            [libraries]
            unknown-key-library = {
                module = "com.example:unknown-key",
                version = "1.0.0",
                foo = "bar"
            }
            """.trimIndent()

        val tree =
            TomlSourceParser()
                .parse(content)

        var fooRange: SourceRange? = null

        ParseTreeWalker.DEFAULT.walk(
            object : TOMLAntlrParserBaseListener() {

                override fun enterUnquoted_key(
                    ctx: TOMLAntlrParser.Unquoted_keyContext,
                ) {
                    if (ctx.text == "foo") {
                        fooRange =
                            TomlSourceRange.fromToken(
                                ctx.start,
                            )
                    }
                }
            },
            tree,
        )

        val range = assertNotNull(fooRange)

        assertEquals(
            5,
            range.start.line,
        )

        assertEquals(
            4,
            range.start.column,
        )

        assertEquals(
            3,
            range.end.offset - range.start.offset,
        )

        assertEquals(
            "foo",
            content.substring(
                range.start.offset,
                range.end.offset,
            ),
        )
    }
}