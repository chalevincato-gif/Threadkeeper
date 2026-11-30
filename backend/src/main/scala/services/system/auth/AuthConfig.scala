package services.system.auth

import cats.effect.IO
import java.net.URI

final case class AuthConfig(issuer: String, clientId: String, clientSecret: String, origin: String,
                            idleSeconds: Long = AuthConfig.DefaultIdleSeconds,
                            absoluteSeconds: Long = AuthConfig.DefaultAbsoluteSeconds):
  val callback: String = origin + "/auth/callback"

object AuthConfig:
  val DefaultIdleSeconds = 8L * 60 * 60
  val DefaultAbsoluteSeconds = 7L * 24 * 60 * 60

  def validate(config: AuthConfig): AuthConfig =
    def originOnly(value: String): Boolean =
      val uri = URI.create(value)
      uri.getScheme == "https" && Option(uri.getHost).exists(h => h.nonEmpty && h != "localhost") &&
        uri.getRawUserInfo == null && uri.getRawQuery == null && uri.getRawFragment == null &&
        Option(uri.getPath).forall(p => p.isEmpty || p == "/")
    require(originOnly(config.issuer) && config.issuer.endsWith("/"), "OIDC_ISSUER must be an HTTPS issuer origin ending in /")
    require(originOnly(config.origin) && !config.origin.endsWith("/"), "APP_ORIGIN must be an HTTPS origin without a trailing slash")
    require(config.clientId.nonEmpty && config.clientId.length <= 256 && config.clientSecret.nonEmpty, "OIDC client configuration is required")
    require(config.idleSeconds >= 60 && config.idleSeconds <= 86400 && config.absoluteSeconds >= config.idleSeconds && config.absoluteSeconds <= DefaultAbsoluteSeconds, "Invalid session lifetimes")
    config

  val load: IO[AuthConfig] = IO {
    def required(name: String): String = sys.env.getOrElse(name, throw new IllegalArgumentException(s"Missing $name"))
    // D1 must never connect authentication to the legacy/default Personal database.
    require(required("DATABASE_PURPOSE") == "new-public-product", "A dedicated new public database is required")
    require(required("DB_NAME").matches("threadkeeper_public_[a-z0-9_]+"), "Use a dedicated threadkeeper_public_* database")
    require(required("DB_USER").nonEmpty && required("DB_PASSWORD").nonEmpty, "Explicit database credentials are required")
    validate(AuthConfig(required("OIDC_ISSUER"), required("OIDC_CLIENT_ID"), required("OIDC_CLIENT_SECRET"), required("APP_ORIGIN"),
      sys.env.get("SESSION_IDLE_SECONDS").fold(DefaultIdleSeconds)(_.toLong),
      sys.env.get("SESSION_ABSOLUTE_SECONDS").fold(DefaultAbsoluteSeconds)(_.toLong)))
  }
