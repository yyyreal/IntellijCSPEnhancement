package com.yyyreal.drogoncsp.spellcheck

import com.intellij.psi.PsiElement
import com.intellij.spellchecker.inspections.CommentSplitter
import com.intellij.spellchecker.inspections.IdentifierSplitter
import com.intellij.spellchecker.inspections.PlainTextSplitter
import com.intellij.spellchecker.tokenizer.SpellcheckingStrategy
import com.intellij.spellchecker.tokenizer.TokenConsumer
import com.intellij.spellchecker.tokenizer.Tokenizer
import com.yyyreal.drogoncsp.lang.lexer.CspTokenTypes

/**
 * Spell checking support for Drogon CSP templates.
 *
 * Spellchecks C++ comments, string literals, identifiers, and HttpViewData keys,
 * while ignoring keywords, preprocessor directives, header paths, and Drogon tag syntax.
 * Outer HTML text and comments are automatically checked by the layered HTML PSI.
 */
class CspSpellcheckingStrategy : SpellcheckingStrategy() {

    override fun getTokenizer(element: PsiElement): Tokenizer<*> = when (element.node?.elementType) {
        CspTokenTypes.CPP_LINE_COMMENT,
        CspTokenTypes.CPP_BLOCK_COMMENT -> COMMENT_TOKENIZER

        CspTokenTypes.CPP_STRING -> STRING_TOKENIZER

        CspTokenTypes.CPP_IDENTIFIER,
        CspTokenTypes.VIEW_DATA_KEY -> IDENTIFIER_TOKENIZER

        else -> EMPTY_TOKENIZER
    }

    companion object {
        private val COMMENT_TOKENIZER = object : Tokenizer<PsiElement>() {
            override fun tokenize(element: PsiElement, consumer: TokenConsumer) {
                consumer.consumeToken(element, CommentSplitter.getInstance())
            }
        }

        private val STRING_TOKENIZER = object : Tokenizer<PsiElement>() {
            override fun tokenize(element: PsiElement, consumer: TokenConsumer) {
                consumer.consumeToken(element, PlainTextSplitter.getInstance())
            }
        }

        private val IDENTIFIER_TOKENIZER = object : Tokenizer<PsiElement>() {
            override fun tokenize(element: PsiElement, consumer: TokenConsumer) {
                consumer.consumeToken(element, IdentifierSplitter.getInstance())
            }
        }
    }
}
