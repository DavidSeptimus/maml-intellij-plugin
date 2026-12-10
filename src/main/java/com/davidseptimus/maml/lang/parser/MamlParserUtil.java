package com.davidseptimus.maml.lang.parser;

import com.davidseptimus.maml.MamlBundle;
import com.intellij.lang.PsiBuilder;
import com.intellij.lang.parser.GeneratedParserUtilBase;
import com.intellij.openapi.util.Key;
import com.intellij.psi.TokenType;
import com.intellij.psi.tree.IElementType;
import com.intellij.psi.tree.TokenSet;

import static com.davidseptimus.maml.lang.psi.MamlTypes.*;

/**
 * External rules for {@code MamlParser.bnf}. This is the only hand-written file under {@code src/main/java}.
 */
public class MamlParserUtil extends GeneratedParserUtilBase {

    /**
     * Tokens that end a complete value. An IDENTIFIER value is invalid ({@code 2024-01-01}), so a number
     * after it on the same line is the rest of that broken value, not a key.
     */
    public static final TokenSet VALUE_ENDS = TokenSet.create(
        STRING, MULTILINE_STRING, NUMBER, TRUE, FALSE, NULL, RBRACE, RBRACKET
    );

    /** Tokens a key can start with. */
    private static final TokenSet KEY_STARTS = TokenSet.create(STRING, IDENTIFIER, NUMBER, TRUE, FALSE, NULL, UNTERMINATED_STRING);

    /** Tokens that make up a word when nothing separates them: {@code a😂b} is three. */
    private static final TokenSet WORD_TOKENS = TokenSet.create(IDENTIFIER, NUMBER, TRUE, FALSE, NULL, TokenType.BAD_CHARACTER);

    /**
     * Tokens that start a word that is invalid wherever it stands. A number or keyword starts a complete value, so a
     * word that starts with one ({@code 10.0.0.1}) is only an invalid key where a key must be.
     */
    private static final TokenSet BARE_WORD_STARTS = TokenSet.create(IDENTIFIER, TokenType.BAD_CHARACTER);

    /** How many objects and arrays enclose the current position: {@code [objects, arrays]}. */
    private static final Key<int[]> OPEN_CONTAINERS = Key.create("MamlParserUtil.OPEN_CONTAINERS");

    /** Counts an object as open until {@link #exitObject}. Always true. */
    public static boolean enterObject(PsiBuilder builder, int level) {
        openContainers(builder)[0]++;
        return true;
    }

    public static boolean exitObject(PsiBuilder builder, int level) {
        openContainers(builder)[0]--;
        return true;
    }

    /** Counts an array as open until {@link #exitArray}. Always true. */
    public static boolean enterArray(PsiBuilder builder, int level) {
        openContainers(builder)[1]++;
        return true;
    }

    public static boolean exitArray(PsiBuilder builder, int level) {
        openContainers(builder)[1]--;
        return true;
    }

    /** True inside an array, so a {@code ']'} closes an enclosing array rather than being a stray. */
    public static boolean insideArray(PsiBuilder builder, int level) {
        return openContainers(builder)[1] > 0;
    }

    /** True inside an object, so a {@code '}'} closes an enclosing object rather than being a stray. */
    public static boolean insideObject(PsiBuilder builder, int level) {
        return openContainers(builder)[0] > 0;
    }

    /**
     * The separator after a member or item: a comma, which it consumes, or a line break before the next
     * token, which it does not. The spec requires one of the two between entries on the same line.
     */
    public static boolean newlineOrComma(PsiBuilder builder, int level) {
        return consumeToken(builder, COMMA) || lineBreakBefore(builder);
    }

    /**
     * True where a number or keyword key may start once recovery is under way: at the start of a line,
     * after a comma, or after a complete value (a missing comma). Consumes nothing. In
     * {@code 10.0.0.1:8080} the {@code 0.1} follows a bad character and {@code 8080} a colon, so neither
     * qualifies; in {@code 2024-01-01 12:30:00} the {@code 12} follows an invalid value.
     */
    public static boolean memberBoundary(PsiBuilder builder, int level) {
        if (lineBreakBefore(builder)) return true;
        IElementType previous = previousSignificantToken(builder);
        return previous == null || previous == COMMA || VALUE_ENDS.contains(previous);
    }

