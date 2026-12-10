// This is a generated file. Not intended for manual editing.
package com.davidseptimus.maml.lang.psi;

import org.jetbrains.annotations.*;
import com.intellij.psi.PsiElementVisitor;
import com.intellij.psi.PsiElement;

public class MamlVisitor extends PsiElementVisitor {

  public void visitArray(@NotNull MamlArray o) {
    visitContainer(o);
  }

  public void visitBooleanLiteral(@NotNull MamlBooleanLiteral o) {
    visitLiteral(o);
  }

  public void visitContainer(@NotNull MamlContainer o) {
    visitValue(o);
  }

  public void visitIdentifierLiteral(@NotNull MamlIdentifierLiteral o) {
    visitLiteral(o);
  }

  public void visitInvalidKey(@NotNull MamlInvalidKey o) {
    visitPsiElement(o);
  }

  public void visitInvalidValue(@NotNull MamlInvalidValue o) {
    visitValue(o);
  }

  public void visitKey(@NotNull MamlKey o) {
    visitNamedElement(o);
  }

  public void visitKeyValue(@NotNull MamlKeyValue o) {
    visitPsiElement(o);
  }

  public void visitLiteral(@NotNull MamlLiteral o) {
    visitValue(o);
  }

  public void visitNullLiteral(@NotNull MamlNullLiteral o) {
    visitLiteral(o);
  }

  public void visitNumberLiteral(@NotNull MamlNumberLiteral o) {
    visitLiteral(o);
  }

  public void visitObject(@NotNull MamlObject o) {
    visitContainer(o);
  }

  public void visitRawStringLiteral(@NotNull MamlRawStringLiteral o) {
    visitLiteral(o);
  }

  public void visitStringLiteral(@NotNull MamlStringLiteral o) {
    visitLiteral(o);
  }

  public void visitValue(@NotNull MamlValue o) {
    visitValueElement(o);
  }

  public void visitNamedElement(@NotNull MamlNamedElement o) {
    visitPsiElement(o);
  }

  public void visitValueElement(@NotNull MamlValueElement o) {
    visitPsiElement(o);
  }

  public void visitPsiElement(@NotNull PsiElement o) {
    visitElement(o);
  }

}
