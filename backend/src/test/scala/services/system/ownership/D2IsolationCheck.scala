package services.system.ownership

import cats.effect.{IO,IOApp,Deferred,Ref}
import cats.syntax.all.*
import io.circe.Json
import io.circe.syntax.*
import java.sql.Connection
import java.time.Instant
import java.util.UUID
import scala.concurrent.duration.*
import services.system.{DatabaseSession,HttpError}
import services.system.api.APIMessageRouter
import services.system.routes.ApiRouter
import services.system.auth.*
import org.http4s.{Request,Method,Uri,Status,Header}
import org.http4s.implicits.*
import org.http4s.circe.CirceEntityCodec.*
import org.typelevel.ci.CIString

object D2IsolationCheck extends IOApp.Simple:
  private val alice=UserContext(UUID.fromString("00000000-0000-0000-0000-0000000000a1"),Instant.now())
  private val bob=UserContext(UUID.fromString("00000000-0000-0000-0000-0000000000b1"),Instant.now())
  private final case class Rollback(value: Json) extends RuntimeException
  private def check(ok: Boolean,name: String): IO[Unit]=IO.raiseUnless(ok)(new AssertionError(name)) *> IO.println("PASS: "+name)
  private def snapshot(c: Connection): IO[String]=OwnershipSchema.protectedTables.traverse(t =>
    D2Database.rows(c,s"select coalesce(jsonb_agg(to_jsonb(t) order by to_jsonb(t)::text),'[]'::jsonb)::text from tk_data.$t t")(_.getString(1)).map(_.head)).map(_.mkString("|"))
  private val keys=List("task","dependent","completed","wait-task","academic-task","unused-task","new-reward-task","reward-task","claim-task","waiting","friction","comparison","event","semester","course","milestone","focus","segment","reward","claim-reward","choice","claim-choice","claim-request","new-reward","new-milestone","rescue-request")
  private def forge(json: Json,from: UserContext,to: UserContext): Json =
    val source=keys.foldLeft(json.noSpaces)((s,key) => s.replace(D2Fixtures.id(from,key),D2Fixtures.id(to,key)))
    io.circe.parser.parse(source).fold(throw _,identity)
  private def rollback[A](user: UserContext,serializable: Boolean=false)(run: Connection=>IO[Json]): IO[Either[Throwable,Json]] =
    DatabaseSession.withUserConnection(user,serializable=serializable)(c => run(c).flatMap(v => IO.raiseError[Json](Rollback(v)))).attempt.map {
      case Left(Rollback(value)) => Right(value)
      case other => other
    }

  private def operation(user: UserContext,other: UserContext,name: String,foreign: Boolean): IO[Either[Throwable,Json]] =
    val context=user.copy(exportAllowed=name=="exportpersonaldataapi")
    rollback(context,name=="applyrescueplanapi") { c => for
      _ <- TenantContext.install(c,other)
      before <- snapshot(c)
      _ <- TenantContext.install(c,context)
      payload <- D2Fixtures.payload(c,context,name)
      response <- D2Fixtures.api(name).execute(if foreign then forge(payload,user,other) else payload,c,context)
      _ <- D2Database.exec(c,"set constraints all immediate")
      _ <- IO.raiseWhen(response.noSpaces.contains(if other.id==bob.id then "BOB_PRIVATE" else "ALICE_PRIVATE"))(new AssertionError("Foreign content returned: "+name))
      _ <- TenantContext.install(c,other)
      after <- snapshot(c)
      _ <- IO.raiseUnless(before==after)(new AssertionError("Foreign rows changed inside transaction: "+name))
    yield response }

  private def allOperations: IO[Unit] =
    for
      _ <- check(ApiRouter.registered.map(_.apiName).distinct.size==ApiRouter.registered.size,"registry has no duplicate operations")
      results <- ApiRouter.registered.traverse { api => for
        own <- operation(alice,bob,api.apiName,false)
        _ <- IO.println(s"OWN ${api.apiName}: ${own.fold(e=>e.getClass.getSimpleName+": "+e.getMessage,_=>"OK")}")
        _ <- own match
          case Left(e: AssertionError) => IO.raiseError(e)
          case _ => IO.unit
        ab <- operation(alice,bob,api.apiName,true)
        ba <- operation(bob,alice,api.apiName,true)
        _ <- List(ab,ba).traverse_ {
          case Left(e: AssertionError) => IO.raiseError(e)
          case Left(e: HttpError) => IO.unit
          case Left(e: java.sql.SQLException) if Set("23503","23505","42501")(e.getSQLState) => IO.unit
          case Left(e) => IO.raiseError(new AssertionError("Unexpected foreign-path failure for "+api.apiName,e))
          case Right(_) => IO.unit // list/create/no-op operations may safely succeed with only the caller's data
        }
        forged <- DatabaseSession.withUserConnection(alice)(c => api.execute(Json.obj("owner_id"->bob.id.toString.asJson),c,alice)).attempt
        missing <- DatabaseSession.withTransactionConnection(c => api.execute(Json.obj(),c,alice)).attempt
        anon <- APIMessageRouter.routes(List(api)).orNotFound.run(Request[IO](Method.POST,Uri.unsafeFromString("/api/"+api.apiName)))
        _ <- check(forged.left.exists(_.isInstanceOf[HttpError.BadRequest]) && missing.left.exists(_.isInstanceOf[HttpError.Unauthorized]) && anon.status==Status.Unauthorized,"ownership/identity/anonymous guards: "+api.apiName)
      yield (api.apiName,own.isRight) }
      failed=results.filterNot(_._2).map(_._1)
      _ <- check(failed.isEmpty,"all registered owned-operation fixtures succeed: "+failed.mkString(","))
      _ <- IO.println(s"PASS: ${results.size} registered APIs tested with owned payloads, Alice→Bob and Bob→Alice forged references, forged owner fields, missing identity and anonymous HTTP")
    yield ()

  private def databaseBoundaries: IO[Unit] =
    for
      _ <- DatabaseSession.withTransactionConnection(OwnershipSchema.verifyRuntime)
      none <- DatabaseSession.withTransactionConnection(c => snapshot(c))
      _ <- check(!none.contains("PRIVATE") && !none.contains("00000000-0000-0000-0000-0000000000a1"),"missing identity denies base-table reads")
      insert <- DatabaseSession.withTransactionConnection(c => D2Database.exec(c,"insert into commitments(id,title,description,area,status,priority,consequence_of_delay,next_action,plan_b,created_at,updated_at) values(gen_random_uuid(),'No owner','','work','active','high','','','',now(),now())")).attempt
      _ <- check(insert.isLeft,"missing identity denies inserts")
      _ <- D2Database.admin.use { c => for
        _ <- IO.blocking(c.setAutoCommit(false))
        rejected <- OwnershipSchema.verifyRuntime(c).attempt
        _ <- check(rejected.isLeft,"startup rejects a privileged migration role as the runtime")
        _ <- TenantContext.install(c,alice)
        view <- D2Database.rows(c,"select title from public.commitments")(_.getString(1))
        base <- D2Database.rows(c,"select title from tk_data.commitments")(_.getString(1))
        _ <- check(!view.exists(_.contains("BOB_PRIVATE")) && base.exists(_.contains("BOB_PRIVATE")),"owner-filtered views enforce the first boundary even for a superuser bypassing RLS")
        _ <- IO.blocking(c.rollback())
      yield () }
      _ <- List(
        s"insert into tk_data.dependencies(owner_id,commitment_id,blocking_commitment_id,created_at) values('${alice.id}','${D2Fixtures.id(alice,"task")}','${D2Fixtures.id(bob,"task")}',now())",
        s"update tk_data.academic_courses set semester_id='${D2Fixtures.id(bob,"semester")}' where id='${D2Fixtures.id(alice,"course")}'",
        s"update tk_data.academic_milestones set course_id='${D2Fixtures.id(bob,"course")}' where id='${D2Fixtures.id(alice,"milestone")}'",
        s"insert into tk_data.commitment_study_events(commitment_id,source_commitment_id,before_data,after_data) values(null,'${D2Fixtures.id(bob,"task")}','{}','{}')",
        s"update tk_data.focus_sessions set commitment_id='${D2Fixtures.id(bob,"task")}' where id='${D2Fixtures.id(alice,"focus")}'",
        s"update tk_data.commitments set owner_id='${bob.id}' where id='${D2Fixtures.id(alice,"task")}'"
      ).zipWithIndex.traverse_ { (sql,i) => DatabaseSession.withUserConnection(alice)(c => D2Database.exec(c,sql)).attempt.flatMap(r => check(r.isLeft,"base-table relationship/owner attack rejected #"+i)) }
      _ <- rollback(alice) { c => for
        _ <- D2Database.exec(c,s"delete from commitments where id='${D2Fixtures.id(alice,"completed")}'")
        rows <- D2Database.rows(c,s"select commitment_id is null from commitment_completion_events where source_commitment_id='${D2Fixtures.id(alice,"completed")}'")(_.getBoolean(1))
        _ <- check(rows.nonEmpty && rows.forall(identity),"detached completion snapshots retain ownership after live task deletion")
        _ <- TenantContext.install(c,bob)
        other <- snapshot(c)
        _ <- check(!other.contains("ALICE_PRIVATE"),"detached snapshots remain invisible to the other user")
      yield Json.Null }.flatMap(r => IO.fromEither(r).void)
    yield ()

  private def poolChecks: IO[Unit] =
    def pid(c: Connection)=D2Database.rows(c,"select pg_backend_pid()")(_.getInt(1)).map(_.head)
    for
      first <- DatabaseSession.withUserConnection(alice)(pid)
      rolled <- DatabaseSession.withUserConnection(alice)(c => D2Database.exec(c,s"update commitments set title='ROLLBACK_SENTINEL' where id='${D2Fixtures.id(alice,"task")}'") *> IO.raiseError[Unit](new RuntimeException("synthetic rollback"))).attempt
      second <- DatabaseSession.withUserConnection(bob)(c => (pid(c),snapshot(c)).tupled)
      clear <- DatabaseSession.withTransactionConnection(c => (pid(c),snapshot(c)).tupled)
      own <- DatabaseSession.withUserConnection(alice)(snapshot)
      _ <- check(rolled.isLeft && !own.contains("ROLLBACK_SENTINEL") && !second._2.contains("ALICE_PRIVATE") && !clear._2.contains("PRIVATE"),"rollback and pooled identity reset")
      _ <- if sys.env.get("DB_MAX_POOL_SIZE").contains("1") then check(first==second._1 && first==clear._1,"same physical pooled connection reused safely") else IO.unit
      entered <- Deferred[IO,Unit]
      fiber <- DatabaseSession.withUserConnection(alice)(c => D2Database.exec(c,s"update commitments set title='CANCEL_SENTINEL' where id='${D2Fixtures.id(alice,"task")}'") *> entered.complete(()) *> IO.never[Unit]).start
      _ <- entered.get *> fiber.cancel
      cancelled <- DatabaseSession.withUserConnection(alice)(snapshot)
      _ <- check(!cancelled.contains("CANCEL_SENTINEL"),"cancellation rolls back before returning the pooled connection")
      barrier <- Deferred[IO,Unit]
      arrivals <- Ref.of[IO,Int](0)
      pids <- List(alice,bob).parTraverse { user => DatabaseSession.withUserConnection(user) { c => for
        p <- pid(c)
        _ <- D2Fixtures.api("startfocussessionapi").execute(Json.obj("commitmentId"->D2Fixtures.id(user,"task").asJson),c,user)
        claim <- D2Fixtures.payload(c,user,"claimtaskrewardapi")
        _ <- D2Fixtures.api("claimtaskrewardapi").execute(claim.deepMerge(Json.obj("requestId"->"00000000-0000-0000-0000-000000001234".asJson)),c,user)
        _ <- D2Database.exec(c,"set constraints all immediate")
        n <- arrivals.updateAndGet(_+1)
        _ <- if n==2 then barrier.complete(()).void else IO.unit
        _ <- if sys.env.get("DB_MAX_POOL_SIZE").contains("1") then IO.unit else barrier.get.timeout(10.seconds)
        rows <- snapshot(c)
        _ <- check(!rows.contains(if user.id==alice.id then "BOB_PRIVATE" else "ALICE_PRIVATE"),"concurrent request has only its owner's data")
        result <- IO.raiseError[Int](Rollback(p.asJson))
      yield result }.attempt.flatMap {
        case Left(Rollback(value)) => IO.fromEither(value.as[Int])
        case Left(e) => IO.raiseError(e)
        case Right(p) => IO.pure(p)
      } }
      _ <- check(sys.env.get("DB_MAX_POOL_SIZE").contains("1") || pids.distinct.size==2,"concurrent focus sessions and same-request-ID reward claims preserve isolation on independent connections")
    yield ()

  private def exportChecks: IO[Unit] =
    val config=AuthConfig("https://identity.example/","mock","mock","https://app.example")
    val raw="a"*43
    def service(user: UserContext)=new AuthService(config,new AuthStore {
      def saveLogin(a:String,b:String,l:LoginAttempt,n:Instant)=IO.unit
      def consumeLogin(a:String,b:String,n:Instant)=IO.pure(None)
      def rotate(i:Identity,p:Option[String],h:String,n:Instant)=IO.raiseError[SessionIdentity](new AssertionError("unused"))
      def authenticate(h:String,n:Instant)=IO.pure(Option.when(h==AuthSecurity.sessionHash(raw))(SessionIdentity(user.id.toString,config.issuer,"synthetic",user.authenticatedAt)))
      def revoke(h:String)=IO.unit
    },new IdentityProvider {
      def authorizationUrl(s:String,n:String,v:String)="unused"
      def redeem(c:String,a:LoginAttempt,n:Instant)=IO.raiseError[Identity](new AssertionError("unused"))
    })
    def request=Request[IO](Method.POST,Uri.unsafeFromString("/api/exportpersonaldataapi")).withEntity(Json.obj()).putHeaders(
      Header.Raw(CIString("Cookie"),AuthSecurity.sessionCookie+"="+raw),Header.Raw(CIString("Origin"),config.origin),Header.Raw(CIString("X-CSRF-Token"),AuthSecurity.csrf(raw)))
    for
      _ <- D2Database.admin.use(c => D2Database.exec(c,"delete from tk_auth.export_limits"))
      expired <- APIMessageRouter.routes(ApiRouter.registered,Some(service(alice.copy(authenticatedAt=Instant.now().minusSeconds(301))))).orNotFound.run(request)
      _ <- check(expired.status==Status.Forbidden,"export requires recent authentication")
      app=APIMessageRouter.routes(ApiRouter.registered,Some(service(alice.copy(authenticatedAt=Instant.now())))).orNotFound
      response <- app.run(request)
      json <- response.as[Json]
      _ <- check(response.status==Status.Ok && !json.noSpaces.contains("BOB_PRIVATE"),"HTTP export includes only the authenticated owner's records")
      _ <- check(!json.noSpaces.contains("owner_id") && !json.noSpaces.contains("creation_request") && !json.noSpaces.contains("session_hash"),"export excludes unapproved ownership/auth/request metadata")
      _ <- check(response.headers.headers.exists(h => h.name==CIString("Cache-Control") && h.value=="no-store"),"export response is no-store")
      again <- app.run(request)
      _ <- check(again.status==Status.TooManyRequests,"persistent per-user export rate limit")
      bobResponse <- APIMessageRouter.routes(ApiRouter.registered,Some(service(bob.copy(authenticatedAt=Instant.now())))).orNotFound.run(request)
      bobJson <- bobResponse.as[Json]
      _ <- check(bobResponse.status==Status.Ok && !bobJson.noSpaces.contains("ALICE_PRIVATE"),"Bob export is independent and isolated")
      bypass <- DatabaseSession.withUserConnection(alice)(c => D2Fixtures.api("exportpersonaldataapi").execute(Json.obj(),c,alice)).attempt
      _ <- check(bypass.left.exists(_.isInstanceOf[HttpError.Forbidden]),"registered export cannot bypass the server export permit")
    yield ()

  def run: IO[Unit] = for
    _ <- D2Database.bootstrap
    _ <- D2Database.admin.use(c => D2Database.exec(c,s"insert into tk_auth.users(id,issuer,subject) values('${alice.id}','https://synthetic.example/','alice'),('${bob.id}','https://synthetic.example/','bob') on conflict do nothing"))
    _ <- DatabaseSession.initialize.use { _ => for
      _ <- List(alice->"ALICE",bob->"BOB").traverse_ { (u,label) => DatabaseSession.withUserConnection(u) { c =>
        D2Database.rows(c,"select count(*) from commitments")(_.getLong(1)).flatMap(n => if n.head==0 then D2Fixtures.seed(c,u,label) else IO.unit)
      } }
      _ <- databaseBoundaries
      _ <- allOperations
      _ <- poolChecks
      _ <- exportChecks
    yield () }
    _ <- IO.println("PASS: D2 security integration checks complete on the disposable database only")
  yield ()
