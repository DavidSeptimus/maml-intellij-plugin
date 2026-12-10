package com.davidseptimus.maml.lang.parser;

import com.davidseptimus.maml.MamlBundle;
import com.intellij.lang.PsiBuilder;
import com.intellij.lang.parser.GeneratedParserUtilBase;
import com.intellij.openapi.util.Key;
import com.intellij.psi.TokenType;
import com.intellij.psi.tree.IElementType;
import com.intellij.psi.tree.TokenSet;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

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

    /** The closers the open objects and arrays still need, outermost first. */
    private static final Key<List<IElementType>> OPEN_CONTAINERS = Key.create("MamlParserUtil.OPEN_CONTAINERS");

    /** The last {@link #closesEnclosing} answer: {@code [token index, open containers, 1 if it closes]}. */
    private static final Key<int[]> LAST_CLOSER_DECISION = Key.create("MamlParserUtil.LAST_CLOSER_DECISION");

    /** Counts an object as open until {@link #exitObject}. Always true. */
    public static boolean enterObject(PsiBuilder builder, int level) {
        openContainers(builder).add(RBRACE);
        return true;
    }

    public static boolean exitObject(PsiBuilder builder, int level) {
        List<IElementType> open = openContainers(builder);
        open.remove(open.size() - 1);
        return true;
    }

    /** Counts an array as open until {@link #exitArray}. Always true. */
    public static boolean enterArray(PsiBuilder builder, int level) {
        openContainers(builder).add(RBRACKET);
        return true;
    }

    public static boolean exitArray(PsiBuilder builder, int level) {
        List<IElementType> open = openContainers(builder);
        open.remove(open.size() - 1);
        return true;
    }

    /** True when the current {@code ']'} closes an enclosing array rather than being a stray. Consumes nothing. */
    public static boolean closesEnclosingArray(PsiBuilder builder, int level) {
        return closesEnclosing(builder, RBRACKET);
    }

    /** True when the current {@code '}'} closes an enclosing object rather than being a stray. Consumes nothing. */
    public static boolean closesEnclosingObject(PsiBuilder builder, int level) {
        return closesEnclosing(builder, RBRACE);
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
     * same line and not be a key ({@code { a b: 1 }}). Consumes nothing. When it refuses, it adds
     * {@code <value>} to what is expected, so the parser reports the missing value.
     */
    public static boolean valueMayFollow(PsiBuilder builder, int level) {
        boolean atKey = KEY_STARTS.contains(builder.getTokenType()) && builder.lookAhead(1) == COLON;
        boolean lineBreak = lineBreakBefore(builder);
        boolean mayFollow = previousSignificantToken(builder) == COLON ? !(lineBreak && atKey) : !lineBreak && !atKey;
        if (!mayFollow) addVariant(builder, "<value>");
        return mayFollow;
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

    /**
     * Whether the current {@code closer} closes the nearest enclosing container of its kind, leaving the
     * containers inside that one unclosed. With none open it is a stray. Otherwise it is a stray only when
     * the unmatched closers after it are exactly the ones every open container still needs
     * ({@code [ { tags: [1, 2]] name: "x" } ]}): then it only makes sense as an extra one. In any other
     * case it closes, which keeps the file's tail in the enclosing containers.
     */
    private static boolean closesEnclosing(PsiBuilder builder, IElementType closer) {
        if (builder.getTokenType() != closer) return false;
        List<IElementType> open = openContainers(builder);
        if (!open.contains(closer)) return false;
        int index = builder.rawTokenIndex();
        int[] last = builder.getUserData(LAST_CLOSER_DECISION);
        if (last != null && last[0] == index && last[1] == open.size()) return last[2] == 1;

        List<IElementType> stillNeeded = new ArrayList<>(open);
        Collections.reverse(stillNeeded);
        boolean closes = !unmatchedClosersAhead(builder, stillNeeded.size()).equals(stillNeeded);
        builder.putUserData(LAST_CLOSER_DECISION, new int[]{index, open.size(), closes ? 1 : 0});
        return closes;
    }

    /**
     * The closers after the current token that match no opener after it, in order. A closer also closes any
     * container opened inside the one it matches. Stops once there are more than {@code limit}.
     */
    private static List<IElementType> unmatchedClosersAhead(PsiBuilder builder, int limit) {
        List<IElementType> unmatched = new ArrayList<>();
        List<IElementType> nested = new ArrayList<>();
        for (int i = 1; ; i++) {
            IElementType type = builder.rawLookup(i);
            if (type == null || unmatched.size() > limit) return unmatched;
            if (type == LBRACE) nested.add(RBRACE);
            else if (type == LBRACKET) nested.add(RBRACKET);
            else if (type == RBRACE || type == RBRACKET) {
                int match = nested.lastIndexOf(type);
                if (match >= 0) nested.subList(match, nested.size()).clear();
                else unmatched.add(type);
            }
        }
    }

    private static List<IElementType> openContainers(PsiBuilder builder) {
        List<IElementType> open = builder.getUserData(OPEN_CONTAINERS);
        if (open == null) {
            open = new ArrayList<>();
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
