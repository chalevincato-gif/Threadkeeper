package services.system.auth

import cats.effect.{IO, Resource}
import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.crypto.RSASSAVerifier
import com.nimbusds.jose.jwk.{JWKSet, RSAKey}
import com.nimbusds.jwt.SignedJWT
import io.circe.parser.parse
import java.net.{URI, URLEncoder}
import java.net.http.{HttpClient, HttpRequest, HttpResponse}
import java.nio.charset.StandardCharsets.UTF_8
import java.time.{Duration, Instant}
import scala.jdk.CollectionConverters.*
import scala.concurrent.duration.*

trait IdentityProvider:
  def authorizationUrl(state: String, nonce: String, verifier: String): String
  def redeem(code: String, attempt: LoginAttempt, now: Instant): IO[Identity]

object OidcProvider:
  def form(values: (String,String)*): String = values.map((k,v) => s"${URLEncoder.encode(k,UTF_8)}=${URLEncoder.encode(v,UTF_8)}").mkString("&")

  // Pure verification boundary also used by mocked-provider tests. Never follows JWT jku/x5u URLs.
  def verify(token: String, jwks: String, config: AuthConfig, nonceHash: String, now: Instant): Identity =
    val jwt = SignedJWT.parse(token)
    require(jwt.getHeader.getAlgorithm == JWSAlgorithm.RS256, "Unsupported signing algorithm")
    val keys = JWKSet.parse(jwks).getKeys.asScala.toList.collect {
      case key: RSAKey if key.getKeyID == jwt.getHeader.getKeyID && key.getKeyID != null &&
        (key.getKeyUse == null || key.getKeyUse.toString == "sig") &&
        (key.getAlgorithm == null || key.getAlgorithm == JWSAlgorithm.RS256) => key
    }
    require(keys.size == 1 && keys.head.size() >= 2048 && jwt.verify(new RSASSAVerifier(keys.head.toRSAPublicKey)), "Invalid signature")
    val claims = jwt.getJWTClaimsSet
    require(claims.getIssuer == config.issuer, "Invalid issuer")
    val audiences = Option(claims.getAudience).map(_.asScala.toList).getOrElse(Nil)
    require(audiences.contains(config.clientId), "Invalid audience")
    val azp = Option(claims.getStringClaim("azp"))
    require(if audiences.size > 1 then azp.contains(config.clientId) else azp.forall(_ == config.clientId), "Invalid authorized party")
    require(Option(claims.getExpirationTime).exists(_.toInstant.isAfter(now)), "Expired token")
    require(Option(claims.getIssueTime).exists(t => !t.toInstant.isAfter(now.plusSeconds(30)) && t.toInstant.isAfter(now.minusSeconds(600))), "Invalid issued-at")
    require(Option(claims.getNotBeforeTime).forall(t => !t.toInstant.isAfter(now)), "Token not yet valid")
    require(Option(claims.getStringClaim("nonce")).exists(n => AuthSecurity.equal(AuthSecurity.hash(n),nonceHash)), "Invalid nonce")
    val subject = Option(claims.getSubject).filter(s => s.nonEmpty && s.length <= 255).getOrElse(throw AuthFailure())
    val authTime=Option(claims.getDateClaim("auth_time")).map(_.toInstant).getOrElse(throw AuthFailure())
    require(!authTime.isAfter(now.plusSeconds(30)) && authTime.isAfter(now.minusSeconds(600)), "Recent provider authentication required")
    Identity(config.issuer,subject,authTime)

final class OidcProvider(config: AuthConfig) extends IdentityProvider:
  private val client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).followRedirects(HttpClient.Redirect.NEVER).build()
  def authorizationUrl(state: String, nonce: String, verifier: String): String =
    config.issuer + "authorize?" + OidcProvider.form("response_type" -> "code", "client_id" -> config.clientId,
      "redirect_uri" -> config.callback, "scope" -> "openid", "state" -> state, "nonce" -> nonce, "max_age" -> "0", "prompt" -> "login",
      "code_challenge" -> AuthSecurity.hash(verifier), "code_challenge_method" -> "S256")

  private def response(request: HttpRequest): IO[String] =
    IO.interruptibleMany(client.send(request,HttpResponse.BodyHandlers.ofInputStream())).flatMap { result =>
      Resource.fromAutoCloseable(IO.pure(result.body())).use { stream =>
        IO.raiseUnless(result.statusCode() == 200)(AuthFailure()) *>
          IO.interruptibleMany(stream.readNBytes(131073)).flatMap(bytes => IO.raiseUnless(bytes.length <= 131072)(AuthFailure()).as(new String(bytes,UTF_8)))
      }
    }.timeout(15.seconds)

  def redeem(code: String, attempt: LoginAttempt, now: Instant): IO[Identity] =
    val tokenRequest = HttpRequest.newBuilder(URI.create(config.issuer + "oauth/token")).timeout(Duration.ofSeconds(10))
      .header("Content-Type","application/x-www-form-urlencoded")
      .POST(HttpRequest.BodyPublishers.ofString(OidcProvider.form("grant_type" -> "authorization_code", "code" -> code,
        "redirect_uri" -> config.callback, "client_id" -> config.clientId, "client_secret" -> config.clientSecret, "code_verifier" -> attempt.verifier))).build()
    for
      body <- response(tokenRequest)
      json <- IO.fromEither(parse(body))
      token <- IO.fromEither(json.hcursor.get[String]("id_token"))
      jwks <- response(HttpRequest.newBuilder(URI.create(config.issuer + ".well-known/jwks.json")).timeout(Duration.ofSeconds(10)).GET().build())
      verifiedAt <- IO.realTimeInstant
      identity <- IO.blocking(OidcProvider.verify(token,jwks,config,attempt.nonceHash,verifiedAt)).handleErrorWith(_ => IO.raiseError(AuthFailure()))
    yield identity
