package services.system.api

import cats.effect.IO
import io.circe.{Decoder, Encoder, Json}
import io.circe.syntax.*
import services.system.HttpError
import java.sql.Connection
import scala.reflect.ClassTag
import services.system.ownership.{TenantContext,UserContext}

final case class RegisteredAPIMessage(
  apiName: String,
  planJson: (Json, Connection) => IO[Json]
):
  def execute(payload: Json, connection: Connection, user: UserContext): IO[Json] =
    def hasOwner(json: Json): Boolean = json.asObject.exists(_.toList.exists((key,value) =>
      Set("owner_id","ownerId","user_id","userId").contains(key) || hasOwner(value))) || json.asArray.exists(_.exists(hasOwner))
    TenantContext.require(connection,user) *>
      IO.raiseWhen(payload.hcursor.get[Int]("limit").toOption.exists(n=>n<1 || n>200))(HttpError.BadRequest("Page limit must be between 1 and 200")) *>
      IO.raiseWhen(hasOwner(payload))(HttpError.BadRequest("Ownership fields are not accepted")) *>
      planJson(payload,connection)

object RegisteredAPIMessage:

  def api[Message <: APIMessage[Response], Response](using
    Decoder[Message],
    Encoder[Response],
    ClassTag[Message]
  ): RegisteredAPIMessage =
    RegisteredAPIMessage(
      apiName = nameOf[Message],
      planJson = (payload, connection) =>
        for
          message <- IO.fromEither(
            payload.as[Message].left.map(error => HttpError.BadRequest(s"Invalid request body: ${error.getMessage}"))
          )
          response <- message.plan(connection)
        yield response.asJson
    )

  def noRequest[Message <: NoRequestMessage[Response], Response](message: => Message)(using
    Encoder[Response],
    ClassTag[Message]
  ): RegisteredAPIMessage =
    RegisteredAPIMessage(
      apiName = nameOf[Message],
      planJson = (_, connection) => message.plan(connection).map(_.asJson)
    )

  private def nameOf[Message](using classTag: ClassTag[Message]): String =
    APIMessage.apiNameFromClassName(classTag.runtimeClass.getSimpleName)
