package plazma.online.test.project

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationStopped
import io.ktor.server.application.log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.flywaydb.core.Flyway
import javax.sql.DataSource

internal fun Application.configureDatabase(): DataSource? {
    val url = System.getenv("DB_URL")
    val user = System.getenv("DB_USER")
    val dbPassword = System.getenv("DB_PASSWORD")
    if (url == null && user == null && dbPassword == null) {
        log.info("PostgreSQL is not configured")
        return null
    }
    require(!url.isNullOrBlank() && !user.isNullOrBlank() && !dbPassword.isNullOrBlank()) {
        "Set DB_URL, DB_USER and DB_PASSWORD together"
    }

    val config = HikariConfig().apply {
        jdbcUrl = url
        username = user
        password = dbPassword
        maximumPoolSize = 4
        minimumIdle = 0
        connectionTimeout = 3000
        initializationFailTimeout = -1
        addDataSourceProperty("connectTimeout", "3")
        addDataSourceProperty("socketTimeout", "5")
    }
    val pool = HikariDataSource(config)
    try {
        pool.migrate()
    } catch (error: Exception) {
        pool.close()
        throw error
    }
    monitor.subscribe(ApplicationStopped) { pool.close() }
    return pool
}

internal fun DataSource.migrate() {
    Flyway.configure()
        .dataSource(this)
        .connectRetries(2)
        .load()
        .migrate()
}

internal suspend fun DataSource.checkConnection(): Boolean = withContext(Dispatchers.IO) {
    connection.use { connection ->
        connection.createStatement().use { statement ->
            statement.executeQuery("SELECT 1").use { result ->
                result.next() && result.getInt(1) == 1
            }
        }
    }
}
