package com.davidseptimus.maml.lang.parser;

import com.intellij.lang.PsiBuilder;
import com.intellij.lang.parser.GeneratedParserUtilBase;
import com.intellij.psi.TokenType;
import com.intellij.psi.tree.IElementType;
import com.intellij.psi.tree.TokenSet;

import static com.davidseptimus.maml.lang.psi.MamlTypes.*;

/**
 * External rules for {@code MamlParser.bnf}. This is the only hand-written file under {@code src/main/java}.
 */
public class MamlParserUtil extends GeneratedParserUtilBase {

    /** Tokens that can end a value, so a key may follow them on the same line (after a missing comma). */
    private static final TokenSet VALUE_ENDS = TokenSet.create(
        STRING, MULTILINE_STRING, NUMBER, TRUE, FALSE, NULL, IDENTIFIER, RBRACE, RBRACKET
    );

    /**
     * True when the current token can start a member: it starts a line, or the previous token other
     * than whitespace and comments can end a value. Consumes nothing. In {@code 10.0.0.1:8080} the
     * {@code 0.1} follows a bad character and {@code 8080} follows a colon, so neither qualifies.
     */
    public static boolean afterValueOrLineBreak(PsiBuilder builder, int level) {
        CharSequence text = builder.getOriginalText();
        for (int i = -1; ; i--) {
            IElementType type = builder.rawLookup(i);
            if (type == null) return false;
            if (!builder.isWhitespaceOrComment(type)) return VALUE_ENDS.contains(type);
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
