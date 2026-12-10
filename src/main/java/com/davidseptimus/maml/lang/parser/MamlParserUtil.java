package com.davidseptimus.maml.lang.parser;

import com.intellij.lang.PsiBuilder;
import com.intellij.lang.parser.GeneratedParserUtilBase;
import com.intellij.psi.TokenType;
import com.intellij.psi.tree.IElementType;

/**
 * External rules for {@code MamlParser.bnf}. This is the only hand-written file under {@code src/main/java}.
 */
public class MamlParserUtil extends GeneratedParserUtilBase {

    /**
     * True when the whitespace and comments before the current token contain a line break, so the
     * token starts a line. Consumes nothing.
     */
    public static boolean atLineStart(PsiBuilder builder, int level) {
        CharSequence text = builder.getOriginalText();
        for (int i = -1; ; i--) {
            IElementType type = builder.rawLookup(i);
            if (type == null || !builder.isWhitespaceOrComment(type)) return false;
            if (type == TokenType.WHITE_SPACE) {
                int start = builder.rawTokenTypeStart(i);
                int end = builder.rawTokenTypeStart(i + 1);
                for (int offset = start; offset < end; offset++) {
                    char c = text.charAt(offset);
                    if (c == '\n' || c == '\r') return true;
                }
            }
        }
    }
}
