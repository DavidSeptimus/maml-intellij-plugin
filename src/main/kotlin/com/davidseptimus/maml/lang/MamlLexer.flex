package com.davidseptimus.maml.lang;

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

// String characters - excluding backslash, quote, control characters and DEL
STRING_CHAR=[^\\\"\u0000-\u001F\u007F]
// A control character other than a line break, or DEL, is not allowed in a string either, but it stays
// inside the string token so that the string keeps its closing quote. MamlStringEscapeAnnotator reports it.
STRING_CONTROL_CHAR=[\u0000-\u0009\u000B\u000C\u000E-\u001F\u007F]
// Accept any escape sequence (validation happens in annotator/inspection). Any character but a line break may
// follow the backslash: JFlex's '.' also leaves out U+000B, U+000C, U+0085, U+2028 and U+2029.
ESCAPE_SEQ=\\[^\r\n]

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
  \"({STRING_CHAR}|{STRING_CONTROL_CHAR}|{ESCAPE_SEQ})*\" { return STRING; }

  // Unterminated string (stops at newline or EOF instead of consuming rest of file)
  \"({STRING_CHAR}|{STRING_CONTROL_CHAR}|{ESCAPE_SEQ})* { return UNTERMINATED_STRING; }

  // Number
  {NUMBER}                 { return NUMBER; }

  // Identifier (unquoted key)
  {IDENTIFIER}             { return IDENTIFIER; }

}

[^] { return BAD_CHARACTER; }
