package dev.mutwakil.androidide.versioncatalog

import org.antlr.v4.runtime.ParserRuleContext
import org.antlr.v4.runtime.Token

object TomlSourceRange {

    fun fromToken(token: Token): SourceRange {
        val startOffset = token.startIndex
        val endOffset = token.stopIndex + 1

        val start =
            SourcePosition(
                line = token.line,
                column = token.charPositionInLine,
                offset = startOffset,
            )

        val end =
            SourcePosition(
                line = token.line,
                column = token.charPositionInLine + (endOffset - startOffset),
                offset = endOffset,
            )

        return SourceRange(
            start = start,
            end = end,
        )
    }

    fun fromContext(context: ParserRuleContext): SourceRange? {
        val start = context.start
        val stop = context.stop

        if (start == null || stop == null) {
            return null
        }

        val startOffset = start.startIndex
        val endOffset = stop.stopIndex + 1

        if (startOffset < 0 || endOffset <= startOffset) {
            return null
        }

        return SourceRange(
            start =
                SourcePosition(
                    line = start.line,
                    column = start.charPositionInLine,
                    offset = startOffset,
                ),
            end =
                SourcePosition(
                    line = stop.line,
                    column = stop.charPositionInLine + (stop.text?.length ?: 0),
                    offset = endOffset,
                ),
        )
    }
}