package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.jdbc.Database
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.VideoCategory
import ink.stroh.stfuok.core.domain.VideoLanguage
import ink.stroh.stfuok.core.port.outbound.CategoryLanguageRepository

/** [CategoryLanguageRepository] on youtube_category and youtube_language; a refresh replaces one list in one transaction. */
class JdbcCategoryLanguageRepository(private val database: Database) : CategoryLanguageRepository {
    private val jdbc = database.jdbc

    override fun categories(accountId: AccountId, uiLanguage: String): List<VideoCategory> =
        jdbc.sql("SELECT category_id, title FROM youtube_category WHERE account_id = ? AND ui_language = ? ORDER BY position")
            .params(listOf(accountId.value, uiLanguage))
            .query { rs, _ -> VideoCategory(rs.getString("category_id"), rs.getString("title")) }
            .list()

    override fun replaceCategories(accountId: AccountId, uiLanguage: String, categories: List<VideoCategory>) {
        database.inTransaction {
            jdbc.sql("DELETE FROM youtube_category WHERE account_id = ? AND ui_language = ?").params(listOf(accountId.value, uiLanguage)).update()
            categories.forEachIndexed { position, category ->
                jdbc.sql("INSERT INTO youtube_category (account_id, ui_language, position, category_id, title) VALUES (?, ?, ?, ?, ?)")
                    .params(listOf(accountId.value, uiLanguage, position, category.id, category.title))
                    .update()
            }
        }
    }

    override fun languages(accountId: AccountId, uiLanguage: String): List<VideoLanguage> =
        jdbc.sql("SELECT language_id, hl, name FROM youtube_language WHERE account_id = ? AND ui_language = ? ORDER BY position")
            .params(listOf(accountId.value, uiLanguage))
            .query { rs, _ -> VideoLanguage(rs.getString("language_id"), rs.getString("hl"), rs.getString("name")) }
            .list()

    override fun replaceLanguages(accountId: AccountId, uiLanguage: String, languages: List<VideoLanguage>) {
        database.inTransaction {
            jdbc.sql("DELETE FROM youtube_language WHERE account_id = ? AND ui_language = ?").params(listOf(accountId.value, uiLanguage)).update()
            languages.forEachIndexed { position, language ->
                jdbc.sql("INSERT INTO youtube_language (account_id, ui_language, position, language_id, hl, name) VALUES (?, ?, ?, ?, ?, ?)")
                    .params(listOf(accountId.value, uiLanguage, position, language.id, language.hl, language.name))
                    .update()
            }
        }
    }
}
