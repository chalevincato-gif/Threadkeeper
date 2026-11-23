package services.schedule
import cats.effect.{IO,IOApp,Resource}
import services.schedule.api.*
import services.schedule.objects.*
import services.schedule.tables.scheduleexception.{ScheduleExceptionTable,ScheduleExceptionTableInitializer}
import services.system.DatabaseConfig
import java.sql.DriverManager
import java.time.{Instant,LocalDate,LocalTime,DayOfWeek}
object ScheduleExceptionDatabaseCheck extends IOApp.Simple:
  private def check(ok: Boolean,label: String): IO[Unit] = IO.raiseUnless(ok)(new AssertionError(label)) *> IO.println("PASS "+label)
  def run: IO[Unit] = DatabaseConfig.default.flatMap { cfg =>
    IO.raiseUnless(cfg.port==15432 && cfg.user=="threadkeeper_test" && sys.env.get("THREADKEEPER_ISOLATED_TESTS").contains("1"))(new IllegalArgumentException("Verified isolated database only")) *>
      Resource.make(IO.blocking {val c=DriverManager.getConnection(cfg.url,cfg.user,cfg.password);c.setAutoCommit(false);c})(c=>IO.blocking(c.rollback()).guarantee(IO.blocking(c.close()))).use { c =>
        val date=LocalDate.parse("2026-11-01")
        val source=TimeInterval(Instant.parse("2026-11-01T00:00:00Z"),Instant.parse("2026-11-02T00:00:00Z"))
        val target=TimeInterval(Instant.parse("2026-11-09T00:00:00Z"),Instant.parse("2026-11-10T00:00:00Z"))
        val moved=TimeInterval(target.start.plusSeconds(3600),target.start.plusSeconds(7200))
        for
          _ <- ScheduleExceptionTableInitializer.initialize(c)
          _ <- ScheduleExceptionTableInitializer.initialize(c)
          event <- CreateScheduleEventAPIMessage("ROLLBACK exception",EventKind.Class,"UTC",Recurrence.Weekly(DayOfWeek.SUNDAY,LocalTime.of(9,0),LocalTime.of(10,0),false,date,Some(date))).plan(c)
          before <- GetScheduleAvailabilityAPIMessage(source,"UTC",source.start).plan(c)
          _ <- SetScheduleExceptionAPIMessage(event.id,date,None).plan(c)
          cancelled <- GetScheduleAvailabilityAPIMessage(source,"UTC",source.start).plan(c)
          _ <- check(cancelled.availableMinutes==before.availableMinutes+60,"cancellation frees availability")
          _ <- check(cancelled.occurrences.exists(o=>o.eventId==event.id && o.exception.contains(OccurrenceExceptionKind.Cancelled)),"cancellation remains visible")
          _ <- SetScheduleExceptionAPIMessage(event.id,date,Some(moved)).plan(c)
          _ <- SetScheduleExceptionAPIMessage(event.id,date,Some(moved)).plan(c)
          original <- ListScheduleEventsAPIMessage(source).plan(c)
          destination <- ListScheduleEventsAPIMessage(target).plan(c)
          _ <- check(!original.occurrences.exists(_.eventId==event.id),"moved original suppressed")
          _ <- check(destination.occurrences.count(_.eventId==event.id)==1 && destination.events.exists(_.id==event.id),"moved beyond validity is retrieved once")
          blockedEdit <- UpdateScheduleEventAPIMessage(event.id,"Rule edit",event.kind,"UTC",Recurrence.Once(source.start,source.end)).plan(c).attempt
          _ <- check(blockedEdit.isLeft,"rule edit with exceptions rejected without loss")
          _ <- DeleteScheduleExceptionAPIMessage(event.id,date).plan(c)
          restored <- ListScheduleEventsAPIMessage(source).plan(c)
          _ <- check(restored.occurrences.exists(o=>o.eventId==event.id && o.exception.isEmpty),"deletion restores original weekly occurrence")
          _ <- SetScheduleExceptionAPIMessage(event.id,date,None).plan(c)
          _ <- DeleteScheduleEventAPIMessage(event.id).plan(c)
          remaining <- ScheduleExceptionTable.relevant(c,source)
          _ <- check(!remaining.exists(_.eventId==event.id),"parent delete cascades exact exception")
          _ <- IO.println("PASS real PostgreSQL exceptions; all fixtures and DDL rolled back")
        yield ()
      }
  }
