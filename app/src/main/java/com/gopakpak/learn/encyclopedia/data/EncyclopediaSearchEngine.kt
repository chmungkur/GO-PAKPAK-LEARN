package com.gopakpak.learn.encyclopedia.data

import com.gopakpak.learn.encyclopedia.model.EncyclopediaManifest
import com.gopakpak.learn.encyclopedia.model.EncyclopediaSearchResult
import com.gopakpak.learn.encyclopedia.model.EncyclopediaSearchScope
import com.gopakpak.learn.encyclopedia.model.EncyclopediaSearchTarget
import com.gopakpak.learn.encyclopedia.model.EncyclopediaSongsCatalog
import com.gopakpak.learn.encyclopedia.model.EncyclopediaStoriesCatalog
import com.gopakpak.learn.encyclopedia.model.EncyclopediaSupportingContent

object EncyclopediaSearchEngine {

    private data class SearchDocument(
        val key: String,
        val scope: EncyclopediaSearchScope,
        val title: String,
        val categoryLabel: String,
        val keyTermsText: String,
        val bodyText: String,
        val target: EncyclopediaSearchTarget,
        val normTitle: String = normalize(title),
        val compactTitle: String = normTitle.replace(" ", ""),
        val normCategory: String = normalize(categoryLabel),
        val normKeyTerms: String = normalize(keyTermsText),
        val normBody: String = normalize(bodyText),
        val combinedNorm: String = "$normTitle $normCategory $normKeyTerms $normBody",
        val combinedCompact: String = "$compactTitle${normCategory.replace(" ", "")}${normKeyTerms.replace(" ", "")}${normBody.replace(" ", "")}",
        val wordTokens: Set<String> = combinedNorm.split(' ').filter { it.isNotBlank() }.toSet()
    )

    private class CachedIndex(
        val manifest: EncyclopediaManifest?,
        val supporting: EncyclopediaSupportingContent?,
        val storiesCatalog: EncyclopediaStoriesCatalog?,
        val songsCatalog: EncyclopediaSongsCatalog?,
        val documents: List<SearchDocument>
    )

    @Volatile
    private var cachedIndex: CachedIndex? = null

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

    private fun getOrBuildAllDocuments(
        manifest: EncyclopediaManifest?,
        supporting: EncyclopediaSupportingContent?,
        storiesCatalog: EncyclopediaStoriesCatalog?,
        songsCatalog: EncyclopediaSongsCatalog?
    ): List<SearchDocument> {
        val existing = cachedIndex
        if (existing != null &&
            existing.manifest === manifest &&
            existing.supporting === supporting &&
            existing.storiesCatalog === storiesCatalog &&
            existing.songsCatalog === songsCatalog
        ) {
            return existing.documents
        }
        val built = buildDocuments(manifest, supporting, storiesCatalog, songsCatalog, EncyclopediaSearchScope.ALL)
        cachedIndex = CachedIndex(manifest, supporting, storiesCatalog, songsCatalog, built)
        return built
    }

    fun search(
        query: String,
        scope: EncyclopediaSearchScope,
        manifest: EncyclopediaManifest?,
        supporting: EncyclopediaSupportingContent?,
        storiesCatalog: EncyclopediaStoriesCatalog? = null,
        songsCatalog: EncyclopediaSongsCatalog? = null,
        limit: Int = 100
    ): List<EncyclopediaSearchResult> {
        val normQuery = normalize(query)
        if (normQuery.isBlank()) return emptyList()
        val compactQuery = normQuery.replace(" ", "")
        val tokens = normQuery.split(" ").filter { it.isNotBlank() }
        if (tokens.isEmpty()) return emptyList()

        val allDocs = getOrBuildAllDocuments(manifest, supporting, storiesCatalog, songsCatalog)
        val docs = if (scope == EncyclopediaSearchScope.ALL) {
            allDocs
        } else {
            allDocs.filter { it.scope == scope }
        }
        val results = ArrayList<EncyclopediaSearchResult>()

        for (doc in docs) {
            val allTokensMatch = tokens.all { token ->
                val compactToken = token.replace(" ", "")
                if (token.length <= 3) {
                    // Enforce word-boundary match for short tokens (e.g. "lae", "oda") to avoid false hits
                    // inside longer Indonesian words such as "melainkan" or "modern".
                    doc.wordTokens.contains(token) || doc.wordTokens.any { it.startsWith(token) && token.length >= 3 }
                } else {
                    doc.combinedNorm.contains(token) || doc.combinedCompact.contains(compactToken)
                }
            }
            if (!allTokensMatch) continue

            var score = 0
            if (doc.normTitle == normQuery || doc.compactTitle == compactQuery) {
                score += 140
            } else if (doc.normTitle.startsWith(normQuery)) {
                score += 95
            } else if (doc.normTitle.contains(normQuery) || (compactQuery.length >= 4 && doc.compactTitle.contains(compactQuery))) {
                score += 65
            }

            if (doc.normKeyTerms.contains(normQuery)) score += 45
            if (doc.normCategory.contains(normQuery)) score += 25
            if (doc.normBody.contains(normQuery)) score += 20

            for (token in tokens) {
                if (doc.normTitle.contains(token)) score += 18
                if (doc.normKeyTerms.contains(token)) score += 14
                if (doc.normBody.contains(token)) score += 8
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
        storiesCatalog: EncyclopediaStoriesCatalog?,
        songsCatalog: EncyclopediaSongsCatalog?,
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
                    article.conclusion,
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

        if (storiesCatalog != null && (scope == EncyclopediaSearchScope.ALL || scope == EncyclopediaSearchScope.STORY)) {
            for (story in storiesCatalog.stories) {
                val body = listOf(
                    story.summary,
                    story.originAndSetting,
                    story.characters.joinToString(" "),
                    story.narrative.joinToString(" "),
                    story.culturalMeaning.joinToString(" "),
                    story.statusNote
                ).filter { it.isNotBlank() }.joinToString(" ")

                docs.add(
                    SearchDocument(
                        key = "story:${story.id}",
                        scope = EncyclopediaSearchScope.STORY,
                        title = story.title,
                        categoryLabel = "Cerita Pakpak • ${story.classification}",
                        keyTermsText = "${story.classification} ${story.originAndSetting}",
                        bodyText = body,
                        target = EncyclopediaSearchTarget.Story(story.id)
                    )
                )
            }
        }

        if (songsCatalog != null && (scope == EncyclopediaSearchScope.ALL || scope == EncyclopediaSearchScope.SONG)) {
            for (song in songsCatalog.songs) {
                val body = listOf(
                    song.summary,
                    song.songwriter,
                    song.performer,
                    song.origin,
                    song.yearOrEvent,
                    song.background.joinToString(" "),
                    song.meaningAndMessage.joinToString(" "),
                    song.stanzaHighlights.joinToString(" "),
                    song.translationText
                ).filter { it.isNotBlank() }.joinToString(" ")

                docs.add(
                    SearchDocument(
                        key = "song:${song.id}",
                        scope = EncyclopediaSearchScope.SONG,
                        title = song.title,
                        categoryLabel = "Makna Lagu • ${song.category}",
                        keyTermsText = "${song.songwriter} ${song.performer} ${song.origin}",
                        bodyText = body,
                        target = EncyclopediaSearchTarget.Song(song.id)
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
