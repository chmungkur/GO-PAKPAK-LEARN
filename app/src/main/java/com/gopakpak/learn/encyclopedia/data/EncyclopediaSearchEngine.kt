package com.gopakpak.learn.encyclopedia.data

import com.gopakpak.learn.encyclopedia.model.EncyclopediaManifest
import com.gopakpak.learn.encyclopedia.model.EncyclopediaSearchResult
import com.gopakpak.learn.encyclopedia.model.EncyclopediaSearchScope
import com.gopakpak.learn.encyclopedia.model.EncyclopediaSearchTarget
import com.gopakpak.learn.encyclopedia.model.EncyclopediaSupportingContent

object EncyclopediaSearchEngine {

    private data class SearchDocument(
        val key: String,
        val scope: EncyclopediaSearchScope,
        val title: String,
        val categoryLabel: String,
        val keyTermsText: String,
        val bodyText: String,
        val target: EncyclopediaSearchTarget
    )

    private val whitespaceRegex = Regex("\\s+")
    private val separatorRegex = Regex("[-–—/,;:()\"'“”]+")

    internal fun normalize(input: String): String {
        return input
            .lowercase()
            .replace(separatorRegex, " ")
            .replace(whitespaceRegex, " ")
            .trim()
    }

    internal fun compact(input: String): String {
        return normalize(input).replace(" ", "")
    }

    fun search(
        query: String,
        scope: EncyclopediaSearchScope,
        manifest: EncyclopediaManifest?,
        supporting: EncyclopediaSupportingContent?,
        limit: Int = 80
    ): List<EncyclopediaSearchResult> {
        val normQuery = normalize(query)
        if (normQuery.isBlank()) return emptyList()
        val compactQuery = normQuery.replace(" ", "")
        val tokens = normQuery.split(" ").filter { it.isNotBlank() }
        if (tokens.isEmpty()) return emptyList()

        val docs = buildDocuments(manifest, supporting, scope)
        val results = ArrayList<EncyclopediaSearchResult>()

        for (doc in docs) {
            val normTitle = normalize(doc.title)
            val compactTitle = compact(doc.title)
            val normCategory = normalize(doc.categoryLabel)
            val normKeyTerms = normalize(doc.keyTermsText)
            val normBody = normalize(doc.bodyText)
            val combinedNorm = "$normTitle $normCategory $normKeyTerms $normBody"
            val combinedCompact = "$compactTitle${compact(doc.categoryLabel)}${compact(doc.keyTermsText)}${compact(doc.bodyText)}"

            val allTokensMatch = tokens.all { token ->
                val compactToken = token.replace(" ", "")
                combinedNorm.contains(token) || (compactToken.length >= 3 && combinedCompact.contains(compactToken))
            }
            if (!allTokensMatch) continue

            var score = 0
            if (normTitle == normQuery || compactTitle == compactQuery) {
                score += 140
            } else if (normTitle.startsWith(normQuery)) {
                score += 95
            } else if (normTitle.contains(normQuery) || (compactQuery.length >= 3 && compactTitle.contains(compactQuery))) {
                score += 65
            }

            if (normKeyTerms.contains(normQuery)) score += 45
            if (normCategory.contains(normQuery)) score += 25
            if (normBody.contains(normQuery)) score += 20

            for (token in tokens) {
                if (normTitle.contains(token)) score += 18
                if (normKeyTerms.contains(token)) score += 14
                if (normBody.contains(token)) score += 8
            }

            if (doc.scope == EncyclopediaSearchScope.ARTICLE) {
                score += 5
            }

            val snippetSource = doc.bodyText.ifBlank { doc.categoryLabel }
            val snippet = buildSnippet(snippetSource, tokens)
            results.add(
                EncyclopediaSearchResult(
                    key = doc.key,
                    scope = doc.scope,
                    title = doc.title,
                    categoryLabel = doc.categoryLabel,
                    snippet = snippet,
                    target = doc.target,
                    relevanceScore = score
                )
            )
        }

        return results
            .sortedWith(
                compareByDescending<EncyclopediaSearchResult> { it.relevanceScore }
                    .thenBy { it.title.lowercase() }
            )
            .take(limit)
    }

