package com.gopakpak.learn.encyclopedia.model

import kotlinx.serialization.Serializable

@Serializable
data class EncyclopediaManifest(
    val title: String,
    val subtitle: String,
    val version: String,
    val lastUpdated: String,
    val categories: List<EncyclopediaCategory>,
    val articles: List<EncyclopediaArticle>
)

@Serializable
data class EncyclopediaCategory(
    val id: String,
    val order: Int,
    val name: String,
    val shortDescription: String
)

@Serializable
data class EncyclopediaVisualAsset(
    val drawableName: String,
    val title: String,
    val caption: String,
    val sourceNote: String
)

@Serializable
data class EncyclopediaSection(
    val id: String,
    val title: String,
    val paragraphs: List<String> = emptyList(),
    val bulletPoints: List<String> = emptyList(),
    val tableHeaders: List<String> = emptyList(),
    val tableRows: List<List<String>> = emptyList()
)

@Serializable
data class EncyclopediaArticle(
    val id: String,
    val categoryId: String,
    val categoryName: String,
    val subcategory: String,
    val title: String,
    val summary: String,
    val introduction: String = "",
    val sections: List<EncyclopediaSection> = emptyList(),
    val conclusion: String = "",
    val keyTerms: List<String> = emptyList(),
    val sourceVariationsNote: String = "",
    val limitationsNote: String = "",
    val references: List<String> = emptyList(),
    val verificationStatus: String,
    val verificationDetail: String = "",
    val updatedAt: String,
    val revisionInfo: String,
    val estimatedMinutes: Int = 3,
    val images: List<EncyclopediaVisualAsset> = emptyList()
)

@Serializable
data class EncyclopediaStoriesCatalog(
    val title: String,
    val subtitle: String,
    val editorialNote: String,
    val stories: List<EncyclopediaStory> = emptyList()
)

@Serializable
data class EncyclopediaStory(
    val id: String,
    val title: String,
    val classification: String,
    val originAndSetting: String,
    val summary: String,
    val characters: List<String> = emptyList(),
    val narrative: List<String> = emptyList(),
    val culturalMeaning: List<String> = emptyList(),
    val statusNote: String = "",
    val verificationStatus: String = "TERVERIFIKASI SEBAGAI TRADISI LISAN",
    val drawableName: String = "",
    val sourceLabel: String = "Sumber: Google.com",
    val estimatedMinutes: Int = 4
) {
    /** Maps this story to an EncyclopediaArticle key record to reuse Room v4 bookmark/favorite/history tables. */
    fun toBookmarkRecord(): EncyclopediaArticle = EncyclopediaArticle(
        id = id,
        categoryId = "menu_stories",
        categoryName = "Cerita Pakpak • $classification",
        subcategory = classification,
        title = title,
        summary = summary,
        verificationStatus = verificationStatus,
        updatedAt = "",
        revisionInfo = "",
        estimatedMinutes = estimatedMinutes
    )
}

@Serializable
data class EncyclopediaSongsCatalog(
    val title: String,
    val subtitle: String,
    val editorialNote: String,
    val songs: List<EncyclopediaSong> = emptyList()
)

@Serializable
data class EncyclopediaSong(
    val id: String,
    val title: String,
    val category: String,
    val songwriter: String,
    val performer: String,
    val origin: String,
    val yearOrEvent: String = "",
    val summary: String,
    val background: List<String> = emptyList(),
    val meaningAndMessage: List<String> = emptyList(),
    val stanzaHighlights: List<String> = emptyList(),
    val lyricsAvailable: Boolean = false,
    val lyricsText: String = "",
    val translationText: String = "",
    val copyrightNotice: String = "",
    val drawableName: String = "",
    val sourceLabel: String = "Sumber: Google.com",
    val estimatedMinutes: Int = 3
) {
    /** Maps this song to an EncyclopediaArticle key record to reuse Room v4 bookmark/favorite/history tables. */
    fun toBookmarkRecord(): EncyclopediaArticle = EncyclopediaArticle(
        id = id,
        categoryId = "menu_songs",
        categoryName = "Makna Lagu Pakpak • $category",
        subcategory = category,
        title = title,
        summary = summary,
        verificationStatus = "TERVERIFIKASI",
        updatedAt = "",
        revisionInfo = "",
        estimatedMinutes = estimatedMinutes
    )
}

