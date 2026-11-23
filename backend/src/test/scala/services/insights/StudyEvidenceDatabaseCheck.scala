package services.insights
import cats.effect.{IO,IOApp}
import services.commitments.api.*
import services.commitments.objects.*
import services.commitments.tables.commitmentstudyevent.CommitmentStudyEventTable
import services.commitments.tables.commitmentcompletion.CommitmentCompletionTable
import java.time.LocalDate
object StudyEvidenceDatabaseCheck extends IOApp.Simple:
  def run: IO[Unit] = StudyTestSupport.isolated(StudyTestSupport.rollback(c=>for
    task <- CreateCommitmentAPIMessage("ROLLBACK study evidence","","programming",Priority.High,None,"","Study",Some(LocalDate.parse("2026-11-09")),Some(60)).plan(c)
    update=UpdateCommitmentAPIMessage(task.id,task.title,"",task.area,task.priority,task.deadline,"","Study",Some(LocalDate.parse("2026-11-10")),Some(60))
    _ <- update.plan(c)
    _ <- update.copy(nextActionDate=Some(LocalDate.parse("2026-11-12"))).plan(c)
    _ <- update.copy(nextActionDate=Some(LocalDate.parse("2026-11-12"))).plan(c)
    dates <- CommitmentStudyEventTable.list(c)
    own=dates.filter(_.sourceCommitmentId==task.id)
    _ <- StudyTestSupport.check(own.size==2,"exact updates do not invent additional postponements")
    _ <- StudyTestSupport.check(own.forall(e=>e.before.nextActionDate.exists(d=>e.after.nextActionDate.exists(_.isAfter(d)))),"original and revised planning dates captured")
    _ <- update.copy(estimatedMinutes=Some(90)).plan(c)
    _ <- CompleteCommitmentAPIMessage(task.id).plan(c)
    _ <- CompleteCommitmentAPIMessage(task.id).plan(c)
    _ <- update.copy(estimatedMinutes=Some(120)).plan(c)
    events <- CommitmentStudyEventTable.list(c)
    completed=events.filter(e=>e.sourceCommitmentId==task.id && e.before.status!=CommitmentStatus.Completed && e.after.status==CommitmentStatus.Completed)
    _ <- StudyTestSupport.check(completed.size==1 && completed.head.after.estimatedMinutes.contains(90),"completion estimate snapshot survives subsequent edits and retries")
    legacy <- CommitmentCompletionTable.list(c)
    _ <- StudyTestSupport.check(legacy.count(_.sourceCommitmentId==task.id)==1,"existing completion evidence and reward trigger retained")
    _ <- DeleteCommitmentAPIMessage(task.id).plan(c)
    retained <- CommitmentStudyEventTable.list(c)
    _ <- StudyTestSupport.check(retained.filter(_.sourceCommitmentId==task.id).forall(_.commitmentId.isEmpty),"source evidence retained safely on task deletion")
  yield ()))
