package services.system

import cats.effect.{IO, Resource}
import com.zaxxer.hikari.{HikariConfig, HikariDataSource}
import org.typelevel.log4cats.slf4j.Slf4jLogger

import java.sql.Connection
import java.util.concurrent.atomic.AtomicReference

object DatabaseSession:

  private val logger = Slf4jLogger.getLogger[IO]
  private val config = DatabaseConfig.default
  private val dataSourceRef = AtomicReference[Option[HikariDataSource]](None)

  def initialize: Resource[IO, Unit] =
    for
      dataSource <- Resource.make(createDataSource)(closeDataSource)
      _ <- Resource.make(register(dataSource))(_ => clearRegistration)
    yield ()

  private def createDataSource: IO[HikariDataSource] =
    config.flatMap { settings =>
      IO.blocking {
        Class.forName("org.postgresql.Driver")
        val hikariConfig = HikariConfig()
        hikariConfig.setJdbcUrl(settings.url)
        hikariConfig.setUsername(settings.user)
        hikariConfig.setPassword(settings.password)
        require(settings.maxPoolSize>=1 && settings.maxPoolSize<=20,"Invalid database pool size")
        require(settings.port>=1 && settings.port<=65535 && settings.connectionTimeoutMs>=1000 && settings.connectionTimeoutMs<=10000,"Invalid database limits")
        hikariConfig.addDataSourceProperty("sslmode",settings.sslMode)
        if settings.sslRootCert.nonEmpty then hikariConfig.addDataSourceProperty("sslrootcert",settings.sslRootCert)
        hikariConfig.addDataSourceProperty("connectTimeout","5")
        hikariConfig.addDataSourceProperty("socketTimeout","35")
        hikariConfig.addDataSourceProperty("options","-c statement_timeout=25000 -c lock_timeout=5000 -c idle_in_transaction_session_timeout=30000")
        hikariConfig.setMaximumPoolSize(settings.maxPoolSize)
        hikariConfig.setConnectionTimeout(settings.connectionTimeoutMs)
        hikariConfig.setPoolName("threadkeeper-pool")
        new HikariDataSource(hikariConfig)
      }.flatTap(_ => services.system.production.OperationalLog.event("database_pool_ready"))
    }

  private def closeDataSource(dataSource: HikariDataSource): IO[Unit] =
    IO.blocking(dataSource.close()).handleErrorWith(_ => IO.unit)

  private def register(dataSource: HikariDataSource): IO[Unit] =
    IO(dataSourceRef.set(Some(dataSource)))

  private def clearRegistration: IO[Unit] =
    IO(dataSourceRef.set(None))

  private def dataSourceOrFail: IO[HikariDataSource] =
    IO(dataSourceRef.get()).flatMap(source =>
      IO.fromOption(source)(new IllegalStateException("DatabaseSession is not initialized"))
    )

  private def pooledConnectionResource: Resource[IO, Connection] =
    Resource.make {
      dataSourceOrFail.flatMap(dataSource => IO.blocking(dataSource.getConnection)).onError(_=>services.system.production.OperationalLog.event("database_connection_failed"))
    } { connection =>
      (IO.blocking(connection.rollback()).handleErrorWith(_ => IO.unit) *>
        IO.blocking(connection.close())).handleErrorWith(_ => IO.unit)
    }

  def withTransactionConnection[A](operation: Connection => IO[A]): IO[A] =
    transaction(None,false,false)(operation)

  def withUserConnection[A](user: services.system.ownership.UserContext, readOnly: Boolean = false, serializable: Boolean = false)(operation: Connection => IO[A]): IO[A] =
    transaction(Some(user),readOnly,serializable)(operation)

  private def transaction[A](user: Option[services.system.ownership.UserContext], readOnly: Boolean, serializable: Boolean)(operation: Connection => IO[A]): IO[A] =
    pooledConnectionResource.use { connection =>
      IO.uncancelable { poll =>
      for
        _ <- IO.blocking(connection.setAutoCommit(false))
        _ <- IO.blocking(connection.setTransactionIsolation(if serializable then Connection.TRANSACTION_SERIALIZABLE else if user.nonEmpty then Connection.TRANSACTION_REPEATABLE_READ else Connection.TRANSACTION_READ_COMMITTED))
        _ <- IO.blocking(connection.setReadOnly(readOnly))
        _ <- Resource.fromAutoCloseable(IO.blocking(connection.createStatement())).use(s => IO.blocking(s.execute(
          "select set_config('threadkeeper.user_id','',true),set_config('threadkeeper.export_allowed','false',true); set local search_path=pg_catalog,public,pg_temp; set local row_security=on"))).void
        _ <- user.fold(IO.unit)(services.system.ownership.TenantContext.install(connection,_))
        result <- poll(operation(connection)).attempt
        _ <- result match
          case Right(_) => IO.blocking(connection.commit())
          case Left(_) => IO.blocking(connection.rollback()).handleErrorWith(_ => IO.unit)
        value <- IO.fromEither(result)
      yield value
      }
    }
