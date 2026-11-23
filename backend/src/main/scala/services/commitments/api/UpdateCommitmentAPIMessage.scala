package services.commitments.api

import cats.effect.IO
import services.commitments.objects.{CommitmentId, CommitmentRecord, CommitmentSaveData, Priority}
import services.commitments.tables.commitment.CommitmentTable
import services.system.HttpError
import services.system.api.APIMessage

import java.sql.Connection
import java.time.LocalDate

final case class UpdateCommitmentAPIMessage(
  id: CommitmentId,
  title: String,
  description: String,
  area: String,
  priority: Priority,
  deadline: Option[LocalDate],
  consequenceOfDelay: String,
  nextAction: String,
  nextActionDate: Option[LocalDate],
  estimatedMinutes: Option[Int] = None
) extends APIMessage[CommitmentRecord]:

  override def plan(connection: Connection): IO[CommitmentRecord] =
    for
      clean <- validate
      updated <- CommitmentTable.update(connection, id, clean)
      result <- updated match
        case Some(record) => IO.pure(record)
        case None => IO.raiseError(HttpError.NotFound("Commitment not found."))
    yield result

  private def validate: IO[CommitmentSaveData] =
    val clean = CommitmentSaveData(
      title = title.trim,
      description = description.trim,
      area = area.trim,
      priority = priority,
      deadline = deadline,
      consequenceOfDelay = consequenceOfDelay.trim,
      nextAction = nextAction.trim,
      nextActionDate = nextActionDate,
      estimatedMinutes = estimatedMinutes
    )
    if clean.title.isEmpty then IO.raiseError(HttpError.BadRequest("Title is required."))
    else if clean.title.length > 200 || clean.area.length > 80 then
      IO.raiseError(HttpError.BadRequest("Title must be at most 200 characters and area at most 80 characters."))
    else if estimatedMinutes.exists(n => n < 1 || n > 10080) then
      IO.raiseError(HttpError.BadRequest("Estimated minutes must be between 1 and 10080."))
    else IO.pure(clean)
