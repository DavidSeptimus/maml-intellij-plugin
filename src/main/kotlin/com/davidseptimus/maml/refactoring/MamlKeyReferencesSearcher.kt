package com.davidseptimus.maml.refactoring

import com.davidseptimus.maml.lang.psi.MamlKey
import com.davidseptimus.maml.lang.psi.MamlPsiUtil
import com.intellij.openapi.application.QueryExecutorBase
import com.intellij.psi.PsiReference
import com.intellij.psi.search.PsiSearchScopeUtil
import com.intellij.psi.search.searches.ReferencesSearch
import com.intellij.util.Processor

/**
 * Finds the keys at a key's structural path by walking its file. The platform's text search finds only
 * the spellings of the decoded name, and misses `"a\"b"` for `a"b` or `"\u{61}"` for `a`.
 */
class MamlKeyReferencesSearcher : QueryExecutorBase<PsiReference, ReferencesSearch.SearchParameters>(true) {

    override fun processQuery(parameters: ReferencesSearch.SearchParameters, consumer: Processor<in PsiReference>) {
        val target = parameters.elementToSearch as? MamlKey ?: return
        val scope = parameters.effectiveSearchScope
        for (key in MamlPsiUtil.keysAtSamePath(target)) {
            if (!PsiSearchScopeUtil.isInScope(scope, key)) continue
            val reference = key.reference ?: continue
            if (!consumer.process(reference)) return
        }
    }
}
