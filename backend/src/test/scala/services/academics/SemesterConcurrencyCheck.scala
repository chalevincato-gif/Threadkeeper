package services.academics
import cats.effect.{IO,IOApp,Resource,Deferred}
import cats.syntax.all.*
import services.academics.api.SaveSemesterAPIMessage
import services.academics.objects.SemesterId
import services.academics.tables.semester.SemesterTable
import services.system.DatabaseSession
import java.time.LocalDate
import java.util.UUID
object SemesterConcurrencyCheck extends IOApp.Simple:
  def run: IO[Unit] = AcademicTestSupport.isolated(
    Resource.make(IO(UUID.randomUUID()).map(SemesterId.apply).flatTap(id=>DatabaseSession.withTransactionConnection(c=>
      SaveSemesterAPIMessage(id,"Concurrency",LocalDate.parse("2026-11-01"),LocalDate.parse("2026-12-01"),"UTC",None).plan(c)).void))(
      id=>DatabaseSession.withTransactionConnection(c=>AcademicTestSupport.sql(c,s"delete from academic_semesters where id='${id.value}'"))
    ).use(id=>for
      gate <- Deferred[IO,Unit]
      entered <- Deferred[IO,Unit]
      first <- DatabaseSession.withTransactionConnection(c=>SemesterTable.findForUpdate(c,id) *> entered.complete(()) *> gate.get *>
        SaveSemesterAPIMessage(id,"First",LocalDate.parse("2026-11-01"),LocalDate.parse("2026-12-01"),"UTC",Some(1)).plan(c)).attempt.start
      _ <- entered.get
      second <- DatabaseSession.withTransactionConnection(c=>SaveSemesterAPIMessage(id,"Second",LocalDate.parse("2026-11-01"),LocalDate.parse("2026-12-01"),"UTC",Some(1)).plan(c)).attempt.start
      _ <- gate.complete(())
      one <- first.joinWithNever
      two <- second.joinWithNever
      _ <- AcademicTestSupport.check(one.isRight && two.isLeft,"independent concurrent edits: one winner, stale version rejected")
    yield ()))
