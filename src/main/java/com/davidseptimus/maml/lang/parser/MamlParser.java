// This is a generated file. Not intended for manual editing.
package com.davidseptimus.maml.lang.parser;

import com.intellij.lang.PsiBuilder;
import com.intellij.lang.PsiBuilder.Marker;
import static com.davidseptimus.maml.lang.psi.MamlTypes.*;
import static com.davidseptimus.maml.lang.parser.MamlParserUtil.*;
import com.intellij.psi.tree.IElementType;
import com.intellij.lang.ASTNode;
import com.intellij.psi.tree.TokenSet;
import com.intellij.lang.PsiParser;
import com.intellij.lang.LightPsiParser;

@SuppressWarnings({"SimplifiableIfStatement", "UnusedAssignment"})
public class MamlParser implements PsiParser, LightPsiParser {

  public ASTNode parse(IElementType t, PsiBuilder b) {
    parseLight(t, b);
    return b.getTreeBuilt();
  }

  public void parseLight(IElementType t, PsiBuilder b) {
    boolean r;
    b = adapt_builder_(t, b, this, EXTENDS_SETS_);
    Marker m = enter_section_(b, 0, _COLLAPSE_, null);
    r = parse_root_(t, b);
    exit_section_(b, 0, m, t, r, true, TRUE_CONDITION);
  }

  protected boolean parse_root_(IElementType t, PsiBuilder b) {
    return parse_root_(t, b, 0);
  }

  static boolean parse_root_(IElementType t, PsiBuilder b, int l) {
    return mamlFile(b, l + 1);
  }

  public static final TokenSet[] EXTENDS_SETS_ = new TokenSet[] {
    create_token_set_(ARRAY, BOOLEAN_LITERAL, IDENTIFIER_LITERAL, INVALID_VALUE,
      LITERAL, NULL_LITERAL, NUMBER_LITERAL, OBJECT,
      RAW_STRING_LITERAL, STRING_LITERAL, VALUE),
  };

