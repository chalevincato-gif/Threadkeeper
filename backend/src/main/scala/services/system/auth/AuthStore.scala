package services.system.auth

import cats.effect.{IO, Resource}
import java.sql.{Connection, PreparedStatement, ResultSet, Timestamp}
import java.time.Instant
import java.util.UUID
import services.system.DatabaseSession

trait AuthStore:
  def saveLogin(stateHash: String, browserHash: String, attempt: LoginAttempt, now: Instant): IO[Unit]
  def consumeLogin(stateHash: String, browserHash: String, now: Instant): IO[Option[LoginAttempt]]
  def rotate(identity: Identity, previousHash: Option[String], newHash: String, now: Instant): IO[SessionIdentity]
  def authenticate(hash: String, now: Instant): IO[Option[SessionIdentity]]
  def revoke(hash: String): IO[Unit]
  def revokeAll(userId: String): IO[Unit] = IO.raiseError(new UnsupportedOperationException("Session revocation is unavailable"))

final class PostgresAuthStore(config: AuthConfig) extends AuthStore:
  private def statement[A](c: Connection, sql: String, values: List[Any])(run: PreparedStatement => IO[A]): IO[A] =
    Resource.fromAutoCloseable(IO.blocking(c.prepareStatement(sql))).use { s =>
      IO.blocking(values.zipWithIndex.foreach((v,i) => s.setObject(i+1,v))) *> run(s)
    }
  private def update(c: Connection, sql: String, values: Any*): IO[Unit] =
    statement(c,sql,values.toList)(s => IO.blocking(s.executeUpdate()).void)
  private def one[A](c: Connection, sql: String, values: List[Any])(read: ResultSet => A): IO[Option[A]] =
    statement(c,sql,values)(s => Resource.fromAutoCloseable(IO.blocking(s.executeQuery())).use(r => IO.blocking(if r.next() then Some(read(r)) else None)))
  private def time(now: Instant): Timestamp = Timestamp.from(now)

  def saveLogin(stateHash: String, browserHash: String, attempt: LoginAttempt, now: Instant): IO[Unit] =
    DatabaseSession.withTransactionConnection { c =>
      update(c,"delete from tk_auth.login_attempts where expires_at <= ? or browser_hash = ?",time(now),browserHash) *>
        update(c,"insert into tk_auth.login_attempts(state_hash,browser_hash,nonce_hash,verifier,expires_at) values (?,?,?,?,?)",
          stateHash,browserHash,attempt.nonceHash,attempt.verifier,time(now.plusSeconds(600)))
    }
  def consumeLogin(stateHash: String, browserHash: String, now: Instant): IO[Option[LoginAttempt]] =
    DatabaseSession.withTransactionConnection(c => one(c,
      "delete from tk_auth.login_attempts where state_hash=? and browser_hash=? and expires_at>? returning nonce_hash,verifier",
      List(stateHash,browserHash,time(now)))(r => LoginAttempt(r.getString(1),r.getString(2))))

  def rotate(identity: Identity, previousHash: Option[String], newHash: String, now: Instant): IO[SessionIdentity] =
    DatabaseSession.withTransactionConnection { c =>
      for
        user <- one(c,"insert into tk_auth.users(id,issuer,subject) values (?,?,?) on conflict(issuer,subject) do update set subject=excluded.subject returning id",
          List(UUID.randomUUID(),identity.issuer,identity.subject))(_.getObject(1).toString).flatMap(v => IO.fromOption(v)(AuthFailure()))
        _ <- previousHash.fold(IO.unit)(h => update(c,"delete from tk_auth.sessions where session_hash=?",h))
        _ <- update(c,"delete from tk_auth.sessions where created_at<=? or last_seen_at<=?",time(now.minusSeconds(config.absoluteSeconds)),time(now.minusSeconds(config.idleSeconds)))
        _ <- update(c,"insert into tk_auth.sessions(session_hash,user_id,created_at,last_seen_at,authenticated_at) values (?,?,?,?,?)",newHash,UUID.fromString(user),time(now),time(now),time(identity.authenticatedAt))
      yield SessionIdentity(user,identity.issuer,identity.subject,identity.authenticatedAt)
    }
  def authenticate(hash: String, now: Instant): IO[Option[SessionIdentity]] =
    // Requests may acquire the session row out of timestamp order. Never move last_seen_at backwards.
    DatabaseSession.withTransactionConnection(c => one(c,
      """update tk_auth.sessions s set last_seen_at=greatest(s.last_seen_at,?) from tk_auth.users u
         where s.session_hash=? and s.user_id=u.id and s.created_at>? and s.last_seen_at>?
         returning u.id,u.issuer,u.subject,s.authenticated_at""",
      List(time(now),hash,time(now.minusSeconds(config.absoluteSeconds)),time(now.minusSeconds(config.idleSeconds))))
      (r => SessionIdentity(r.getObject(1).toString,r.getString(2),r.getString(3),r.getTimestamp(4).toInstant)))
  def revoke(hash: String): IO[Unit] =
    DatabaseSession.withTransactionConnection(c => update(c,"delete from tk_auth.sessions where session_hash=?",hash))
  override def revokeAll(userId: String): IO[Unit] =
    DatabaseSession.withTransactionConnection(c => update(c,"delete from tk_auth.sessions where user_id=?",UUID.fromString(userId)))

