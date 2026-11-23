package services.focus.api

import cats.effect.IO
import services.commitments.objects.CommitmentId
import services.commitments.tables.commitment.CommitmentTable
import services.focus.objects.apiTypes.WhatIfEvaluation
import services.focus.tables.whatifcomparison.WhatIfComparisonTable
import services.focus.utils.WhatIfRules
import services.system.HttpError
import services.system.api.APIMessage

import java.sql.Connection

final case class CreateWhatIfComparisonAPIMessage(
  commitmentId: Option[CommitmentId],
  optionA: String,
  optionB: String,
  effortA: Int,
  effortB: Int,
  impactA: Int,
  impactB: Int
) extends APIMessage[WhatIfEvaluation]:

  override def plan(connection: Connection): IO[WhatIfEvaluation] =
    for
      cleaned <- validate
      _ <- commitmentId match
        case Some(id) =>
          CommitmentTable.findById(connection, id).flatMap {
            case Some(_) => IO.unit
            case None => IO.raiseError(HttpError.NotFound("Commitment not found."))
          }
        case None => IO.unit
      created <- WhatIfComparisonTable.insert(
        connection,
        commitmentId,
        cleaned._1,
        cleaned._2,
        effortA,
        effortB,
        impactA,
        impactB
      )
    yield WhatIfRules.evaluate(created)

  private def validate: IO[(String, String)] =
    val cleanA = optionA.trim
    val cleanB = optionB.trim
    val scoresInRange = List(effortA, effortB, impactA, impactB).forall(value => value >= 1 && value <= 5)
    if cleanA.isEmpty || cleanB.isEmpty then
      IO.raiseError(HttpError.BadRequest("Both options are required."))
    else if cleanA.length > 200 || cleanB.length > 200 then
      IO.raiseError(HttpError.BadRequest("Options must be at most 200 characters."))
    else if !scoresInRange then
      IO.raiseError(HttpError.BadRequest("Effort and impact values must be between 1 and 5."))
    else if cleanA.equalsIgnoreCase(cleanB) then
      IO.raiseError(HttpError.BadRequest("Options must be different."))
    else IO.pure((cleanA, cleanB))
