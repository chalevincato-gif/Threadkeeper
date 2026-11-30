package services.system.auth

import cats.effect.{IO, IOApp, Ref}
import cats.syntax.all.*
import com.nimbusds.jose.{JWSAlgorithm, JWSHeader}
import com.nimbusds.jose.crypto.RSASSASigner
import com.nimbusds.jose.jwk.{JWKSet, RSAKey}
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator
import com.nimbusds.jwt.{JWTClaimsSet, SignedJWT}
import java.time.Instant
import java.util.Date
import org.http4s.{Header, Method, Request, Response, Status, Uri}
import org.http4s.implicits.*
import org.http4s.circe.CirceEntityCodec.*
import org.typelevel.ci.CIString
import io.circe.Json
import services.system.api.{APIMessageRouter, RegisteredAPIMessage}

/** No network, real credentials or database. Exercises routes with signed mock token responses. */
object AuthSecurityCheck extends IOApp.Simple:
  private val now = Instant.parse("2026-11-19T12:00:00Z")
  private val config = AuthConfig.validate(AuthConfig("https://identity.example/","mock-client","mock-secret","https://app.example"))
  private final case class Stored(identity: SessionIdentity, created: Instant, seen: Instant)
  private final case class State(logins: Map[(String,String),(LoginAttempt,Instant)] = Map.empty, sessions: Map[String,Stored] = Map.empty,
                                 unavailable: Boolean = false)
  private final class MemoryStore(ref: Ref[IO,State]) extends AuthStore:
    def saveLogin(state: String, browser: String, attempt: LoginAttempt, time: Instant): IO[Unit] =
      ref.update(s => s.copy(logins=s.logins.updated((state,browser),(attempt,time.plusSeconds(600)))))
    def consumeLogin(state: String, browser: String, time: Instant): IO[Option[LoginAttempt]] =
      ref.modify(s => (s.copy(logins=s.logins - ((state,browser))),s.logins.get((state,browser)).filter(_._2.isAfter(time)).map(_._1)))
    def rotate(identity: Identity, previous: Option[String], hash: String, time: Instant): IO[SessionIdentity] =
      val user = SessionIdentity("00000000-0000-0000-0000-000000000001",identity.issuer,identity.subject,time)
      ref.update(s => s.copy(sessions=(s.sessions -- previous.toList).updated(hash,Stored(user,time,time)))).as(user)
    def authenticate(hash: String, time: Instant): IO[Option[SessionIdentity]] =
      ref.modify { s =>
        val found=s.sessions.get(hash).filter(v => AuthSecurity.alive(v.created,v.seen,time,config))
        if s.unavailable then (s, Left(new java.sql.SQLTransientConnectionException()))
        else (s.copy(sessions=found.fold(s.sessions)(v => s.sessions.updated(hash,v.copy(seen=time)))),Right(found.map(_.identity)))
      }.flatMap(IO.fromEither)
    def revoke(hash: String): IO[Unit] = ref.update(s => s.copy(sessions=s.sessions-hash))

  private def check(ok: Boolean, name: String): IO[Unit] = IO.raiseUnless(ok)(new AssertionError(name)) *> IO.println("PASS: " + name)
  private def signed(key: RSAKey, nonce: String, issuer: String = config.issuer, audience: String = config.clientId,
                     expires: Instant = now.plusSeconds(300), authenticatedAt: Option[Instant] = Some(now)): String =
    val claims=new JWTClaimsSet.Builder().issuer(issuer).subject("mock-subject").audience(audience)
      .issueTime(Date.from(now)).expirationTime(Date.from(expires)).claim("nonce",nonce).claim("auth_time",authenticatedAt.map(t=>Long.box(t.getEpochSecond)).orNull).build()
    val jwt=new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(key.getKeyID).build(),claims)
    jwt.sign(new RSASSASigner(key))
    jwt.serialize()
  private def cookie(response: Response[IO], name: String): String =
    response.headers.headers.filter(_.name == CIString("Set-Cookie")).map(_.value)
      .find(_.startsWith(name+"=")).get.split(";",2)(0).substring(name.length+1)
  private def request(method: Method, path: String, raw: Option[String] = None, origin: Option[String] = None, csrf: Option[String] = None): Request[IO] =
    val headers=raw.toList.map(v => Header.Raw(CIString("Cookie"),AuthSecurity.sessionCookie+"="+v)) ++
      origin.toList.map(v => Header.Raw(CIString("Origin"),v)) ++ csrf.toList.map(v => Header.Raw(CIString("X-CSRF-Token"),v))
    Request[IO](method,Uri.unsafeFromString(path)).withHeaders(org.http4s.Headers(headers))

  def run: IO[Unit] =
    for
      key <- IO.blocking(new RSAKeyGenerator(2048).keyID("test-key").generate())
      jwks = new JWKSet(key.toPublicJWK).toString
      nonce = "test-nonce"
      _ <- IO.blocking(OidcProvider.verify(signed(key,nonce),jwks,config,AuthSecurity.hash(nonce),now))
      _ <- List(
        "invalid nonce" -> signed(key,"wrong-nonce"),
        "invalid issuer" -> signed(key,nonce,"https://evil.example/"),
        "invalid audience" -> signed(key,nonce,audience="other-client"),
        "expired ID token" -> signed(key,nonce,expires=now),
        "missing provider authentication time" -> signed(key,nonce,authenticatedAt=None),
        "old provider authentication time" -> signed(key,nonce,authenticatedAt=Some(now.minusSeconds(601))),
        "future provider authentication time" -> signed(key,nonce,authenticatedAt=Some(now.plusSeconds(31)))
      ).traverse_ { (name,token) => IO.blocking(OidcProvider.verify(token,jwks,config,AuthSecurity.hash(nonce),now)).attempt.flatMap(r => check(r.isLeft,name)) }
      otherKey <- IO.blocking(new RSAKeyGenerator(2048).keyID("test-key").generate())
      tampered <- IO.blocking(signed(otherKey,nonce))
      _ <- IO.blocking(OidcProvider.verify(tampered,jwks,config,AuthSecurity.hash(nonce),now)).attempt.flatMap(r => check(r.isLeft,"invalid signature"))
      state <- Ref.of[IO,State](State())
      clock <- Ref.of[IO,Instant](now)
      responses <- Ref.of[IO,Map[String,String]](Map.empty)
      calls <- Ref.of[IO,Int](0)
      store = new MemoryStore(state)
      provider = new IdentityProvider:
        def authorizationUrl(s: String,n: String,v: String): String = config.issuer + "authorize?" + OidcProvider.form(
          "state" -> s,"nonce" -> n,"code_challenge" -> AuthSecurity.hash(v),"code_challenge_method" -> "S256")
        def redeem(code: String,attempt: LoginAttempt,time: Instant): IO[Identity] =
          calls.update(_+1) *> responses.get.flatMap(m => IO.fromOption(m.get(code))(AuthFailure())).flatMap(t => IO.blocking(OidcProvider.verify(t,jwks,config,attempt.nonceHash,time))).handleErrorWith(_ => IO.raiseError(AuthFailure()))
      service = new AuthService(config,store,provider,clock.get,enforceLimits=false)
      app = service.routes.orNotFound
      anonymous <- app(request(Method.GET,"/auth/session"))
      _ <- check(anonymous.status == Status.Unauthorized,"anonymous session rejected")
      begin <- app(request(Method.GET,"/auth/login"))
      location = Uri.unsafeFromString(begin.headers.headers.find(_.name==CIString("Location")).get.value)
      s = location.query.params("state")
      n = location.query.params("nonce")
      browser = cookie(begin,AuthSecurity.loginCookie)
      _ <- check(location.query.params("code_challenge_method")=="S256" && AuthSecurity.validSecret(s),"PKCE and random state")
      _ <- check(begin.headers.headers.filter(_.name==CIString("Set-Cookie")).forall(h => h.value.contains("Secure; HttpOnly; SameSite=Lax") && h.value.contains("Path=/") && !h.value.contains("Domain=")),"login cookie security attributes")
      _ <- responses.update(_ + ("good-code" -> signed(key,n)))
      callback = (stateValue: String,browserValue: String,code: String) => Request[IO](Method.GET,Uri.unsafeFromString("/auth/callback?"+OidcProvider.form("state" -> stateValue,"code" -> code)))
        .putHeaders(Header.Raw(CIString("Cookie"),AuthSecurity.loginCookie+"="+browserValue))
      badState <- app(callback("a"*43,browser,"good-code"))
      badBrowser <- app(callback(s,"b"*43,"good-code"))
      countBefore <- calls.get
      _ <- check(badState.status==Status.Unauthorized && badBrowser.status==Status.Unauthorized && countBefore==0,"invalid state/browser rejected before token exchange")
      done <- app(callback(s,browser,"good-code"))
      _ <- check(done.status==Status.SeeOther,"mock provider callback creates session")
      raw = cookie(done,AuthSecurity.sessionCookie)
      _ <- check(AuthSecurity.validSecret(raw) && raw!=s,"opaque independent session ID")
      _ <- check(done.headers.headers.filter(_.name==CIString("Set-Cookie")).forall(h => h.value.contains("Secure; HttpOnly; SameSite=Lax") && !h.value.contains("Domain=")),"session cookie security attributes")
      _ <- check(config.idleSeconds==28800 && config.absoluteSeconds==604800 && done.headers.headers.exists(h =>
        h.name==CIString("Set-Cookie") && h.value.startsWith(AuthSecurity.sessionCookie+"=") &&
          h.value.contains(s"Max-Age=${config.absoluteSeconds};")),"bounded session defaults and cookie match absolute database expiry")
      stored <- state.get
      _ <- check(stored.sessions.contains(AuthSecurity.sessionHash(raw)) && !stored.sessions.contains(raw),"only session hash stored")
      replay <- app(callback(s,browser,"good-code"))
      _ <- check(replay.status==Status.Unauthorized,"callback state cannot be replayed")
      _ <- List("nonce","issuer","audience","expiry").traverse_ { invalid =>
        for
          started <- app(request(Method.GET,"/auth/login"))
          url = Uri.unsafeFromString(started.headers.headers.find(_.name==CIString("Location")).get.value)
          expectedNonce = url.query.params("nonce")
          token = invalid match
            case "nonce" => signed(key,"incorrect")
            case "issuer" => signed(key,expectedNonce,"https://evil.example/")
            case "audience" => signed(key,expectedNonce,audience="incorrect")
            case _ => signed(key,expectedNonce,expires=now)
          _ <- responses.update(_ + ("invalid-code" -> token))
          denied <- app(callback(url.query.params("state"),cookie(started,AuthSecurity.loginCookie),"invalid-code"))
          retained <- state.get
          _ <- check(denied.status==Status.Unauthorized && !denied.headers.headers.exists(h => h.name==CIString("Set-Cookie") && h.value.startsWith(AuthSecurity.sessionCookie+"=")) && retained.sessions.size==1,"callback rejects invalid "+invalid+" without issuing session")
        yield ()
      }
      expiringLogin <- app(request(Method.GET,"/auth/login"))
      expiringUrl = Uri.unsafeFromString(expiringLogin.headers.headers.find(_.name==CIString("Location")).get.value)
      _ <- clock.set(now.plusSeconds(600))
      expiredLogin <- app(callback(expiringUrl.query.params("state"),cookie(expiringLogin,AuthSecurity.loginCookie),"good-code"))
      _ <- check(expiredLogin.status==Status.Unauthorized,"expired login attempt rejected")
      _ <- clock.set(now)
      session <- app(request(Method.GET,"/auth/session",Some(raw)))
      body <- session.as[Json]
      _ <- check(session.status==Status.Ok && body.hcursor.get[String]("csrfToken").contains(AuthSecurity.csrf(raw)),"authenticated status returns session-bound CSRF")
      _ <- check(session.headers.headers.exists(h => h.name==CIString("Cache-Control") && h.value=="no-store"),"session response not cached")
      noOrigin <- app(request(Method.POST,"/auth/logout",Some(raw),None,Some(AuthSecurity.csrf(raw))))
      wrongOrigin <- app(request(Method.POST,"/auth/logout",Some(raw),Some("https://evil.example"),Some(AuthSecurity.csrf(raw))))
      noCsrf <- app(request(Method.POST,"/auth/logout",Some(raw),Some(config.origin)))
      wrongCsrf <- app(request(Method.POST,"/auth/logout",Some(raw),Some(config.origin),Some("wrong")))
      _ <- check(List(noOrigin,wrongOrigin,noCsrf,wrongCsrf).forall(_.status==Status.Forbidden),"missing/wrong Origin and CSRF rejected")
      dispatched <- Ref.of[IO,Int](0)
      probe = RegisteredAPIMessage("probeapi",(_,_) => dispatched.update(_+1).as(Json.obj()))
      api = APIMessageRouter.routes(List(probe),Some(service)).orNotFound
      reject <- api(request(Method.POST,"/api/probeapi"))
      gate <- service.authorizeApplication(request(Method.POST,"/api/probeapi",Some(raw),Some(config.origin),Some(AuthSecurity.csrf(raw))))
      dispatchedCount <- dispatched.get
      _ <- check(reject.status==Status.Unauthorized && gate.id.toString=="00000000-0000-0000-0000-000000000001" && dispatchedCount==0,"anonymous API rejection and trusted server identity precede dispatch/database")
      _ <- state.update(_.copy(unavailable=true))
      unavailable <- api(request(Method.POST,"/api/probeapi",Some(raw),Some(config.origin),Some(AuthSecurity.csrf(raw))))
      _ <- state.update(_.copy(unavailable=false))
      recovered <- app(request(Method.GET,"/auth/session",Some(raw)))
      _ <- check(unavailable.status==Status.ServiceUnavailable && recovered.status==Status.Ok,"transient database error preserves session and returns 503")
      ended <- app(request(Method.POST,"/auth/logout",Some(raw),Some(config.origin),Some(AuthSecurity.csrf(raw))))
      after <- app(request(Method.GET,"/auth/session",Some(raw)))
      _ <- check(ended.status==Status.NoContent && after.status==Status.Unauthorized && cookie(ended,AuthSecurity.sessionCookie).isEmpty,"logout revokes and clears session")
      _ <- store.rotate(Identity(config.issuer,"mock-subject"),None,AuthSecurity.sessionHash(raw),now)
      _ <- clock.set(now.plusSeconds(config.idleSeconds))
      expired <- app(request(Method.GET,"/auth/session",Some(raw)))
      _ <- check(expired.status==Status.Unauthorized,"idle session expiry")
      _ <- clock.set(now.plusSeconds(config.absoluteSeconds))
      _ <- state.update(s => s.copy(sessions=Map(AuthSecurity.sessionHash(raw) -> Stored(SessionIdentity("u",config.issuer,"s"),now,now.plusSeconds(config.absoluteSeconds-1)))))
      absolute <- app(request(Method.GET,"/auth/session",Some(raw)))
      _ <- check(absolute.status==Status.Unauthorized,"absolute expiry despite recent activity")
      _ <- store.rotate(Identity(config.issuer,"s"),Some(AuthSecurity.sessionHash(raw)),"replacement-hash",now)
      old <- store.authenticate(AuthSecurity.sessionHash(raw),now)
      replacement <- store.authenticate("replacement-hash",now)
      _ <- check(old.isEmpty && replacement.nonEmpty,"rotation revokes previous session")
      _ <- IO.println("Authentication checks complete; no provider or database contacted.")
    yield ()