    private fun buildDocuments(
        manifest: EncyclopediaManifest?,
        supporting: EncyclopediaSupportingContent?,
        scope: EncyclopediaSearchScope
    ): List<SearchDocument> {
        val docs = ArrayList<SearchDocument>()

        if (manifest != null && (scope == EncyclopediaSearchScope.ALL || scope == EncyclopediaSearchScope.ARTICLE)) {
            for (article in manifest.articles) {
                val sectionText = article.sections.joinToString(" ") { sec ->
                    buildString {
                        append(sec.title).append(' ')
                        append(sec.paragraphs.joinToString(" ")).append(' ')
                        append(sec.bulletPoints.joinToString(" ")).append(' ')
                        append(sec.tableRows.flatten().joinToString(" "))
                    }
                }
                val body = listOf(
                    article.summary,
                    article.introduction,
                    sectionText,
                    article.sourceVariationsNote,
                    article.limitationsNote
                ).filter { it.isNotBlank() }.joinToString(" ")

                docs.add(
                    SearchDocument(
                        key = "art:${article.id}",
                        scope = EncyclopediaSearchScope.ARTICLE,
                        title = article.title,
                        categoryLabel = "Artikel • ${article.categoryName}",
                        keyTermsText = "${article.subcategory} ${article.keyTerms.joinToString(" ")}",
                        bodyText = body,
                        target = EncyclopediaSearchTarget.Article(article.id)
                    )
                )
            }
        }

        if (supporting != null) {
            if (scope == EncyclopediaSearchScope.ALL || scope == EncyclopediaSearchScope.FAQ) {
                for (faq in supporting.faqs) {
                    docs.add(
                        SearchDocument(
                            key = "faq:${faq.id}",
                            scope = EncyclopediaSearchScope.FAQ,
                            title = faq.question,
                            categoryLabel = "FAQ Budaya Pakpak",
                            keyTermsText = faq.relatedNote,
                            bodyText = "${faq.answer} ${faq.reference}",
                            target = EncyclopediaSearchTarget.Faq(faq.id)
                        )
                    )
                }
            }

            if (scope == EncyclopediaSearchScope.ALL || scope == EncyclopediaSearchScope.GLOSSARY) {
                for (term in supporting.glossaryTerms) {
                    docs.add(
                        SearchDocument(
                            key = "gls:${term.id}",
                            scope = EncyclopediaSearchScope.GLOSSARY,
                            title = term.term,
                            categoryLabel = "Glosarium • ${term.meaning}",
                            keyTermsText = term.meaning,
                            bodyText = "${term.usageExplanation} ${term.examplesOrVariants} ${term.reference}",
                            target = EncyclopediaSearchTarget.Glossary(term.id)
                        )
                    )
                }
            }

            if (scope == EncyclopediaSearchScope.ALL || scope == EncyclopediaSearchScope.ORAL_TRADITION) {
                for (item in supporting.oralTraditions) {
                    docs.add(
                        SearchDocument(
                            key = "tlis:${item.id}",
                            scope = EncyclopediaSearchScope.ORAL_TRADITION,
                            title = item.title,
                            categoryLabel = "Tradisi Lisan • ${item.kind}",
                            keyTermsText = item.kind,
                            bodyText = "${item.summary} ${item.regionAndSource}",
                            target = EncyclopediaSearchTarget.OralTradition(item.id)
                        )
                    )
                }
            }

            if (scope == EncyclopediaSearchScope.ALL || scope == EncyclopediaSearchScope.TIMELINE) {
                for (event in supporting.timelineEvents) {
                    docs.add(
                        SearchDocument(
                            key = "tl:${event.id}",
                            scope = EncyclopediaSearchScope.TIMELINE,
                            title = "${event.period}: ${event.title}",
                            categoryLabel = "Timeline Sejarah • ${event.certaintyType}",
                            keyTermsText = "${event.period} ${event.relatedFigures}",
                            bodyText = "${event.description} ${event.relatedFigures} ${event.sourceAndStatus}",
                            target = EncyclopediaSearchTarget.Timeline(event.id)
                        )
                    )
                }
            }

            if (scope == EncyclopediaSearchScope.ALL || scope == EncyclopediaSearchScope.MARGA) {
                for (marga in supporting.margaRecords) {
                    docs.add(
                        SearchDocument(
                            key = "mrg:${marga.id}",
                            scope = EncyclopediaSearchScope.MARGA,
                            title = marga.nameAndVariants,
                            categoryLabel = "Marga • Suak ${marga.associatedSuak}",
                            keyTermsText = "${marga.associatedSuak} ${marga.mainRegion}",
                            bodyText = "${marga.kinshipAndDocumentation} ${marga.documentedFigures} ${marga.referenceAndStatus}",
                            target = EncyclopediaSearchTarget.Marga(marga.id)
                        )
                    )
                }
            }

            if (scope == EncyclopediaSearchScope.ALL || scope == EncyclopediaSearchScope.SUAK) {
                for (suak in supporting.suakProfiles) {
                    docs.add(
                        SearchDocument(
                            key = "suak:${suak.id}",
                            scope = EncyclopediaSearchScope.SUAK,
                            title = suak.name,
                            categoryLabel = "Profil Lima Suak",
                            keyTermsText = suak.associatedMarga,
                            bodyText = "${suak.regionAndCommunity} ${suak.languageAndCulture} ${suak.culinaryAndLocalKnowledge} ${suak.figuresAndHistory}",
                            target = EncyclopediaSearchTarget.Suak(suak.id)
                        )
                    )
                }
            }

            if (scope == EncyclopediaSearchScope.ALL || scope == EncyclopediaSearchScope.ARCHIVE) {
                for (archive in supporting.archives) {
                    docs.add(
                        SearchDocument(
                            key = "ars:${archive.id}",
                            scope = EncyclopediaSearchScope.ARCHIVE,
                            title = archive.title,
                            categoryLabel = "Arsip Sejarah",
                            keyTermsText = archive.verificationStatus,
                            bodyText = "${archive.description} ${archive.verificationStatus}",
                            target = EncyclopediaSearchTarget.Archive(archive.id)
                        )
                    )
                }
            }

            if (scope == EncyclopediaSearchScope.ALL || scope == EncyclopediaSearchScope.REFERENCE) {
                for (ref in supporting.references) {
                    docs.add(
                        SearchDocument(
                            key = "ref:${ref.id}",
                            scope = EncyclopediaSearchScope.REFERENCE,
                            title = ref.id,
                            categoryLabel = "Pusat Referensi & Pustaka",
                            keyTermsText = ref.id,
                            bodyText = ref.citation,
                            target = EncyclopediaSearchTarget.Reference(ref.id)
                        )
                    )
                }
            }
        }

        return docs
    }

    private fun buildSnippet(text: String, tokens: List<String>): String {
        val clean = text.replace(whitespaceRegex, " ").trim()
        if (clean.length <= 150) return clean
        val lower = clean.lowercase()
        var hitIndex = -1
        for (token in tokens) {
            val idx = lower.indexOf(token)
            if (idx >= 0 && (hitIndex < 0 || idx < hitIndex)) {
                hitIndex = idx
            }
        }
        if (hitIndex < 0) {
            return clean.take(147).trimEnd() + "..."
        }
        val start = (hitIndex - 42).coerceAtLeast(0)
        val end = (start + 150).coerceAtMost(clean.length)
        val prefix = if (start > 0) "..." else ""
        val suffix = if (end < clean.length) "..." else ""
        return prefix + clean.substring(start, end).trim() + suffix
    }
}
