package services.system.production
import cats.effect.IO
import io.circe.Json
import services.system.HttpError
object ResponseBudget:
  def validate(json: Json,isExport: Boolean): IO[Unit] =
    def tooMany(j: Json): Boolean=j.asArray.exists(a=>a.size>2000 || a.exists(tooMany)) || j.asObject.exists(_.values.exists(tooMany))
    IO.raiseWhen((!isExport && tooMany(json)) || json.noSpaces.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>(if isExport then 8*1024*1024 else 2*1024*1024))(
      HttpError.BadRequest("Result limit exceeded; narrow the date range or search. Paginated requests allow at most 200 items."))
