package services.academics
import cats.effect.{IO,IOApp}
import services.academics.api.*
import services.academics.objects.*
import services.academics.tables.semester.SemesterTable
import services.academics.tables.academicmilestone.AcademicMilestoneTable
import services.commitments.api.*
import services.commitments.objects.*
import services.system.DatabaseSession
import java.time.LocalDate
import java.util.UUID
object SemesterDatabaseCheck extends IOApp.Simple:
  def run: IO[Unit] = AcademicTestSupport.isolated(AcademicTestSupport.rollback(c=>for
    sid <- IO(UUID.randomUUID()).map(SemesterId.apply)
    cid <- IO(UUID.randomUUID()).map(AcademicCourseId.apply)
    mid <- IO(UUID.randomUUID()).map(AcademicMilestoneId.apply)
    date=LocalDate.parse("2026-11-01")
    semester <- SaveSemesterAPIMessage(sid,"Autumn",date,date.plusDays(90),"Asia/Shanghai",None).plan(c)
    replay <- SaveSemesterAPIMessage(sid,"Autumn",date,date.plusDays(90),"Asia/Shanghai",None).plan(c)
    _ <- AcademicTestSupport.check(semester==replay,"semester creation retry")
    _ <- AcademicTestSupport.reject(c,SaveSemesterAPIMessage(sid,"Bad",date.plusDays(1),date,"Not/Zone",Some(1)).plan(c),"invalid semester rejected")
    changed <- SaveSemesterAPIMessage(sid,"Autumn term",date,date.plusDays(90),"Asia/Shanghai",Some(1)).plan(c)
    _ <- AcademicTestSupport.reject(c,SaveSemesterAPIMessage(sid,"Stale",date,date.plusDays(90),"Asia/Shanghai",Some(1)).plan(c),"stale semester edit rejected")
    course <- SaveAcademicCourseAPIMessage(cid,sid,"Mathematics","MAT101","Dr Lin",AcademicColour.Sage,None).plan(c)
    courseEdit <- SaveAcademicCourseAPIMessage(cid,sid,"Mathematics","MAT101","Dr Chen",AcademicColour.Info,Some(1)).plan(c)
    _ <- AcademicTestSupport.check(courseEdit.version==2 && courseEdit.lecturer=="Dr Chen","course persistence/edit")
    request=CreateAcademicMilestoneAPIMessage(mid,cid,AcademicKind.Assignment,None,None,Some(AcademicTaskInput("Report",Priority.High,Some(date.plusDays(20)),Some(90))))
    root <- request.plan(c)
    repeated <- request.plan(c)
    _ <- AcademicTestSupport.check(root==repeated,"milestone retry creates exactly one existing commitment")
    subId <- IO(UUID.randomUUID()).map(AcademicMilestoneId.apply)
    sub <- CreateAcademicMilestoneAPIMessage(subId,cid,AcademicKind.Subtask,Some(mid),None,Some(AcademicTaskInput("Draft",Priority.Medium,Some(date.plusDays(10)),Some(45)))).plan(c)
    _ <- AddDependencyAPIMessage(root.commitmentId,sub.commitmentId).plan(c)
    _ <- AcademicTestSupport.reject(c,EditAcademicMilestoneAPIMessage(mid,AcademicKind.Project,Some(subId),1).plan(c),"parent cycle rejected")
    _ <- AcademicTestSupport.reject(c,CreateAcademicMilestoneAPIMessage(AcademicMilestoneId(UUID.randomUUID()),cid,AcademicKind.Exam,None,Some(root.commitmentId),None).plan(c),"duplicate task link rejected")
    _ <- DeleteCommitmentAPIMessage(sub.commitmentId).plan(c)
    links <- AcademicMilestoneTable.list(c)
    _ <- AcademicTestSupport.check(!links.exists(_.milestoneId==subId),"source task deletion removes only its link")
    _ <- UnlinkAcademicMilestoneAPIMessage(mid,1).plan(c)
    retained <- services.commitments.tables.commitment.CommitmentTable.findById(c,root.commitmentId)
    _ <- AcademicTestSupport.check(retained.nonEmpty,"unlink preserves task and its history")
    protectedLink <- request.copy(milestoneId=AcademicMilestoneId(UUID.randomUUID()),commitmentId=Some(root.commitmentId),newTask=None).plan(c)
    _ <- ArchiveAcademicCourseAPIMessage(cid,2).plan(c)
    _ <- AcademicTestSupport.reject(c,UnlinkAcademicMilestoneAPIMessage(protectedLink.milestoneId,protectedLink.version).plan(c),"archived academic links are read-only")
    _ <- AcademicTestSupport.reject(c,request.copy(milestoneId=AcademicMilestoneId(UUID.randomUUID())).plan(c),"archived course rejects new work")
    _ <- ArchiveSemesterAPIMessage(sid,changed.version).plan(c)
    _ <- AcademicTestSupport.reject(c,SaveAcademicCourseAPIMessage(AcademicCourseId(UUID.randomUUID()),sid,"New","","",AcademicColour.Sage,None).plan(c),"archived semester rejects writes")
    _ <- AcademicTestSupport.reject(c,AcademicTestSupport.sql(c,s"delete from academic_semesters where id='${sid.value}'"),"semester deletion restricted by course ownership")
    exported <- services.system.api.ExportPersonalDataAPIMessage().plan(c).attempt
    _ <- AcademicTestSupport.check(exported.isLeft,"export cannot switch transaction isolation after writes")
  yield ()))