@Serializable
data class EncyclopediaSupportingContent(
    val suakEditorialNote: String,
    val suakProfiles: List<SuakProfile>,
    val margaEditorialWarning: String,
    val margaRecords: List<MargaRecord>,
    val timelineEvents: List<TimelineEvent>,
    val faqs: List<FaqItem>,
    val glossaryTerms: List<GlossaryTerm>,
    val oralTraditions: List<OralTraditionItem>,
    val archives: List<ArchiveItem>,
    val references: List<ReferenceItem>
)

@Serializable
data class SuakProfile(
    val id: String,
    val name: String,
    val regionAndCommunity: String,
    val associatedMarga: String,
    val languageAndCulture: String = "",
    val culinaryAndLocalKnowledge: String = "",
    val figuresAndHistory: String = "",
    val limitations: String = "",
    val verificationStatus: String
)

@Serializable
data class MargaRecord(
    val id: String,
    val nameAndVariants: String,
    val originAccordingToSource: String,
    val associatedSuak: String,
    val kinshipAndDocumentation: String,
    val mainRegion: String,
    val documentedFigures: String,
    val referenceAndStatus: String
)

@Serializable
data class TimelineEvent(
    val id: String,
    val period: String,
    val certaintyType: String,
    val title: String,
    val description: String,
    val relatedFigures: String,
    val sourceAndStatus: String
)

@Serializable
data class FaqItem(
    val id: String,
    val question: String,
    val answer: String,
    val relatedArticleIds: List<String> = emptyList(),
    val relatedNote: String = "",
    val reference: String,
    val verificationStatus: String
)

@Serializable
data class GlossaryTerm(
    val id: String,
    val term: String,
    val meaning: String,
    val usageExplanation: String,
    val examplesOrVariants: String,
    val reference: String
)

@Serializable
data class OralTraditionItem(
    val id: String,
    val title: String,
    val kind: String,
    val summary: String,
    val regionAndSource: String,
    val verificationStatus: String
)

@Serializable
data class ArchiveItem(
    val id: String,
    val title: String,
    val description: String,
    val verificationStatus: String
)

@Serializable
data class ReferenceItem(
    val id: String,
    val citation: String
)

enum class EncyclopediaSearchScope(val label: String) {
    ALL("Semua"),
    ARTICLE("Artikel"),
    STORY("Cerita Pakpak"),
    SONG("Makna Lagu"),
    FAQ("FAQ"),
    GLOSSARY("Glosarium"),
    ORAL_TRADITION("Tradisi Lisan"),
    TIMELINE("Timeline"),
    MARGA("Marga"),
    SUAK("Lima Suak"),
    ARCHIVE("Arsip"),
    REFERENCE("Referensi")
}

sealed interface EncyclopediaSearchTarget {
    data class Article(val articleId: String) : EncyclopediaSearchTarget
    data class Story(val storyId: String) : EncyclopediaSearchTarget
    data class Song(val songId: String) : EncyclopediaSearchTarget
    data class Faq(val faqId: String) : EncyclopediaSearchTarget
    data class Glossary(val termId: String) : EncyclopediaSearchTarget
    data class OralTradition(val itemId: String) : EncyclopediaSearchTarget
    data class Timeline(val eventId: String) : EncyclopediaSearchTarget
    data class Marga(val margaId: String) : EncyclopediaSearchTarget
    data class Suak(val suakId: String) : EncyclopediaSearchTarget
    data class Archive(val archiveId: String) : EncyclopediaSearchTarget
    data class Reference(val refId: String) : EncyclopediaSearchTarget
}

data class EncyclopediaSearchResult(
    val key: String,
    val scope: EncyclopediaSearchScope,
    val title: String,
    val categoryLabel: String,
    val snippet: String,
    val target: EncyclopediaSearchTarget,
    val relevanceScore: Int
)
