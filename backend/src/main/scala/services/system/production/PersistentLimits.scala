package services.system.production

import cats.effect.{IO,Resource}
import java.nio.charset.StandardCharsets.UTF_8
import java.security.MessageDigest
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import java.util.Base64
import services.system.DatabaseSession

object PersistentLimits:
  final case class Rejected() extends RuntimeException
  def key(secret: String,value: String): String =
    val mac=Mac.getInstance("HmacSHA256")
    mac.init(new SecretKeySpec(secret.getBytes(UTF_8),"HmacSHA256"))
    Base64.getUrlEncoder.withoutPadding.encodeToString(mac.doFinal(value.getBytes(UTF_8)))
  /** Database time, atomic window increment, persists across workers and restarts. No raw IP storage. */
  def allow(bucket: String, limit: Int, seconds: Int=60): IO[Boolean] =
    DatabaseSession.withTransactionConnection { c =>
      Resource.fromAutoCloseable(IO.blocking(c.prepareStatement("""insert into tk_auth.rate_limits(bucket,window_start,hits)
        values(?,to_timestamp(floor(extract(epoch from clock_timestamp()) / ?) * ?),1)
        on conflict(bucket) do update set
          hits=case when tk_auth.rate_limits.window_start=excluded.window_start then tk_auth.rate_limits.hits+1 else 1 end,
          window_start=excluded.window_start
        returning hits<=?"""))).use(s => IO.blocking {s.setString(1,bucket);s.setInt(2,seconds);s.setInt(3,seconds);s.setInt(4,limit)} *>
          Resource.fromAutoCloseable(IO.blocking(s.executeQuery())).use(r => IO.blocking {r.next();r.getBoolean(1)}))
    }
