package services.system.auth

import cats.effect.IO
import java.nio.charset.StandardCharsets.UTF_8
import java.security.{MessageDigest, SecureRandom}
import java.time.Instant
import java.util.Base64
import org.http4s.Request

final case class AuthFailure(status: Int = 401) extends RuntimeException("Authentication failed")
final case class Identity(issuer: String, subject: String, authenticatedAt: Instant = Instant.EPOCH)
final case class LoginAttempt(nonceHash: String, verifier: String)
final case class SessionIdentity(userId: String, issuer: String, subject: String, authenticatedAt: Instant = Instant.EPOCH)

object AuthSecurity:
  val sessionCookie = "__Host-threadkeeper-session"
  val loginCookie = "__Host-threadkeeper-login"
  private val random = new SecureRandom()
  def secret: IO[String] = IO.blocking {
    val bytes = new Array[Byte](32)
    random.nextBytes(bytes)
    Base64.getUrlEncoder.withoutPadding.encodeToString(bytes)
  }
  def hash(value: String): String =
    Base64.getUrlEncoder.withoutPadding.encodeToString(MessageDigest.getInstance("SHA-256").digest(value.getBytes(UTF_8)))
  def sessionHash(raw: String): String = hash("session:" + raw)
  def csrf(raw: String): String = hash("csrf:" + raw)
  def equal(a: String, b: String): Boolean = MessageDigest.isEqual(a.getBytes(UTF_8), b.getBytes(UTF_8))
  def validSecret(value: String): Boolean = value.matches("[A-Za-z0-9_-]{43}")
  def cookie(request: Request[IO], name: String): Option[String] =
    request.cookies.filter(_.name == name) match
      case List(value) if validSecret(value.content) => Some(value.content)
      case _ => None
  def header(request: Request[IO], name: String): Option[String] =
    request.headers.headers.filter(_.name.toString.equalsIgnoreCase(name)) match
      case List(value) => Some(value.value)
      case _ => None
  def checkCsrf(request: Request[IO], raw: String, origin: String): IO[Unit] =
    IO.raiseUnless(header(request,"Origin").contains(origin) && header(request,"X-CSRF-Token").exists(equal(_,csrf(raw))))(AuthFailure(403))
  def alive(created: Instant, seen: Instant, now: Instant, config: AuthConfig): Boolean =
    created.isAfter(now.minusSeconds(config.absoluteSeconds)) && seen.isAfter(now.minusSeconds(config.idleSeconds)) && !seen.isAfter(now)
  def cookieValue(name: String, raw: String, maxAge: Long): String =
    s"$name=$raw; Path=/; Max-Age=$maxAge; Secure; HttpOnly; SameSite=Lax"
