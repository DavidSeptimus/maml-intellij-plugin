package com.davidseptimus.maml.completion

import com.davidseptimus.maml.MamlBundle
import com.davidseptimus.maml.formatter.MamlCodeStyleSettings
import com.davidseptimus.maml.lang.MamlIdentifiers
import com.davidseptimus.maml.lang.psi.*
import com.davidseptimus.maml.settings.MamlSettings
import com.davidseptimus.maml.util.MamlStringUtil
import com.intellij.application.options.CodeStyle
import com.intellij.codeInsight.completion.*
import com.intellij.codeInsight.lookup.LookupElement
import com.intellij.codeInsight.lookup.LookupElementBuilder
import com.intellij.openapi.project.DumbAware
import com.intellij.patterns.PlatformPatterns
import com.intellij.psi.PsiElement
import com.intellij.psi.impl.source.tree.LeafPsiElement
import com.intellij.psi.util.CachedValueProvider
import com.intellij.psi.util.CachedValuesManager
import com.intellij.psi.util.PsiModificationTracker
import com.intellij.psi.util.parentOfType
import com.intellij.util.ProcessingContext
import com.intellij.util.text.CharArrayUtil

private const val fakeString = "IntellijIdeaRulezzz"

/**
 * Provides completion suggestions for known keys in the current file.
 * Collects all keys that appear in the file and suggests them when typing a new key.
 */
class MamlKnownKeysCompletionContributor : CompletionContributor(), DumbAware {
    init {
        val provider = KnownKeysCompletionProvider()

        // Support completion for identifier keys (unquoted)
        extend(
            CompletionType.BASIC,
            PlatformPatterns.psiElement().withElementType(MamlTypes.IDENTIFIER)
                .and(PlatformPatterns.psiElement().withParent(MamlKey::class.java)),
            provider
        )

        // Support completion for string keys (quoted)
        extend(
            CompletionType.BASIC,
            PlatformPatterns.psiElement().withElementType(MamlTypes.STRING)
                .and(PlatformPatterns.psiElement().withParent(MamlKey::class.java)),
            provider
        )

        extend(
            CompletionType.BASIC,
            PlatformPatterns.psiElement().withElementType(MamlTypes.UNTERMINATED_STRING).and(
                PlatformPatterns.psiElement().withParent(
                    MamlKey::class.java
                )
            ),
            provider
        )
    }

    private class KnownKeysCompletionProvider : CompletionProvider<CompletionParameters>() {
        override fun addCompletions(
            parameters: CompletionParameters,
            context: ProcessingContext,
            result: CompletionResultSet
        ) {
            if (!MamlSettings.getInstance().enableKnownKeysCompletion) return

            val position = parameters.position
            val file = parameters.originalFile

            // Collect all keys with their occurrence counts
            val keyOccurrences = CachedValuesManager.getCachedValue(file) {
                val occurrences = mutableMapOf<String, Int>()

                file.accept(object : MamlRecursiveElementVisitor() {
                    override fun visitElement(element: PsiElement) {
                        if (element is MamlKey && element.isNameKnown) {
                            occurrences[element.name] = (occurrences[element.name] ?: 0) + 1
                        }
                        super.visitElement(element)
                    }
                })

                CachedValueProvider.Result.create(occurrences, PsiModificationTracker.MODIFICATION_COUNT)
            }

            // Get existing keys in the current object. A key whose name is not known stands for no name, so it hides
            // no known key, as it counts for none above.
            val currentObject = position.parentOfType<MamlObject>()
            val existingKeys = MamlPsiUtil.propertyKeys(currentObject).filter { it.isNameKnown }.map { it.name }.toSet()

            // Get the current key being edited
            val currentKey = position.parentOfType<MamlKey>()
            val currentKeyName = currentKey?.takeIf { it.isNameKnown }?.name?.replace("${fakeString}\\s*$".toRegex(), "")

            // Determine which keys to exclude from suggestions
            val keysToExclude = mutableSetOf<String>()
            keysToExclude.addAll(existingKeys)

            // If current key name appears only once in the file, exclude it
            if (currentKeyName != null && keyOccurrences[currentKeyName] == 1) {
                keysToExclude.add(currentKeyName)
            }

            // Filter available keys
            val availableKeys = keyOccurrences.keys - keysToExclude

            // Add completion items for each available key
            // Key names are decoded; the lookup string is the escaped form, which is what is typed inside quotes.
            // Typed unquoted, a name stays unquoted only where it parses as a key: the colon is added if missing.
            for (key in availableKeys.sorted()) {
                val escaped = MamlStringUtil.escape(key)
                val unquoted = currentKey != null && MamlIdentifiers.unquotedKeyTokenType(key, currentKey, hasColon = true) != null
                result.addElement(
                    LookupElementBuilder.create(escaped)
                        .withTypeText(MamlBundle.message("completion.type.known.key"))
                        .withInsertHandler(QuoteAwareInsertHandler(if (unquoted) key else "\"$escaped\""))
                )
            }
        }
    }
}

