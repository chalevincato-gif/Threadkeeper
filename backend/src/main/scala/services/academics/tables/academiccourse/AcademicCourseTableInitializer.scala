package services.academics.tables.academiccourse
import cats.effect.{IO, Resource}
import java.sql.Connection
object AcademicCourseTableInitializer:
  private val initializeSql = """create table academic_courses(
 id uuid primary key, semester_id uuid not null references academic_semesters(id) on delete restrict,
 name text not null check(length(trim(name)) between 1 and 120), code text not null check(length(code)<=30),
 lecturer text not null check(length(lecturer)<=120), colour text not null check(colour in('sage','clay','info','honey')),
 archived boolean not null default false, version integer not null default 1 check(version>0));
 create index academic_courses_semester_idx on academic_courses(semester_id);
 create unique index academic_course_code_idx on academic_courses(semester_id,lower(code)) where code<>'';
"""
  def initialize(connection: Connection): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(connection.createStatement())).use(s => IO.blocking(s.execute(initializeSql)).void)