object AuthSchema:
  private val ddl = """
    create schema if not exists tk_auth;
    create table if not exists tk_auth.users (
      id uuid primary key, issuer text not null, subject text not null, unique(issuer,subject));
    create table if not exists tk_auth.sessions (
      session_hash text primary key, user_id uuid not null references tk_auth.users(id) on delete cascade,
      created_at timestamptz not null, last_seen_at timestamptz not null);
    create index if not exists sessions_user_idx on tk_auth.sessions(user_id);
    create index if not exists sessions_seen_idx on tk_auth.sessions(last_seen_at);
    create table if not exists tk_auth.login_attempts (
      state_hash text primary key, browser_hash text not null unique, nonce_hash text not null,
      verifier text not null, expires_at timestamptz not null);
    create index if not exists attempts_expiry_idx on tk_auth.login_attempts(expires_at);
    create table if not exists tk_auth.schema_version(version integer primary key check(version=1));
    insert into tk_auth.schema_version values(1) on conflict do nothing;
    """
  def verify(c: Connection): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(c.createStatement())).use { s =>
      Resource.fromAutoCloseable(IO.blocking(s.executeQuery("select version from tk_auth.schema_version"))).use(r =>
        IO.blocking(r.next() && r.getInt(1)==1).flatMap(ok => IO.raiseUnless(ok)(new IllegalStateException("Run the explicit auth migration on a new public database"))))
    }
  def migrate(c: Connection): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(c.createStatement())).use { s =>
      // Refuse the legacy application's schema, even if somebody renames that database.
      Resource.fromAutoCloseable(IO.blocking(s.executeQuery("select count(*) from pg_tables where schemaname='public'"))).use(r =>
        IO.blocking { r.next(); r.getInt(1) == 0 }.flatMap(empty => IO.raiseUnless(empty)(new IllegalStateException("Auth bootstrap requires an empty public schema; never use Personal")))) *>
        IO.blocking(s.execute(ddl)).void
    }

object ApplyAuthMigration extends cats.effect.IOApp.Simple:
  def run: IO[Unit] =
    AuthConfig.load *> IO.raiseUnless(sys.env.get("AUTH_SCHEMA_ACTION").contains("initialize-new-public"))(
      new IllegalArgumentException("Explicit AUTH_SCHEMA_ACTION=initialize-new-public required")) *>
      DatabaseSession.initialize.use(_ => DatabaseSession.withTransactionConnection(AuthSchema.migrate))
