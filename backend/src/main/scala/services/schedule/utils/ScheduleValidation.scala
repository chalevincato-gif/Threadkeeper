package services.schedule.utils
import services.system.HttpError
object ScheduleValidation:
  private[schedule] def input[A](value: Either[String,A]): Either[HttpError,A] =
    value.left.map(detail => HttpError.BadRequest("SCHEDULE_INVALID: " + detail))
