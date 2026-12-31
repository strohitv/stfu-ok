package ink.stroh.stfuok.adapter.persistence

class PostgresCategoryLanguageRepositoryIT : JdbcCategoryLanguageRepositoryContract() {
    override val vendor = PostgresVendor
}
