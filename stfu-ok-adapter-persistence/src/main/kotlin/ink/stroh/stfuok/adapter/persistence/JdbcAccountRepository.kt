package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.core.domain.Account
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.port.outbound.AccountRepository
import org.springframework.jdbc.core.simple.JdbcClient
import java.sql.ResultSet

/** [AccountRepository] on the account table (DEC Q70); no tokens. */
class JdbcAccountRepository(private val jdbc: JdbcClient) : AccountRepository {
    override fun save(account: Account) {
        jdbc.sql(
            """
            INSERT INTO account (id, channel_id, title, region, mail_permission)
            VALUES (:id, :channelId, :title, :region, :mailPermission)
            ON CONFLICT (id) DO UPDATE SET channel_id = excluded.channel_id, title = excluded.title,
                region = excluded.region, mail_permission = excluded.mail_permission
            """,
        )
            .param("id", account.id.value)
            .param("channelId", account.channelId)
            .param("title", account.title)
            .param("region", account.region)
            .param("mailPermission", account.mailPermission)
            .update()
    }

    override fun find(id: AccountId): Account? =
        jdbc.sql("$SELECT WHERE id = ?").param(id.value).query { rs, _ -> rs.toAccount() }.optional().orElse(null)

    override fun list(): List<Account> = jdbc.sql("$SELECT ORDER BY id").query { rs, _ -> rs.toAccount() }.list()

    private fun ResultSet.toAccount() = Account(
        AccountId(getString("id")),
        getString("channel_id"),
        getString("title"),
        getString("region"),
        getBoolean("mail_permission"),
    )

    private companion object {
        const val SELECT = "SELECT id, channel_id, title, region, mail_permission FROM account"
    }
}
