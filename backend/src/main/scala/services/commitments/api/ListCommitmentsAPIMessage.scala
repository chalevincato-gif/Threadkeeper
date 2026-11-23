package services.commitments.api

import cats.effect.IO
import services.commitments.objects.apiTypes.{CommitmentListResponse, CommitmentWithRisk}
import services.commitments.tables.commitment.CommitmentTable
import services.commitments.utils.CommitmentViews
import services.system.api.APIMessage

import java.sql.Connection

final case class ListCommitmentsAPIMessage(
  keyword: String,
  assessmentDate: Option[java.time.LocalDate] = None
) extends APIMessage[CommitmentListResponse]:

  override def plan(connection: Connection): IO[CommitmentListResponse] =
    for
      commitments <- CommitmentTable.list(connection, keyword)
      views <- CommitmentViews.withRisk(connection, commitments, assessmentDate)
    yield CommitmentListResponse(views)
