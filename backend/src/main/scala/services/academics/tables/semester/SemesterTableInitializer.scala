package services.academics.tables.semester
import cats.effect.{IO, Resource}
import java.sql.Connection
object SemesterTableInitializer:
  private val initializeSql = """create table academic_semesters(
 id uuid primary key, name text not null check(length(trim(name)) between 1 and 120),
 start_date date not null, end_date date not null, zone_id text not null,
 archived boolean not null default false, version integer not null default 1 check(version>0),
 check(end_date>=start_date and end_date-start_date<=365));
"""
  def initialize(connection: Connection): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(connection.createStatement())).use(s => IO.blocking(s.execute(initializeSql)).void)
