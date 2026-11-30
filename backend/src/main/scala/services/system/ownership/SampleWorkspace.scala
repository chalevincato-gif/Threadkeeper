package services.system.ownership

import cats.effect.{IO, Resource}
import cats.syntax.all.*
import io.circe.Json
import io.circe.parser.parse
import java.sql.Connection
import java.time.{LocalDate, ZoneId}
import java.util.UUID
import scala.collection.mutable
import scala.io.Source
import scala.util.matching.Regex
import services.system.HttpError
import services.system.api.RegisteredAPIMessage

object SampleWorkspace:
  // Auth0 issuers must be HTTPS. This private namespace cannot issue a login.
  private val issuer = "urn:threadkeeper:sample-workspace"

  private def owner(c: Connection, sql: String, account: UserContext): IO[Option[UUID]] =
    Resource.fromAutoCloseable(IO.blocking(c.prepareStatement(sql))).use { statement =>
      IO.blocking {
        statement.setString(1, issuer)
        statement.setString(2, account.id.toString)
      } *> Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use { rows =>
        IO.blocking(Option.when(rows.next())(rows.getObject(1, classOf[UUID])))
      }
    }

  def enter(c: Connection, account: UserContext): IO[UserContext] =
    owner(c, "select id from tk_auth.users where issuer=? and subject=?", account)
      .flatMap(id => IO.fromOption(id)(HttpError.NotFound("Open the Sample workspace first.")))
      .map(id => account.copy(id = id))
      .flatTap(TenantContext.install(c, _))

  def open(c: Connection, account: UserContext, apis: Map[String, RegisteredAPIMessage]): IO[Unit] =
    owner(c, """insert into tk_auth.users(id,issuer,subject) values(gen_random_uuid(),?,?)
      on conflict(issuer,subject) do nothing returning id""", account).flatMap {
      case None => IO.unit
      case Some(id) => TenantContext.install(c, account.copy(id = id)) *> seed(c, apis)
    }

  // The original seed-demo-workspace.mjs operations, in order for an empty workspace.
  // Bind fresh IDs and dates at provisioning time. The resource contains only synthetic data.
  private val placeholder = "@(id:[0-9]+|day:-?[0-9]+|monday|firstChoice)@".r

  private def seed(c: Connection, apis: Map[String, RegisteredAPIMessage]): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(Source.fromResource("sample-workspace.jsonl", getClass.getClassLoader)(scala.io.Codec.UTF8)))
      .use(source => IO.blocking(source.getLines().toList)).flatMap { lines =>
        val today = LocalDate.now(ZoneId.of("Asia/Shanghai"))
        val values = mutable.Map.empty[String, String]
        def expand(value: String): String = placeholder.replaceAllIn(value, m =>
          val key = m.group(1)
          val replacement = key match
            case "monday" => today.plusDays(8 - today.getDayOfWeek.getValue).toString
            case day if day.startsWith("day:") => today.plusDays(day.drop(4).toLong).toString
            case "firstChoice" => values(key)
            case id => values.getOrElseUpdate(id, UUID.randomUUID().toString)
          Regex.quoteReplacement(replacement))

        lines.traverse_ { line =>
          IO.fromEither(parse(line)).flatMap { row =>
            val fields = row.hcursor
            fields.get[String]("sql").toOption match
              case Some(sql) =>
                Resource.fromAutoCloseable(IO.blocking(c.createStatement())).use(s => IO.blocking(s.execute(expand(sql)))).void
              case None =>
                for
                  name <- IO.fromEither(fields.get[String]("api"))
                  body <- IO.fromEither(fields.get[Json]("body"))
                  expanded <- IO.defer(IO.fromEither(parse(expand(body.noSpaces))))
                  result <- apis(name).planJson(expanded, c)
                  _ <- fields.get[String]("save").toOption.traverse_ { slot =>
                    IO.fromEither(result.hcursor.get[String]("id")).flatMap(id => IO { values(slot.stripPrefix("@").stripSuffix("@")) = UUID.fromString(id).toString })
                  }
                  _ <- IO.whenA(name == "createtaskrewardapi" && !values.contains("firstChoice")) {
                    IO.fromEither(result.hcursor.downField("reward").downField("choices").downArray.get[String]("choiceId"))
                      .flatMap(id => IO { values("firstChoice") = UUID.fromString(id).toString })
                  }
                yield ()
          }
        }
      }