  /* ********************************************************** */
  // LBRACKET <<enterArray>> items? <<exitArray>> RBRACKET
  public static boolean array(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "array")) return false;
    if (!nextTokenIs(b, LBRACKET)) return false;
    boolean r, p;
    Marker m = enter_section_(b, l, _NONE_, ARRAY, null);
    r = consumeToken(b, LBRACKET);
    p = r; // pin = 1
    r = r && report_error_(b, enterArray(b, l + 1));
    r = p && report_error_(b, array_2(b, l + 1)) && r;
    r = p && report_error_(b, exitArray(b, l + 1)) && r;
    r = p && consumeToken(b, RBRACKET) && r;
    exit_section_(b, l, m, r, p, null);
    return r || p;
  }

  // items?
  private static boolean array_2(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "array_2")) return false;
    items(b, l + 1);
    return true;
  }

  /* ********************************************************** */
  // RBRACKET | <<insideObject>> RBRACE | <<eof>>
  static boolean array_end(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "array_end")) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = consumeToken(b, RBRACKET);
    if (!r) r = array_end_1(b, l + 1);
    if (!r) r = eof(b, l + 1);
    exit_section_(b, m, null, r);
    return r;
  }

  // <<insideObject>> RBRACE
  private static boolean array_end_1(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "array_end_1")) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = insideObject(b, l + 1);
    r = r && consumeToken(b, RBRACE);
    exit_section_(b, m, null, r);
    return r;
  }

  /* ********************************************************** */
  // TRUE | FALSE
  public static boolean boolean_literal(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "boolean_literal")) return false;
    if (!nextTokenIs(b, "<boolean literal>", FALSE, TRUE)) return false;
    boolean r;
    Marker m = enter_section_(b, l, _NONE_, BOOLEAN_LITERAL, "<boolean literal>");
    r = consumeToken(b, TRUE);
    if (!r) r = consumeToken(b, FALSE);
    exit_section_(b, l, m, r, false, null);
    return r;
  }

  /* ********************************************************** */
  // IDENTIFIER
  public static boolean identifier_literal(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "identifier_literal")) return false;
    if (!nextTokenIs(b, IDENTIFIER)) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = consumeToken(b, IDENTIFIER);
    exit_section_(b, m, IDENTIFIER_LITERAL, r);
    return r;
  }

  /* ********************************************************** */
  // <<invalidKeyWord>>
  public static boolean invalid_key(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "invalid_key")) return false;
    boolean r;
    Marker m = enter_section_(b, l, _NONE_, INVALID_KEY, "<invalid key>");
    r = invalidKeyWord(b, l + 1);
    exit_section_(b, l, m, r, false, null);
    return r;
  }

  /* ********************************************************** */
  // UNTERMINATED_STRING | UNTERMINATED_MULTILINE_STRING | <<invalidValueWord>>
  public static boolean invalid_value(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "invalid_value")) return false;
    boolean r;
    Marker m = enter_section_(b, l, _COLLAPSE_, INVALID_VALUE, "<invalid value>");
    r = consumeToken(b, UNTERMINATED_STRING);
    if (!r) r = consumeToken(b, UNTERMINATED_MULTILINE_STRING);
    if (!r) r = invalidValueWord(b, l + 1);
    exit_section_(b, l, m, r, false, null);
    return r;
  }

  /* ********************************************************** */
  // !array_end value item_end
  static boolean item(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "item")) return false;
    boolean r, p;
    Marker m = enter_section_(b, l, _NONE_);
    r = item_0(b, l + 1);
    p = r; // pin = 1
    r = r && report_error_(b, value(b, l + 1));
    r = p && item_end(b, l + 1) && r;
    exit_section_(b, l, m, r, p, MamlParser::item_recover);
    return r || p;
  }

  // !array_end
  private static boolean item_0(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "item_0")) return false;
    boolean r;
    Marker m = enter_section_(b, l, _NOT_);
    r = !array_end(b, l + 1);
    exit_section_(b, l, m, r, false, null);
    return r;
  }

  /* ********************************************************** */
  // &array_end | item_separator
  static boolean item_end(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "item_end")) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = item_end_0(b, l + 1);
    if (!r) r = item_separator(b, l + 1);
    exit_section_(b, m, null, r);
    return r;
  }

  // &array_end
  private static boolean item_end_0(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "item_end_0")) return false;
    boolean r;
    Marker m = enter_section_(b, l, _AND_);
    r = array_end(b, l + 1);
    exit_section_(b, l, m, r, false, null);
    return r;
  }

  /* ********************************************************** */
  // !(array_end | value_start | (<<whitespaceBefore>> | <<commaBefore>>) <<invalidValueWord>>)
  static boolean item_recover(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "item_recover")) return false;
    boolean r;
    Marker m = enter_section_(b, l, _NOT_);
    r = !item_recover_0(b, l + 1);
    exit_section_(b, l, m, r, false, null);
    return r;
  }

  // array_end | value_start | (<<whitespaceBefore>> | <<commaBefore>>) <<invalidValueWord>>
  private static boolean item_recover_0(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "item_recover_0")) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = array_end(b, l + 1);
    if (!r) r = value_start(b, l + 1);
    if (!r) r = item_recover_0_2(b, l + 1);
    exit_section_(b, m, null, r);
    return r;
  }

  // (<<whitespaceBefore>> | <<commaBefore>>) <<invalidValueWord>>
  private static boolean item_recover_0_2(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "item_recover_0_2")) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = item_recover_0_2_0(b, l + 1);
    r = r && invalidValueWord(b, l + 1);
    exit_section_(b, m, null, r);
    return r;
  }

  // <<whitespaceBefore>> | <<commaBefore>>
  private static boolean item_recover_0_2_0(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "item_recover_0_2_0")) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = whitespaceBefore(b, l + 1);
    if (!r) r = commaBefore(b, l + 1);
    exit_section_(b, m, null, r);
    return r;
  }

  /* ********************************************************** */
  // !array_end <<newlineOrComma>>
  static boolean item_separator(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "item_separator")) return false;
    boolean r, p;
    Marker m = enter_section_(b, l, _NONE_);
    r = item_separator_0(b, l + 1);
    p = r; // pin = 1
    r = r && newlineOrComma(b, l + 1);
    exit_section_(b, l, m, r, p, null);
    return r || p;
  }

  // !array_end
  private static boolean item_separator_0(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "item_separator_0")) return false;
    boolean r;
    Marker m = enter_section_(b, l, _NOT_);
    r = !array_end(b, l + 1);
    exit_section_(b, l, m, r, false, null);
    return r;
  }

  /* ********************************************************** */
  // item+
  static boolean items(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "items")) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = item(b, l + 1);
    while (r) {
      int c = current_position_(b);
      if (!item(b, l + 1)) break;
      if (!empty_element_parsed_guard_(b, "items", c)) break;
    }
    exit_section_(b, m, null, r);
    return r;
  }

  /* ********************************************************** */
  // STRING | IDENTIFIER | NUMBER | TRUE | FALSE | NULL | UNTERMINATED_STRING
  public static boolean key(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "key")) return false;
    boolean r;
    Marker m = enter_section_(b, l, _NONE_, KEY, "<key>");
    r = consumeToken(b, STRING);
    if (!r) r = consumeToken(b, IDENTIFIER);
    if (!r) r = consumeToken(b, NUMBER);
    if (!r) r = consumeToken(b, TRUE);
    if (!r) r = consumeToken(b, FALSE);
    if (!r) r = consumeToken(b, NULL);
    if (!r) r = consumeToken(b, UNTERMINATED_STRING);
    exit_section_(b, l, m, r, false, null);
    return r;
  }

  /* ********************************************************** */
  // (invalid_key | key) COLON key_value_value
  public static boolean key_value(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "key_value")) return false;
    boolean r, p;
    Marker m = enter_section_(b, l, _NONE_, KEY_VALUE, "<key value>");
    r = key_value_0(b, l + 1);
    p = r; // pin = 1
    r = r && report_error_(b, consumeToken(b, COLON));
    r = p && key_value_value(b, l + 1) && r;
    exit_section_(b, l, m, r, p, null);
    return r || p;
  }

  // invalid_key | key
  private static boolean key_value_0(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "key_value_0")) return false;
    boolean r;
    r = invalid_key(b, l + 1);
    if (!r) r = key(b, l + 1);
    return r;
  }

  /* ********************************************************** */
  // <<valueMayFollow>> value
  static boolean key_value_value(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "key_value_value")) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = valueMayFollow(b, l + 1);
    r = r && value(b, l + 1);
    exit_section_(b, m, null, r);
    return r;
  }

  /* ********************************************************** */
  // string_literal | raw_string_literal | number_literal | boolean_literal | null_literal | identifier_literal
  public static boolean literal(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "literal")) return false;
    boolean r;
    Marker m = enter_section_(b, l, _COLLAPSE_, LITERAL, "<literal>");
    r = string_literal(b, l + 1);
    if (!r) r = raw_string_literal(b, l + 1);
    if (!r) r = number_literal(b, l + 1);
    if (!r) r = boolean_literal(b, l + 1);
    if (!r) r = null_literal(b, l + 1);
    if (!r) r = identifier_literal(b, l + 1);
    exit_section_(b, l, m, r, false, null);
    return r;
  }

  /* ********************************************************** */
  // value?
  static boolean mamlFile(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "mamlFile")) return false;
    value(b, l + 1);
    return true;
  }

  /* ********************************************************** */
  // !object_end (key_value | <<strayContainer value>>) member_end
  static boolean member(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "member")) return false;
    boolean r, p;
    Marker m = enter_section_(b, l, _NONE_);
    r = member_0(b, l + 1);
    p = r; // pin = 1
    r = r && report_error_(b, member_1(b, l + 1));
    r = p && member_end(b, l + 1) && r;
    exit_section_(b, l, m, r, p, MamlParser::member_recover);
    return r || p;
  }

  // !object_end
  private static boolean member_0(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "member_0")) return false;
    boolean r;
    Marker m = enter_section_(b, l, _NOT_);
    r = !object_end(b, l + 1);
    exit_section_(b, l, m, r, false, null);
    return r;
  }

  // key_value | <<strayContainer value>>
  private static boolean member_1(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "member_1")) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = key_value(b, l + 1);
    if (!r) r = strayContainer(b, l + 1, MamlParser::value);
    exit_section_(b, m, null, r);
    return r;
  }

  /* ********************************************************** */
  // &object_end | member_separator
  static boolean member_end(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "member_end")) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = member_end_0(b, l + 1);
    if (!r) r = member_separator(b, l + 1);
    exit_section_(b, m, null, r);
    return r;
  }

  // &object_end
  private static boolean member_end_0(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "member_end_0")) return false;
    boolean r;
    Marker m = enter_section_(b, l, _AND_);
    r = object_end(b, l + 1);
    exit_section_(b, l, m, r, false, null);
    return r;
  }

  /* ********************************************************** */
  // !(object_end | LBRACE | LBRACKET | <<memberBoundary>> string_key_start | <<whitespaceBefore>> string_key_start COLON | <<memberBoundary>> (NUMBER | TRUE | FALSE | NULL) COLON | (<<whitespaceBefore>> | <<commaBefore>>) <<invalidValueWord>> COLON | <<memberBoundary>> (<<whitespaceBefore>> | <<commaBefore>>) invalid_key COLON)
  static boolean member_recover(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "member_recover")) return false;
    boolean r;
    Marker m = enter_section_(b, l, _NOT_);
    r = !member_recover_0(b, l + 1);
    exit_section_(b, l, m, r, false, null);
    return r;
  }

  // object_end | LBRACE | LBRACKET | <<memberBoundary>> string_key_start | <<whitespaceBefore>> string_key_start COLON | <<memberBoundary>> (NUMBER | TRUE | FALSE | NULL) COLON | (<<whitespaceBefore>> | <<commaBefore>>) <<invalidValueWord>> COLON | <<memberBoundary>> (<<whitespaceBefore>> | <<commaBefore>>) invalid_key COLON
  private static boolean member_recover_0(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "member_recover_0")) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = object_end(b, l + 1);
    if (!r) r = consumeToken(b, LBRACE);
    if (!r) r = consumeToken(b, LBRACKET);
    if (!r) r = member_recover_0_3(b, l + 1);
    if (!r) r = member_recover_0_4(b, l + 1);
    if (!r) r = member_recover_0_5(b, l + 1);
    if (!r) r = member_recover_0_6(b, l + 1);
    if (!r) r = member_recover_0_7(b, l + 1);
    exit_section_(b, m, null, r);
    return r;
  }

  // <<memberBoundary>> string_key_start
  private static boolean member_recover_0_3(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "member_recover_0_3")) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = memberBoundary(b, l + 1);
    r = r && string_key_start(b, l + 1);
    exit_section_(b, m, null, r);
    return r;
  }

  // <<whitespaceBefore>> string_key_start COLON
  private static boolean member_recover_0_4(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "member_recover_0_4")) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = whitespaceBefore(b, l + 1);
    r = r && string_key_start(b, l + 1);
    r = r && consumeToken(b, COLON);
    exit_section_(b, m, null, r);
    return r;
  }

  // <<memberBoundary>> (NUMBER | TRUE | FALSE | NULL) COLON
  private static boolean member_recover_0_5(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "member_recover_0_5")) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = memberBoundary(b, l + 1);
    r = r && member_recover_0_5_1(b, l + 1);
    r = r && consumeToken(b, COLON);
    exit_section_(b, m, null, r);
    return r;
  }

  // NUMBER | TRUE | FALSE | NULL
  private static boolean member_recover_0_5_1(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "member_recover_0_5_1")) return false;
    boolean r;
    r = consumeToken(b, NUMBER);
    if (!r) r = consumeToken(b, TRUE);
    if (!r) r = consumeToken(b, FALSE);
    if (!r) r = consumeToken(b, NULL);
    return r;
  }

  // (<<whitespaceBefore>> | <<commaBefore>>) <<invalidValueWord>> COLON
  private static boolean member_recover_0_6(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "member_recover_0_6")) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = member_recover_0_6_0(b, l + 1);
    r = r && invalidValueWord(b, l + 1);
    r = r && consumeToken(b, COLON);
    exit_section_(b, m, null, r);
    return r;
  }

  // <<whitespaceBefore>> | <<commaBefore>>
  private static boolean member_recover_0_6_0(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "member_recover_0_6_0")) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = whitespaceBefore(b, l + 1);
    if (!r) r = commaBefore(b, l + 1);
    exit_section_(b, m, null, r);
    return r;
  }

  // <<memberBoundary>> (<<whitespaceBefore>> | <<commaBefore>>) invalid_key COLON
  private static boolean member_recover_0_7(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "member_recover_0_7")) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = memberBoundary(b, l + 1);
    r = r && member_recover_0_7_1(b, l + 1);
    r = r && invalid_key(b, l + 1);
    r = r && consumeToken(b, COLON);
    exit_section_(b, m, null, r);
    return r;
  }

  // <<whitespaceBefore>> | <<commaBefore>>
  private static boolean member_recover_0_7_1(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "member_recover_0_7_1")) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = whitespaceBefore(b, l + 1);
    if (!r) r = commaBefore(b, l + 1);
    exit_section_(b, m, null, r);
    return r;
  }

  /* ********************************************************** */
  // !object_end <<newlineOrComma>>
  static boolean member_separator(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "member_separator")) return false;
    boolean r, p;
    Marker m = enter_section_(b, l, _NONE_);
    r = member_separator_0(b, l + 1);
    p = r; // pin = 1
    r = r && newlineOrComma(b, l + 1);
    exit_section_(b, l, m, r, p, null);
    return r || p;
  }

  // !object_end
  private static boolean member_separator_0(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "member_separator_0")) return false;
    boolean r;
    Marker m = enter_section_(b, l, _NOT_);
    r = !object_end(b, l + 1);
    exit_section_(b, l, m, r, false, null);
    return r;
  }

  /* ********************************************************** */
  // member+
  static boolean members(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "members")) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = member(b, l + 1);
    while (r) {
      int c = current_position_(b);
      if (!member(b, l + 1)) break;
      if (!empty_element_parsed_guard_(b, "members", c)) break;
    }
    exit_section_(b, m, null, r);
    return r;
  }

  /* ********************************************************** */
  // NULL
  public static boolean null_literal(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "null_literal")) return false;
    if (!nextTokenIs(b, NULL)) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = consumeToken(b, NULL);
    exit_section_(b, m, NULL_LITERAL, r);
    return r;
  }

  /* ********************************************************** */
  // NUMBER
  public static boolean number_literal(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "number_literal")) return false;
    if (!nextTokenIs(b, NUMBER)) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = consumeToken(b, NUMBER);
    exit_section_(b, m, NUMBER_LITERAL, r);
    return r;
  }

  /* ********************************************************** */
  // LBRACE <<enterObject>> members? <<exitObject>> RBRACE
  public static boolean object(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "object")) return false;
    if (!nextTokenIs(b, LBRACE)) return false;
    boolean r, p;
    Marker m = enter_section_(b, l, _NONE_, OBJECT, null);
    r = consumeToken(b, LBRACE);
    p = r; // pin = 1
    r = r && report_error_(b, enterObject(b, l + 1));
    r = p && report_error_(b, object_2(b, l + 1)) && r;
    r = p && report_error_(b, exitObject(b, l + 1)) && r;
    r = p && consumeToken(b, RBRACE) && r;
    exit_section_(b, l, m, r, p, null);
    return r || p;
  }

  // members?
  private static boolean object_2(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "object_2")) return false;
    members(b, l + 1);
    return true;
  }

  /* ********************************************************** */
  // RBRACE | <<insideArray>> RBRACKET | <<eof>>
  static boolean object_end(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "object_end")) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = consumeToken(b, RBRACE);
    if (!r) r = object_end_1(b, l + 1);
    if (!r) r = eof(b, l + 1);
    exit_section_(b, m, null, r);
    return r;
  }

  // <<insideArray>> RBRACKET
  private static boolean object_end_1(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "object_end_1")) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = insideArray(b, l + 1);
    r = r && consumeToken(b, RBRACKET);
    exit_section_(b, m, null, r);
    return r;
  }

  /* ********************************************************** */
  // MULTILINE_STRING
  public static boolean raw_string_literal(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "raw_string_literal")) return false;
    if (!nextTokenIs(b, MULTILINE_STRING)) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = consumeToken(b, MULTILINE_STRING);
    exit_section_(b, m, RAW_STRING_LITERAL, r);
    return r;
  }

  /* ********************************************************** */
  // STRING | IDENTIFIER | UNTERMINATED_STRING
  static boolean string_key_start(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "string_key_start")) return false;
    boolean r;
    r = consumeToken(b, STRING);
    if (!r) r = consumeToken(b, IDENTIFIER);
    if (!r) r = consumeToken(b, UNTERMINATED_STRING);
    return r;
  }

  /* ********************************************************** */
  // STRING
  public static boolean string_literal(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "string_literal")) return false;
    if (!nextTokenIs(b, STRING)) return false;
    boolean r;
    Marker m = enter_section_(b);
    r = consumeToken(b, STRING);
    exit_section_(b, m, STRING_LITERAL, r);
    return r;
  }

  /* ********************************************************** */
  // object | array | invalid_value | literal
  public static boolean value(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "value")) return false;
    boolean r;
    Marker m = enter_section_(b, l, _COLLAPSE_, VALUE, "<value>");
    r = object(b, l + 1);
    if (!r) r = array(b, l + 1);
    if (!r) r = invalid_value(b, l + 1);
    if (!r) r = literal(b, l + 1);
    exit_section_(b, l, m, r, false, null);
    return r;
  }

  /* ********************************************************** */
  // LBRACE | LBRACKET | STRING | MULTILINE_STRING | NUMBER | TRUE | FALSE | NULL | IDENTIFIER | UNTERMINATED_STRING | UNTERMINATED_MULTILINE_STRING
  static boolean value_start(PsiBuilder b, int l) {
    if (!recursion_guard_(b, l, "value_start")) return false;
    boolean r;
    r = consumeToken(b, LBRACE);
    if (!r) r = consumeToken(b, LBRACKET);
    if (!r) r = consumeToken(b, STRING);
    if (!r) r = consumeToken(b, MULTILINE_STRING);
    if (!r) r = consumeToken(b, NUMBER);
    if (!r) r = consumeToken(b, TRUE);
    if (!r) r = consumeToken(b, FALSE);
    if (!r) r = consumeToken(b, NULL);
    if (!r) r = consumeToken(b, IDENTIFIER);
    if (!r) r = consumeToken(b, UNTERMINATED_STRING);
    if (!r) r = consumeToken(b, UNTERMINATED_MULTILINE_STRING);
    return r;
  }

}
