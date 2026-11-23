package services.system.ownership

import cats.effect.{IO, Resource}
import java.sql.Connection
import java.time.Instant
import java.util.UUID
import services.system.HttpError

/** Constructed only from a server-validated session, never decoded from request JSON. */
final case class UserContext private[system](id: UUID, authenticatedAt: Instant, exportAllowed: Boolean = false)

object TenantContext:
  def install(c: Connection, user: UserContext): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(c.prepareStatement("select set_config('threadkeeper.user_id',?,true)"))).use(s =>
      IO.blocking {s.setString(1,user.id.toString);s.execute()}).void *>
      Resource.fromAutoCloseable(IO.blocking(c.prepareStatement("select set_config('threadkeeper.export_allowed',?,true)"))).use(s =>
        IO.blocking {s.setString(1,user.exportAllowed.toString);s.execute()}).void
  def require(c: Connection, user: UserContext): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(c.createStatement())).use(s =>
      Resource.fromAutoCloseable(IO.blocking(s.executeQuery("select tk_auth.current_user_id()::text"))).use(r =>
        IO.blocking {r.next();r.getString(1)}.flatMap(id => IO.raiseUnless(id==user.id.toString)(HttpError.Unauthorized("Authentication required")))))
