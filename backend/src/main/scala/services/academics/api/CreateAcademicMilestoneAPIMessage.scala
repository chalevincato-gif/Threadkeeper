package services.academics.api
import cats.effect.IO
import io.circe.Json
import io.circe.syntax.*
import services.academics.objects.*
import services.academics.tables.academicmilestone.AcademicMilestoneTable
import services.academics.utils.AcademicAccess
import services.commitments.api.CreateCommitmentAPIMessage
import services.commitments.objects.CommitmentId
import services.commitments.tables.commitment.CommitmentTable
import services.system.HttpError
import services.system.api.APIMessage
import java.sql.Connection
final case class CreateAcademicMilestoneAPIMessage(milestoneId: AcademicMilestoneId,courseId: AcademicCourseId,kind: AcademicKind,parentId: Option[AcademicMilestoneId],commitmentId: Option[CommitmentId],newTask: Option[AcademicTaskInput]) extends APIMessage[AcademicMilestoneRecord]:
  def plan(connection: Connection): IO[AcademicMilestoneRecord] =
    for
      _ <- IO.raiseUnless(commitmentId.isDefined != newTask.isDefined)(HttpError.BadRequest("Choose an existing task or create one"))
      course <- AcademicAccess.course(connection,courseId)
      all <- AcademicMilestoneTable.list(connection)
      canonical = Json.obj("courseId"->courseId.asJson,"kind"->kind.asJson,"parentId"->parentId.asJson,"commitmentId"->commitmentId.asJson,"newTask"->newTask.asJson)
      existing <- AcademicMilestoneTable.findForUpdate(connection,milestoneId)
      saved <- existing match
        case Some(record) => IO.raiseUnless(record.creationRequest==canonical)(HttpError.Conflict("Milestone ID used by a different request")).as(record)
        case None =>
          for
            _ <- IO.fromEither(AcademicAccess.parent(all,milestoneId,courseId,parentId))
            task <- commitmentId match
              case Some(id) => CommitmentTable.findByIdForUpdate(connection,id).flatMap(value=>IO.fromOption(value)(HttpError.NotFound("Task not found")))
              case None => IO.fromOption(newTask)(HttpError.BadRequest("Task required")).flatMap(input =>
                CreateCommitmentAPIMessage(input.title,"",course.code.take(80),input.priority,input.deadline,"",input.title,None,input.estimatedMinutes).plan(connection))
            _ <- IO.raiseWhen(all.exists(_.commitmentId==task.id))(HttpError.Conflict("Task is already linked to academic work"))
            inserted <- AcademicMilestoneTable.insert(connection,AcademicMilestoneRecord(milestoneId,courseId,task.id,kind,parentId,1,canonical))
          yield inserted
    yield saved
