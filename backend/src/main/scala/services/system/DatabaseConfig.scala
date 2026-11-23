package services.system

import cats.effect.IO

final case class DatabaseConfig(
  host: String,
  port: Int,
  databaseName: String,
  user: String,
  password: String,
  maxPoolSize: Int,
  connectionTimeoutMs: Long,
  sslMode: String = "disable",
  sslRootCert: String = ""
)

object DatabaseConfig:

  extension (config: DatabaseConfig)
    def url: String =
      s"jdbc:postgresql://${config.host}:${config.port}/${config.databaseName}"

  val default: IO[DatabaseConfig] = IO {
    val production=sys.env.get("APP_ENV").contains("production")
    if production then List("DB_HOST","DB_PORT","DB_NAME","DB_USER","DB_PASSWORD","DB_SSL_MODE","DB_SSL_ROOT_CERT").foreach(k=>require(sys.env.get(k).exists(_.nonEmpty),"Missing "+k))
    if production then require(sys.env("DB_SSL_MODE")=="verify-full","Verified database TLS required")
    DatabaseConfig(
      host = sys.env.getOrElse("DB_HOST", "127.0.0.1"),
      port = sys.env.get("DB_PORT").fold(5432)(_.toInt),
      databaseName = sys.env.getOrElse("DB_NAME", SystemDefaults.DefaultDatabaseName),
      user = sys.env.getOrElse("DB_USER", "threadkeeper_app"),
      password = sys.env.getOrElse("DB_PASSWORD", ""),
      maxPoolSize = sys.env.get("DB_MAX_POOL_SIZE").flatMap(_.toIntOption).getOrElse(10),
      connectionTimeoutMs = sys.env.get("DB_CONNECTION_TIMEOUT_MS").fold(3000L)(_.toLong),
      sslMode=sys.env.getOrElse("DB_SSL_MODE","disable"),
      sslRootCert=sys.env.getOrElse("DB_SSL_ROOT_CERT","")
    )
  }
