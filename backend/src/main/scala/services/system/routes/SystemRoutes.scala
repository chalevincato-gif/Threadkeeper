package services.system.routes
import services.system.api.{RegisteredAPIMessage,ExportPersonalDataAPIMessage}
import io.circe.Json
object SystemRoutes:
  val apiMessages: List[RegisteredAPIMessage] = List(RegisteredAPIMessage.noRequest[ExportPersonalDataAPIMessage,Json](ExportPersonalDataAPIMessage()))