/**
 * Insert handler that prevents double-quotes when completing quoted keys.
 * Also adds colon with appropriate spacing based on code style settings.
 *
 * Handles cases like:
 * - "he<caret>" -> "hello" instead of ""hello""
 * - "he<caret> -> "hello" (adds closing quote for unclosed strings, and keeps the rest of the line)
 * - Adds colon + spacing when completing a new key
 * - Doesn't add colon if one already exists (when modifying existing key-value pair)
 *
 * [unquotedKeyText] is the key as written where it was typed without quotes: the name, or the name in quotes.
 */
private class QuoteAwareInsertHandler(private val unquotedKeyText: String) : InsertHandler<LookupElement> {
    override fun handleInsert(context: InsertionContext, item: LookupElement) {
        val editor = context.editor
        val document = editor.document
        // Get code style settings
        val mamlSettings = CodeStyle.getCustomSettings(context.file, MamlCodeStyleSettings::class.java)

        // The token at the start of the inserted name. Unquoted, the name may no longer lex as a key
        // (`true`, `123`, `my key`), so only quoted tokens are matched by type.
        val tokenNode = context.file.findElementAt(context.startOffset)

        if (tokenNode is LeafPsiElement) {
            val tokenStartOffset = tokenNode.textRange.startOffset
            val tokenEndOffset = tokenNode.textRange.endOffset
            var finalCaretOffset: Int

            when {
                // Case 1: Properly closed quoted string "hello"
                tokenNode.elementType == MamlTypes.STRING -> {
                    // Replace only the content inside the quotes
                    val quoteStartOffset = tokenStartOffset + 1
                    val quoteEndOffset = tokenEndOffset - 1

                    document.replaceString(quoteStartOffset, quoteEndOffset, item.lookupString)
                    finalCaretOffset = quoteStartOffset + item.lookupString.length + 1
                }

                // Case 2: Unterminated string "hello. The token runs to the end of the line, so only the text typed
                // before the caret and the rest of an identifier the caret was inside are replaced.
                tokenNode.elementType == MamlTypes.UNTERMINATED_STRING -> {
                    val quoteStartOffset = tokenStartOffset + 1
                    val identifierEnd = context.offsetMap.getOffset(CompletionInitializationContext.IDENTIFIER_END_OFFSET)
                    document.replaceString(quoteStartOffset, maxOf(context.tailOffset, identifierEnd), item.lookupString)
                    // Add the closing quote
                    document.insertString(quoteStartOffset + item.lookupString.length, "\"")
                    finalCaretOffset = quoteStartOffset + item.lookupString.length + 1
                }

                // Case 3: Unquoted key. The lookup string is already in the document; the rest of an
                // identifier the caret was inside (kept when completing with Enter) is replaced too.
                else -> {
                    val keyText = unquotedKeyText
                    val identifierEnd = context.offsetMap.getOffset(CompletionInitializationContext.IDENTIFIER_END_OFFSET)
                    document.replaceString(context.startOffset, maxOf(context.tailOffset, identifierEnd), keyText)
                    finalCaretOffset = context.startOffset + keyText.length
                }
            }

            val chars = document.charsSequence
            val next = CharArrayUtil.shiftForward(chars, finalCaretOffset, " \t\r\n")
            val hasExistingColon = next < chars.length && chars[next] == ':'

            if (!hasExistingColon) {
                // Add colon with spacing based on preferences
                val colonString = buildString {
                    if (mamlSettings.SPACE_BEFORE_COLON) append(" ")
                    append(":")
                    if (mamlSettings.SPACE_AFTER_COLON) append(" ")
                }

                document.insertString(finalCaretOffset, colonString)
                finalCaretOffset += colonString.length
            }

            editor.caretModel.moveToOffset(finalCaretOffset)
        }
    }
}
