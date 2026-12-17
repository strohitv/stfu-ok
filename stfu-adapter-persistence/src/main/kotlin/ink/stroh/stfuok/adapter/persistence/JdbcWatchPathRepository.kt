package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.SearchOrder
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.WatchPath
import ink.stroh.stfuok.core.domain.WatchPathId
import ink.stroh.stfuok.core.port.outbound.WatchPathRepository
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.jdbc.support.GeneratedKeyHolder
import java.sql.ResultSet

/** [WatchPathRepository] on the watch_path table; insertion order is id order. */
class JdbcWatchPathRepository(private val jdbc: JdbcClient) : WatchPathRepository {
    override fun add(path: WatchPath): WatchPath {
        val keys = GeneratedKeyHolder()
        jdbc.sql(
            """
            INSERT INTO watch_path (account_id, template_id, directory, filter_patterns, search_recursively, include_hidden,
                inactive, search_order, move_after_upload, move_target)
            VALUES (:accountId, :templateId, :directory, :filterPatterns, :recursive, :includeHidden,
                :inactive, :searchOrder, :moveAfterUpload, :moveTarget)
            """,
        )
            .param("accountId", path.accountId.value)
            .param("templateId", path.templateId.value)
            .param("directory", path.directory)
            .param("filterPatterns", path.filterPatterns)
            .param("recursive", path.recursive)
            .param("includeHidden", path.includeHidden)
            .param("inactive", path.inactive)
            .param("searchOrder", path.searchOrder.name)
            .param("moveAfterUpload", path.moveAfterUpload)
            .param("moveTarget", path.moveTarget)
            .update(keys, "id")
        return path.copy(id = WatchPathId(keys.generatedId()))
    }

    override fun findByAccount(accountId: AccountId): List<WatchPath> =
        jdbc.sql("$SELECT WHERE account_id = ? ORDER BY id").param(accountId.value).query { rs, _ -> rs.toWatchPath() }.list()

    override fun update(path: WatchPath): WatchPath? {
        val rows = jdbc.sql(
            """
            UPDATE watch_path SET template_id = :templateId, directory = :directory, filter_patterns = :filterPatterns,
                search_recursively = :recursive, include_hidden = :includeHidden, inactive = :inactive,
                search_order = :searchOrder, move_after_upload = :moveAfterUpload, move_target = :moveTarget
            WHERE id = :id
            """,
        )
            .param("id", path.id.value)
            .param("templateId", path.templateId.value)
            .param("directory", path.directory)
            .param("filterPatterns", path.filterPatterns)
            .param("recursive", path.recursive)
            .param("includeHidden", path.includeHidden)
            .param("inactive", path.inactive)
            .param("searchOrder", path.searchOrder.name)
            .param("moveAfterUpload", path.moveAfterUpload)
            .param("moveTarget", path.moveTarget)
            .update()
        return if (rows == 0) null else find(path.id)
    }

    override fun remove(id: WatchPathId): Boolean = jdbc.sql("DELETE FROM watch_path WHERE id = ?").param(id.value).update() > 0

    override fun removeAll(accountId: AccountId): List<WatchPath> =
        findByAccount(accountId).also { jdbc.sql("DELETE FROM watch_path WHERE account_id = ?").param(accountId.value).update() }

    override fun find(id: WatchPathId): WatchPath? =
        jdbc.sql("$SELECT WHERE id = ?").param(id.value).query { rs, _ -> rs.toWatchPath() }.optional().orElse(null)

    override fun findAll(): List<WatchPath> = jdbc.sql("$SELECT ORDER BY id").query { rs, _ -> rs.toWatchPath() }.list()

    private fun ResultSet.toWatchPath() = WatchPath(
        id = WatchPathId(getLong("id")),
        accountId = AccountId(getString("account_id")),
        directory = getString("directory"),
        templateId = TemplateId(getLong("template_id")),
        filterPatterns = getString("filter_patterns"),
        recursive = getBoolean("search_recursively"),
        includeHidden = getBoolean("include_hidden"),
        inactive = getBoolean("inactive"),
        searchOrder = enumOf<SearchOrder>(getString("search_order")),
        moveAfterUpload = getBoolean("move_after_upload"),
        moveTarget = getString("move_target"),
    )

    private companion object {
        const val SELECT = """
            SELECT id, account_id, template_id, directory, filter_patterns, search_recursively, include_hidden, inactive,
                search_order, move_after_upload, move_target
            FROM watch_path"""
    }
}
