package plazma.online.test.project

import com.zaxxer.hikari.HikariDataSource
import org.junit.Assume.assumeTrue
import java.sql.Statement
import java.util.UUID
import kotlin.test.assertEquals

internal fun withTestSchema(test: (HikariDataSource, Statement) -> Unit) {
    val url = System.getenv("TEST_DB_URL")
    assumeTrue("Set TEST_DB_URL to run the PostgreSQL test", url != null)
    val schemaName = "order_test_" + UUID.randomUUID().toString().replace("-", "")

    HikariDataSource().use { db ->
        db.jdbcUrl = url
        db.username = requireNotNull(System.getenv("TEST_DB_USER"))
        db.password = requireNotNull(System.getenv("TEST_DB_PASSWORD"))
        db.maximumPoolSize = 4
        db.minimumIdle = 0
        db.schema = schemaName
        db.connection.use { connection ->
            connection.createStatement().use { sql ->
                sql.execute("CREATE SCHEMA $schemaName")
                try {
                    assertEquals(schemaName, connection.schema)
                    test(db, sql)
                } finally {
                    sql.execute("DROP SCHEMA $schemaName CASCADE")
                }
            }
        }
    }
}
