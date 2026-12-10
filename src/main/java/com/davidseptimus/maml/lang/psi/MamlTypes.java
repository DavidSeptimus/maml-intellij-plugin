// This is a generated file. Not intended for manual editing.
package com.davidseptimus.maml.lang.psi;

import com.intellij.psi.tree.IElementType;
import com.intellij.psi.PsiElement;
import com.intellij.lang.ASTNode;
import com.davidseptimus.maml.lang.psi.impl.*;

public interface MamlTypes {

  IElementType ARRAY = new MamlElementType("ARRAY");
  IElementType BOOLEAN_LITERAL = new MamlElementType("BOOLEAN_LITERAL");
  IElementType IDENTIFIER_LITERAL = new MamlElementType("IDENTIFIER_LITERAL");
  IElementType INVALID_KEY = new MamlElementType("INVALID_KEY");
  IElementType INVALID_VALUE = new MamlElementType("INVALID_VALUE");
  IElementType KEY = new MamlElementType("KEY");
  IElementType KEY_VALUE = new MamlElementType("KEY_VALUE");
  IElementType LITERAL = new MamlElementType("LITERAL");
  IElementType NULL_LITERAL = new MamlElementType("NULL_LITERAL");
  IElementType NUMBER_LITERAL = new MamlElementType("NUMBER_LITERAL");
  IElementType OBJECT = new MamlElementType("OBJECT");
  IElementType RAW_STRING_LITERAL = new MamlElementType("RAW_STRING_LITERAL");
  IElementType STRING_LITERAL = new MamlElementType("STRING_LITERAL");
  IElementType VALUE = new MamlElementType("VALUE");

  IElementType COLON = new MamlTokenType(":");
  IElementType COMMA = new MamlTokenType(",");
  IElementType COMMENT = new MamlTokenType("COMMENT");
  IElementType FALSE = new MamlTokenType("false");
  IElementType IDENTIFIER = new MamlTokenType("IDENTIFIER");
  IElementType LBRACE = new MamlTokenType("{");
  IElementType LBRACKET = new MamlTokenType("[");
  IElementType MULTILINE_STRING = new MamlTokenType("MULTILINE_STRING");
  IElementType NULL = new MamlTokenType("null");
  IElementType NUMBER = new MamlTokenType("NUMBER");
  IElementType RBRACE = new MamlTokenType("}");
  IElementType RBRACKET = new MamlTokenType("]");
  IElementType STRING = new MamlTokenType("STRING");
  IElementType TRUE = new MamlTokenType("true");
  IElementType UNTERMINATED_MULTILINE_STRING = new MamlTokenType("UNTERMINATED_MULTILINE_STRING");
  IElementType UNTERMINATED_STRING = new MamlTokenType("UNTERMINATED_STRING");

  class Factory {
    public static PsiElement createElement(ASTNode node) {
      IElementType type = node.getElementType();
      if (type == ARRAY) {
        return new MamlArrayImpl(node);
      }
      else if (type == BOOLEAN_LITERAL) {
        return new MamlBooleanLiteralImpl(node);
      }
      else if (type == IDENTIFIER_LITERAL) {
        return new MamlIdentifierLiteralImpl(node);
      }
      else if (type == INVALID_KEY) {
        return new MamlInvalidKeyImpl(node);
      }
      else if (type == INVALID_VALUE) {
        return new MamlInvalidValueImpl(node);
      }
      else if (type == KEY) {
        return new MamlKeyImpl(node);
      }
      else if (type == KEY_VALUE) {
        return new MamlKeyValueImpl(node);
      }
      else if (type == NULL_LITERAL) {
        return new MamlNullLiteralImpl(node);
      }
      else if (type == NUMBER_LITERAL) {
        return new MamlNumberLiteralImpl(node);
      }
      else if (type == OBJECT) {
        return new MamlObjectImpl(node);
      }
      else if (type == RAW_STRING_LITERAL) {
        return new MamlRawStringLiteralImpl(node);
      }
      else if (type == STRING_LITERAL) {
        return new MamlStringLiteralImpl(node);
      }
      throw new AssertionError("Unknown element type: " + type);
    }
  }
}
