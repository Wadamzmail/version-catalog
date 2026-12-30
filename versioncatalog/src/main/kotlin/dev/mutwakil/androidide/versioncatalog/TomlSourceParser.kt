package dev.mutwakil.androidide.versioncatalog

import net.vieiro.toml.antlr4.TOMLAntlrLexer
import net.vieiro.toml.antlr4.TOMLAntlrParser
import org.antlr.v4.runtime.CharStreams
import org.antlr.v4.runtime.CommonTokenStream

class TomlSourceParser {

    fun parse(content: String): TOMLAntlrParser.DocumentContext {
        val input = CharStreams.fromString(content)

        val lexer = TOMLAntlrLexer(input)
        val tokens = CommonTokenStream(lexer)
        val parser = TOMLAntlrParser(tokens)

        return parser.document()
    }
}
