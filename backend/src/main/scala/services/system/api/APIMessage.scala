package services.system.api

import cats.effect.IO
import java.sql.Connection

trait APIMessage[Response]:
  def plan(connection: Connection): IO[Response]

object APIMessage:

  private[api] def apiNameFromClassName(className: String): String =
    val objectName = className.stripSuffix("$")
    val baseName = objectName.stripSuffix("APIMessage")
    s"${baseName}API".toLowerCase
