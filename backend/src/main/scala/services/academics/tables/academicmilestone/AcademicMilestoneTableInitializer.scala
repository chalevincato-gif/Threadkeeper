package services.academics.tables.academicmilestone
import cats.effect.{IO, Resource}
import java.sql.Connection
object AcademicMilestoneTableInitializer:
  private val initializeSql = """create table academic_milestones(
 id uuid primary key, course_id uuid not null references academic_courses(id) on delete restrict,
 commitment_id uuid not null unique references commitments(id) on delete cascade,
 kind text not null check(kind in('assignment','exam','presentation','project','checkpoint','subtask')),
 parent_id uuid, version integer not null default 1 check(version>0), creation_request jsonb not null,
 unique(id,course_id), check(parent_id is null or parent_id<>id),
 foreign key(parent_id,course_id) references academic_milestones(id,course_id) on delete set null(parent_id));
 create index academic_milestones_course_idx on academic_milestones(course_id);
 create index academic_milestones_parent_idx on academic_milestones(parent_id) where parent_id is not null;
"""
  def initialize(connection: Connection): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(connection.createStatement())).use(s => IO.blocking(s.execute(initializeSql)).void)
