package com.davidseptimus.maml.lang;

import com.intellij.psi.tree.IElementType;
import com.intellij.lexer.FlexLexer;
import com.intellij.psi.tree.IElementType;

import static com.intellij.psi.TokenType.BAD_CHARACTER;
import static com.intellij.psi.TokenType.WHITE_SPACE;
import static com.davidseptimus.maml.lang.psi.MamlTypes.*;

%%

%{
  public MamlLexer() {
    this((java.io.Reader)null);
  }
%}

%public
%class MamlLexer
%implements FlexLexer
%function advance
%type IElementType
%unicode

// One token per run of blanks and line breaks, so a gap is a single WHITE_SPACE leaf
WS=[ \t\r\n]+

// String characters - excluding backslash and quote
STRING_CHAR=[^\\\"\u0000-\u001F]
// Accept any escape sequence (validation happens in annotator/inspection)
ESCAPE_SEQ=\\.

// Raw string content: anything but three quotes in a row. Raw strings have no escapes.
ML_CHAR=[^\"]|\"[^\"]|\"\"[^\"]

// Numbers
DIGIT=[0-9]
ONENINE=[1-9]
INTEGER=0|{ONENINE}{DIGIT}*
FRACTION=\.{DIGIT}+
EXPONENT=[eE][+-]?{DIGIT}+
NUMBER=-?{INTEGER}{FRACTION}?{EXPONENT}?

// Identifier - alphanumeric, dash, underscore
IDENTIFIER=[a-zA-Z0-9_-]+

// Comment - hash to end of line
COMMENT=#[^\r\n]*

%%
<YYINITIAL> {
  {WS}                     { return WHITE_SPACE; }

  // Comments
  {COMMENT}                { return COMMENT; }

  // Structural tokens
  "{"                      { return LBRACE; }
  "}"                      { return RBRACE; }
  "["                      { return LBRACKET; }
  "]"                      { return RBRACKET; }
  ":"                      { return COLON; }
  ","                      { return COMMA; }

  // Literal values
  "true"                   { return TRUE; }
  "false"                  { return FALSE; }
  "null"                   { return NULL; }

  // Multiline string (must come before regular string)
  \"\"\"({ML_CHAR})*\"\"\" { return MULTILINE_STRING; }

  // Unterminated multiline string: runs to EOF, including one or two quotes right before it
  // (reported by MamlInvalidValueAnnotator)
  \"\"\"({ML_CHAR})*\"{0,2} { return UNTERMINATED_MULTILINE_STRING; }

  // Regular string
  \"({STRING_CHAR}|{ESCAPE_SEQ})*\" { return STRING; }

  // Unterminated string (stops at newline or EOF instead of consuming rest of file)
  \"({STRING_CHAR}|{ESCAPE_SEQ})* { return UNTERMINATED_STRING; }

  // Number
  {NUMBER}                 { return NUMBER; }

  // Identifier (unquoted key)
  {IDENTIFIER}             { return IDENTIFIER; }

}

[^] { return BAD_CHARACTER; }