    /**
     * True where the value of a key value may start. After its colon it may be on the next line, unless that
     * line starts with a key ({@code a:⏎b: 1}, a value still being typed). Without the colon it must be on the
     * same line and not be a key ({@code { a b: 1 }}). An invalid key counts when it starts with a bad character or
     * a bare word ({@code server.port}), not with a number ({@code 10.0.0.1:8080} is a broken value). Consumes
     * nothing. When it refuses, it adds
     * {@code <value>} to what is expected, so the parser reports the missing value.
     */
    public static boolean valueMayFollow(PsiBuilder builder, int level) {
        int keyLength = BARE_WORD_STARTS.contains(builder.getTokenType()) ? invalidWordLength(builder) : 0;
        if (keyLength == 0 && KEY_STARTS.contains(builder.getTokenType())) keyLength = 1;
        boolean atKey = keyLength > 0 && builder.lookAhead(keyLength) == COLON;
        boolean lineBreak = lineBreakBefore(builder);
        boolean mayFollow = previousSignificantToken(builder) == COLON ? !(lineBreak && atKey) : !lineBreak && !atKey;
        if (!mayFollow) addVariant(builder, "<value>");
        return mayFollow;
    }

    /**
     * Consumes a word with a character that no token takes, where a value belongs: {@code 😂}, {@code +1},
     * {@code a😂b}. The word starts with that character or with a bare word, which is no value either. A number or
     * keyword is a complete value, so a stray character after it is a missing separator instead ({@code 1;}).
     */
    public static boolean invalidValueWord(PsiBuilder builder, int level) {
        return BARE_WORD_STARTS.contains(builder.getTokenType()) && consumeInvalidWord(builder);
    }

    /**
     * Consumes a word with a character that no token takes, where a key belongs: {@code 😂}, {@code a😂},
     * {@code b.c}. A key can be a number or keyword, so the word can start with any of its tokens.
     */
    public static boolean invalidKeyWord(PsiBuilder builder, int level) {
        return consumeInvalidWord(builder);
    }

    private static boolean consumeInvalidWord(PsiBuilder builder) {
        int length = invalidWordLength(builder);
        for (int i = 0; i < length; i++) builder.advanceLexer();
        return length > 0;
    }

    /**
     * The number of tokens in the word at the current token, or 0 when it has no bad character. Nothing may
     * separate the tokens of a word, not even a comment.
     */
    private static int invalidWordLength(PsiBuilder builder) {
        builder.getTokenType(); // skips whitespace, so rawLookup(0) is the current token
        int length = 0;
        boolean bad = false;
        for (IElementType type; (type = builder.rawLookup(length)) != null && WORD_TOKENS.contains(type); length++) {
            bad |= type == TokenType.BAD_CHARACTER;
        }
        return bad ? length : 0;
    }

    /** True when the token before the current one, whitespace and comments aside, is a comma. Consumes nothing. */
    public static boolean commaBefore(PsiBuilder builder, int level) {
        return previousSignificantToken(builder) == COMMA;
    }

    /** True when whitespace or a comment separates the current token from the previous one. */
    public static boolean whitespaceBefore(PsiBuilder builder, int level) {
        builder.getTokenType();
        IElementType previous = builder.rawLookup(-1);
        return previous != null && builder.isWhitespaceOrComment(previous);
    }

    /**
     * Parses an object or array where a member should start, wrapped in an error. Recovery would otherwise
     * skip its tokens one by one and could stop at a key or closer inside it.
     */
    public static boolean strayContainer(PsiBuilder builder, int level, Parser value) {
        IElementType type = builder.getTokenType();
        if (type != LBRACE && type != LBRACKET) return false;
        PsiBuilder.Marker error = builder.mark();
        value.parse(builder, level);
        error.error(MamlBundle.message("parser.error.value.without.key"));
        return true;
    }

    private static int[] openContainers(PsiBuilder builder) {
        int[] open = builder.getUserData(OPEN_CONTAINERS);
        if (open == null) {
            open = new int[2];
            builder.putUserData(OPEN_CONTAINERS, open);
        }
        return open;
    }

    /** True when the whitespace between the previous token and the current one has a line break. */
    private static boolean lineBreakBefore(PsiBuilder builder) {
        builder.getTokenType(); // skips whitespace, so rawLookup(-1) is what precedes the current token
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

    private static IElementType previousSignificantToken(PsiBuilder builder) {
        builder.getTokenType();
        for (int i = -1; ; i--) {
            IElementType type = builder.rawLookup(i);
            if (type == null || !builder.isWhitespaceOrComment(type)) return type;
        }
    }
}
