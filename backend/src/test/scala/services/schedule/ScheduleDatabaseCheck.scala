package services.schedule
import cats.effect.{IO, IOApp, Resource}
import services.schedule.api.*
import services.schedule.objects.*
import services.schedule.tables.scheduleevent.ScheduleEventTableInitializer
import services.system.{DatabaseConfig, HttpError}
import services.system.tables.migration.ScheduleMigrationTable
import java.sql.DriverManager
import java.time.{Instant, DayOfWeek, LocalTime, LocalDate}
/** All DDL and fixtures roll back, only on the confirmed disposable cluster. */
object ScheduleDatabaseCheck extends IOApp.Simple:
  private def check(ok: Boolean,label: String): IO[Unit] = IO.raiseUnless(ok)(new AssertionError(label)) *> IO.println("PASS: "+label)
  def run: IO[Unit] =
    IO.raiseUnless(sys.env.get("DB_PORT").contains("15432") && sys.env.get("DB_USER").contains("threadkeeper_test") && sys.env.get("THREADKEEPER_ISOLATED_TESTS").contains("1"))(new IllegalStateException("Disposable database required on verified port 15432")) *>
      Resource.make(DatabaseConfig.default.flatMap(cfg=>IO.blocking {
        val c=DriverManager.getConnection(cfg.url,cfg.user,cfg.password)
        c.setAutoCommit(false)
        c
      }))(c=>IO.blocking(c.rollback()).guarantee(IO.blocking(c.close()))).use { c =>
        val start=Instant.parse("2026-11-02T00:00:00Z")
        val window=TimeInterval(start,start.plusSeconds(86400))
        for
          _ <- ScheduleMigrationTable.prepare(c)
          before <- ScheduleMigrationTable.applied(c)
          _ <- ScheduleEventTableInitializer.initialize(c)
          _ <- if before then IO.unit else ScheduleMigrationTable.record(c)
          _ <- ScheduleEventTableInitializer.initialize(c)
          applied <- ScheduleMigrationTable.applied(c)
          _ <- check(applied,"migration recorded; repeated schema initialization succeeds")
          created <- CreateScheduleEventAPIMessage("ISOLATED schedule fixture",EventKind.Work,"Asia/Shanghai",Recurrence.Once(start,start.plusSeconds(3600))).plan(c)
          weekly <- CreateScheduleEventAPIMessage("ISOLATED overnight fixture",EventKind.Class,"Asia/Shanghai",Recurrence.Weekly(DayOfWeek.SUNDAY,LocalTime.of(23,0),LocalTime.of(9,0),true,LocalDate.of(2026,1,1),None)).plan(c)
          listed <- ListScheduleEventsAPIMessage(window).plan(c)
          _ <- check(listed.events.exists(_.id==created.id) && listed.events.exists(_.id==weekly.id),"persisted one-time and previous-day weekly overlap")
          available <- GetScheduleAvailabilityAPIMessage(window,"Asia/Shanghai",start).plan(c)
          _ <- check(available.occupied.nonEmpty && available.freeSlots.nonEmpty,"availability from persisted events")
          updated <- UpdateScheduleEventAPIMessage(created.id,"Changed",EventKind.Personal,"Asia/Singapore",Recurrence.Once(start,start.plusSeconds(1800))).plan(c)
          _ <- check(updated.title=="Changed","update persistence")
          _ <- DeleteScheduleEventAPIMessage(created.id).plan(c)
          _ <- DeleteScheduleEventAPIMessage(weekly.id).plan(c)
          after <- ListScheduleEventsAPIMessage(window).plan(c)
          _ <- check(!after.events.exists(e=>e.id==created.id || e.id==weekly.id),"exact fixture cleanup")
          missing <- DeleteScheduleEventAPIMessage(created.id).plan(c).attempt
          _ <- check(missing.left.exists(_.isInstanceOf[HttpError.NotFound]),"missing delete returns 404")
        yield ()
      }
