package services.system.production

import cats.effect.IO
import java.net.URI

final case class ProductionConfig(production: Boolean, origin: String, proxyAddress: String, proxyKey: String, ipHashKey: String, port: Int)
object ProductionConfig:
  def from(env: Map[String,String]): ProductionConfig =
    def required(k: String): String = env.get(k).filter(v=>v.nonEmpty && !v.contains("<") && !v.contains(">"))
      .getOrElse(throw new IllegalArgumentException("Missing production setting: "+k))
    val mode=required("APP_ENV")
    require(Set("production","development")(mode),"APP_ENV must be explicit")
    val production=mode=="production"
    val origin=required("APP_ORIGIN")
    val parsed=URI.create(origin)
    require(parsed.getScheme=="https" && parsed.getHost!=null && origin==s"https://${parsed.getRawAuthority}" && parsed.getRawUserInfo==null,"Exact HTTPS APP_ORIGIN required")
    val proxy=required("TRUSTED_PROXY_ADDRESS")
    require(proxy=="127.0.0.1","Only the local reverse proxy is supported")
    val proxyKey=required("PROXY_SHARED_SECRET")
    val hashKey=required("RATE_LIMIT_HASH_KEY")
    require(proxyKey.length>=32 && hashKey.length>=32 && proxyKey!=hashKey,"Distinct random server secrets of at least 32 characters required")
    val port=required("HTTP_PORT").toInt
    require(port>=1024 && port<=65535,"Invalid backend port")
    if production then
      List("OIDC_ISSUER","OIDC_CLIENT_ID","OIDC_CLIENT_SECRET","DB_HOST","DB_PORT","DB_NAME","DB_USER","DB_PASSWORD","DB_SSL_ROOT_CERT").foreach(required)
      require(required("DB_SSL_MODE")=="verify-full","Production PostgreSQL must verify TLS and hostname")
      require(!Set("localhost","127.0.0.1","::1")(parsed.getHost) && parsed.getPort == -1,"Production origin must be a canonical public HTTPS origin")
      require(!parsed.getHost.endsWith(".invalid"),"Replace the example domain")
      services.system.auth.AuthConfig.validate(services.system.auth.AuthConfig(required("OIDC_ISSUER"),required("OIDC_CLIENT_ID"),required("OIDC_CLIENT_SECRET"),origin))
      require(required("DB_HOST").matches("[A-Za-z0-9.-]+") && required("DB_PORT").toInt>=1 && required("DB_PORT").toInt<=65535,"Invalid production database address")
      require(env.get("DATABASE_PURPOSE").contains("new-public-product"),"New public-product database required")
      require(env.get("DB_NAME").exists(_.matches("threadkeeper_public_[a-z0-9_]+")),"Dedicated public database name required")
    ProductionConfig(production,origin,proxy,proxyKey,hashKey,port)
  val load: IO[ProductionConfig]=IO(from(sys.env))
