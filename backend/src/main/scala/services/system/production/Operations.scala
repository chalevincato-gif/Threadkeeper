package services.system.production

import cats.effect.{IO,Ref}
import io.circe.Json
import io.circe.syntax.*
import java.util.UUID

object OperationalLog:
  /** Deliberately no arbitrary messages, exception objects, URLs, user IDs or payloads. */
  def event(name: String, requestId: Option[String]=None, status: Option[Int]=None): IO[Unit] =
    IO.realTimeInstant.flatMap(now => IO.println(Json.obj("time"->now.toString.asJson,"event"->name.asJson,
      "requestId"->requestId.filter(_.matches("[a-f0-9-]{36}")).asJson,"status"->status.asJson).noSpaces))

final class Metrics private (values: Ref[IO,Map[Int,Long]]):
  def record(status: Int): IO[Unit]=values.update(m=>m.updated(status/100,m.getOrElse(status/100,0L)+1))
  def render: IO[String]=values.get.map(m => "# TYPE threadkeeper_requests_total counter\n" +
    (1 to 5).map(n=>s"threadkeeper_requests_total{status_class=\"${n}xx\"} ${m.getOrElse(n,0L)}").mkString("\n")+"\n")
object Metrics:
  def create: IO[Metrics]=Ref.of[IO,Map[Int,Long]](Map.empty).map(new Metrics(_))
