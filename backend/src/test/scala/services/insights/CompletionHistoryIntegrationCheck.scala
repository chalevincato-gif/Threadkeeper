package services.insights
import cats.effect.{IO, IOApp, Resource}
import services.commitments.api.*
import services.commitments.objects.*
import services.insights.api.{GetFocusReviewAPIMessage, GetWeeklyReviewAPIMessage}
import java.time.ZoneId

object CompletionHistoryIntegrationCheck extends IOApp.Simple:
  def run: IO[Unit] = StudyTestSupport.isolated(StudyTestSupport.rollback(c => for
    now <- IO.realTimeInstant
    today = now.atZone(ZoneId.of("Asia/Shanghai")).toLocalDate
    before <- GetWeeklyReviewAPIMessage(Some("Asia/Shanghai")).plan(c)
    old <- CreateCommitmentAPIMessage("ROLLBACK old completion", "", "study", Priority.High, None, "", "Read", None, Some(30)).plan(c)
    _ <- CompleteCommitmentAPIMessage(old.id).plan(c)
    _ <- Resource.fromAutoCloseable(IO.blocking(c.prepareStatement("update commitment_completion_events set completed_at=? where source_commitment_id=?"))).use { s => IO.blocking {
      s.setObject(1, java.time.OffsetDateTime.ofInstant(now.minusSeconds(30L*86400), ZoneId.of("UTC"))); s.setObject(2, old.id.value); s.executeUpdate()
    }.void }
    _ <- UpdateCommitmentAPIMessage(old.id, old.title+" edited", "", old.area, old.priority, None, "", "Read", Some(today), Some(30)).plan(c)
    edited <- GetWeeklyReviewAPIMessage(Some("Asia/Shanghai")).plan(c)
    _ <- StudyTestSupport.check(edited.commitmentsCompleted==before.commitmentsCompleted, "editing an old completed task does not invent a weekly completion")
    task <- CreateCommitmentAPIMessage("ROLLBACK genuine completion", "", "study", Priority.High, None, "", "Read", None, Some(30)).plan(c)
    _ <- CompleteCommitmentAPIMessage(task.id).plan(c)
    _ <- ReopenCommitmentAPIMessage(task.id).plan(c)
    _ <- CompleteCommitmentAPIMessage(task.id).plan(c)
    _ <- DeleteCommitmentAPIMessage(task.id).plan(c)
    after <- GetWeeklyReviewAPIMessage(Some("Asia/Shanghai")).plan(c)
    review <- GetFocusReviewAPIMessage(today.minusDays(6).toString, "Asia/Shanghai").plan(c)
    _ <- StudyTestSupport.check(after.commitmentsCompleted==before.commitmentsCompleted+1, "retries, recompletion and deletion retain one distinct genuine weekly completion")
    day = review.days.find(_.date==today.toString).get
    _ <- StudyTestSupport.check(day.completedCommitmentIds.contains(task.id) && !day.completedCommitmentIds.contains(old.id), "Home and Today receive the same daily historical completion IDs")
    utc <- GetFocusReviewAPIMessage(today.minusDays(6).toString, "UTC").plan(c)
    _ <- StudyTestSupport.check(utc.days.flatMap(_.completedCommitmentIds).contains(task.id), "daily completion history supports UTC date boundaries")
  yield ()))
