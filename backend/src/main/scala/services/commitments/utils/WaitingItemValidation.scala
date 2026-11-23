package services.commitments.utils

import cats.effect.IO
import services.commitments.objects.WaitingItemSaveData
import services.system.HttpError
import java.time.LocalDate

object WaitingItemValidation:
  private[commitments] def validate(data: WaitingItemSaveData): IO[WaitingItemSaveData] =
    IO(LocalDate.now()).flatMap(today => IO.fromEither(validateAt(data, today)))

  private[commitments] def validateAt(data: WaitingItemSaveData, today: LocalDate): Either[HttpError, WaitingItemSaveData] =
    val clean = data.copy(personOrOrganization = data.personOrOrganization.trim, expectedDescription = data.expectedDescription.trim)
    if clean.personOrOrganization.isEmpty || clean.expectedDescription.isEmpty then
      Left(HttpError.BadRequest("Person/organization and expected response are required."))
    else if clean.personOrOrganization.length > 160 then
      Left(HttpError.BadRequest("Person/organization must be at most 160 characters."))
    else if clean.requestDate.isAfter(today) || clean.followUpDate.isBefore(clean.requestDate) then
      Left(HttpError.BadRequest("Request date must not be in the future; follow-up must not precede the request."))
    else Right(clean)
