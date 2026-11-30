package services.system.production
import cats.effect.{IO,IOApp,Ref}
import cats.syntax.all.*
import io.circe.Json
import io.circe.syntax.*
import org.http4s.{Request,Method,Uri,Header,Response,Status}
import org.http4s.implicits.*
import org.http4s.circe.CirceEntityCodec.*
import org.typelevel.ci.CIString
import com.nimbusds.jose.{JWSAlgorithm,JWSHeader}
import com.nimbusds.jose.crypto.RSASSASigner
import com.nimbusds.jose.jwk.{JWKSet,RSAKey}
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator
import com.nimbusds.jwt.{JWTClaimsSet,SignedJWT}
import java.time.Instant
import java.util.Date
import services.system.DatabaseSession
import services.system.auth.*
import services.system.ownership.D2Database
import services.system.routes.ApiRouter

object D3AuthIntegrationCheck extends IOApp.Simple:
  private def check(ok:Boolean,name:String)=IO.raiseUnless(ok)(new AssertionError(name)) *> IO.println("PASS: "+name)
  private val config=AuthConfig("https://mock-id.example/","test-client","test-secret","https://app.example")
  private def rawCookie(r:Response[IO],name:String)=r.headers.headers.find(h=>h.name==CIString("Set-Cookie") && h.value.startsWith(name+"=")).get.value.split(";",2)(0).substring(name.length+1)
  private def request(method:Method,path:String,token:Option[String]=None)=Request[IO](method,Uri.unsafeFromString(path)).putHeaders(
    Header.Raw(CIString("Origin"),config.origin),Header.Raw(CIString("X-CSRF-Token"),token.fold("")(AuthSecurity.csrf)),Header.Raw(CIString("Cookie"),AuthSecurity.sessionCookie+"="+token.getOrElse("")))
  def run:IO[Unit]=D2Database.bootstrap *> DatabaseSession.initialize.use { _ => for
    key <- IO.blocking(new RSAKeyGenerator(2048).keyID("d3-mock").generate())
    codes <- Ref.of[IO,Map[String,String]](Map.empty)
    store=new PostgresAuthStore(config)
    provider=new IdentityProvider:
      def authorizationUrl(s:String,n:String,v:String)=config.issuer+"authorize?"+OidcProvider.form("state"->s,"nonce"->n,"code_challenge"->AuthSecurity.hash(v))
      def redeem(code:String,attempt:LoginAttempt,now:Instant)=codes.get.flatMap(m=>IO.fromOption(m.get(code))(AuthFailure())).flatMap(token=>IO.blocking(OidcProvider.verify(token,new JWKSet(key.toPublicJWK).toString,config,attempt.nonceHash,now)))
    auth=new AuthService(config,store,provider)
    app=ApiRouter.authenticatedHttpApp(auth)
    login=(subject:String)=> for
      started <- app.run(Request[IO](Method.GET,Uri.unsafeFromString("/auth/login")))
      url=Uri.unsafeFromString(started.headers.headers.find(_.name==CIString("Location")).get.value)
      token <- IO.blocking {
        val now=Instant.now()
        val jwt=new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("d3-mock").build(),new JWTClaimsSet.Builder().issuer(config.issuer).subject(subject).audience(config.clientId)
          .issueTime(Date.from(now)).expirationTime(Date.from(now.plusSeconds(300))).claim("nonce",url.query.params("nonce")).claim("auth_time",now.getEpochSecond).build())
        jwt.sign(new RSASSASigner(key));jwt.serialize()
      }
      _ <- codes.update(_+(subject->token))
      response <- app.run(Request[IO](Method.GET,Uri.unsafeFromString("/auth/callback?"+OidcProvider.form("state"->url.query.params("state"),"code"->subject))).putHeaders(Header.Raw(CIString("Cookie"),AuthSecurity.loginCookie+"="+rawCookie(started,AuthSecurity.loginCookie))))
      _ <- check(response.status==Status.SeeOther,"mock OIDC callback stores PostgreSQL session for "+subject)
    yield rawCookie(response,AuthSecurity.sessionCookie)
    aliceSubject <- IO(java.util.UUID.randomUUID().toString)
    bobSubject <- IO(java.util.UUID.randomUUID().toString)
    alice <- login(aliceSubject)
    bob <- login(bobSubject)
    session <- app.run(request(Method.GET,"/auth/session",Some(alice)))
    sessionJson <- session.as[Json]
    _ <- check(session.status==Status.Ok && sessionJson.hcursor.get[String]("csrfToken").contains(AuthSecurity.csrf(alice)),"real database session restoration and CSRF token")
    checkedAt <- IO.realTimeInstant
    aliceHash = AuthSecurity.sessionHash(alice)
    later <- store.authenticate(aliceHash,checkedAt.plusSeconds(1))
    earlier <- new PostgresAuthStore(config).authenticate(aliceHash,checkedAt)
    _ <- check(later.nonEmpty && earlier==later,"PostgreSQL accepts out-of-order validations across store instances")
    taskBody=(title:String)=>Json.obj("title"->title.asJson,"description"->"".asJson,"area"->"work".asJson,"priority"->"high".asJson,"deadline"->Json.Null,"consequenceOfDelay"->"".asJson,"nextAction"->"Continue".asJson,"nextActionDate"->Json.Null,"estimatedMinutes"->30.asJson)
    aResponse <- app.run(request(Method.POST,"/api/createcommitmentapi",Some(alice)).withEntity(taskBody("D3 ALICE")))
    bResponse <- app.run(request(Method.POST,"/api/createcommitmentapi",Some(bob)).withEntity(taskBody("D3 BOB")))
    a <- aResponse.as[Json]
    b <- bResponse.as[Json]
    _ <- check(aResponse.status==Status.Ok && bResponse.status==Status.Ok,"authenticated CSRF-protected API writes for two independent users")
    sampleOpen = "/demo-api/opensampleworkspaceapi"
    sampleList = "/demo-api/listcommitmentsapi"
    listBody = Json.obj("keyword" -> "".asJson)
    anonymousSample <- app.run(request(Method.POST,sampleOpen).withEntity(Json.obj()))
    invalidSample <- app.run(request(Method.POST,sampleOpen,Some(alice)).removeHeader(CIString("X-CSRF-Token")).withEntity(Json.obj()))
    unopened <- app.run(request(Method.POST,sampleList,Some(alice)).withEntity(listBody))
    _ <- check(anonymousSample.status==Status.Forbidden || anonymousSample.status==Status.Unauthorized,"sample requires authentication")
    _ <- check(invalidSample.status==Status.Forbidden && unopened.status==Status.NotFound,"sample requires CSRF and explicit provisioning")
    opens <- List.fill(2)(app.run(request(Method.POST,sampleOpen,Some(alice)).withEntity(Json.obj()))).parSequence
    _ <- check(opens.forall(_.status==Status.Ok),"concurrent Sample opens succeed without duplicate fixtures")
    sample <- app.run(request(Method.POST,sampleList,Some(alice)).withEntity(listBody))
    sampleBody <- sample.as[Json]
    sampleTasks = sampleBody.hcursor.downField("commitments").focus.flatMap(_.asArray).getOrElse(Vector.empty)
    bobSample <- app.run(request(Method.POST,sampleOpen,Some(bob)).withEntity(Json.obj()))
    sampleId = sampleTasks.head.hcursor.downField("commitment").downField("id").focus.get
    sampleProbe = (path:String,token:String,id:Json) => app.run(request(Method.POST,path,Some(token)).withEntity(Json.obj("id"->id)))
    aliceSampleOwn <- sampleProbe("/demo-api/getcommitmentdetailapi",alice,sampleId)
    aliceSamplePersonal <- sampleProbe("/demo-api/getcommitmentdetailapi",alice,a.hcursor.downField("id").focus.get)
    alicePersonalSample <- sampleProbe("/api/getcommitmentdetailapi",alice,sampleId)
    bobCrossSample <- sampleProbe("/demo-api/getcommitmentdetailapi",bob,sampleId)
    _ <- check(sample.status==Status.Ok && sampleTasks.size==17 && bobSample.status==Status.Ok && aliceSampleOwn.status==Status.Ok &&
      List(aliceSamplePersonal,alicePersonalSample,bobCrossSample).forall(_.status==Status.NotFound),
      "original fixtures are interactive and isolated from Personal and other accounts")
    deniedA <- app.run(request(Method.POST,"/api/getcommitmentdetailapi",Some(alice)).withEntity(Json.obj("id"->b.hcursor.downField("id").focus.get)))
    deniedB <- app.run(request(Method.POST,"/api/getcommitmentdetailapi",Some(bob)).withEntity(Json.obj("id"->a.hcursor.downField("id").focus.get)))
    _ <- check(deniedA.status==Status.NotFound && deniedB.status==Status.NotFound,"HTTP session users cannot access each other's tasks")
    csrf <- app.run(request(Method.POST,"/api/listcommitmentsapi",Some(alice)).removeHeader(CIString("X-CSRF-Token")).withEntity(Json.obj("keyword"->"".asJson)))
    _ <- check(csrf.status==Status.Forbidden,"real database authenticated request still requires CSRF")
    logout <- app.run(request(Method.POST,"/auth/logout",Some(alice)))
    after <- app.run(request(Method.GET,"/auth/session",Some(alice)))
    _ <- check(logout.status==Status.NoContent && after.status==Status.Unauthorized,"logout revokes the actual PostgreSQL session")
    first <- login(aliceSubject)
    second <- login(aliceSubject)
    all <- app.run(request(Method.POST,"/auth/revoke-all",Some(second)))
    gone1 <- app.run(request(Method.GET,"/auth/session",Some(first)))
    gone2 <- app.run(request(Method.GET,"/auth/session",Some(second)))
    bobStill <- app.run(request(Method.GET,"/auth/session",Some(bob)))
    _ <- check(all.status==Status.NoContent && gone1.status==Status.Unauthorized && gone2.status==Status.Unauthorized && bobStill.status==Status.Ok,"all-device revocation affects only the authenticated account")
    expired <- AuthSecurity.secret
    _ <- store.rotate(Identity(config.issuer,"d3-expired",Instant.now()),None,AuthSecurity.sessionHash(expired),Instant.now().minusSeconds(config.idleSeconds+1))
    expiredResponse <- app.run(request(Method.GET,"/auth/session",Some(expired)))
    _ <- check(expiredResponse.status==Status.Unauthorized,"PostgreSQL-backed idle expiry enforced")
  yield () } *> IO.println("PASS: D3 mocked OIDC and PostgreSQL integration checks complete")
