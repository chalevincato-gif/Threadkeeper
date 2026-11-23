package services.system.ownership

import cats.effect.{IO, Resource}
import cats.syntax.all.*
import java.sql.{Connection, ResultSet}

/** Schema 11: no backfill. Refuses any unowned application records. PostgreSQL 15+ required. */
object OwnershipSchema:
  val tables: List[String] = List("commitments","dependencies","waiting_items","friction_obstacles","whatif_comparisons",
    "schedule_events","schedule_event_exceptions","focus_sessions","focus_session_segments","commitment_completion_events",
    "reward_milestones","reward_choices","reward_claims","academic_semesters","academic_courses","academic_milestones","commitment_study_events")
  val protectedTables: List[String] = tables :+ "commitment_owners"
  private def exec(c: Connection,sql: String): IO[Unit] = Resource.fromAutoCloseable(IO.blocking(c.createStatement())).use(s => IO.blocking(s.execute(sql))).void
  private def rows[A](c: Connection,sql: String)(read: ResultSet => A): IO[List[A]] =
    Resource.fromAutoCloseable(IO.blocking(c.createStatement())).use(s => Resource.fromAutoCloseable(IO.blocking(s.executeQuery(sql))).use { r =>
      def loop: IO[List[A]] = IO.blocking(r.next()).flatMap(ok => if !ok then IO.pure(Nil) else IO.blocking(read(r)).flatMap(a => loop.map(a::_)))
      loop
    })
  def applied(c: Connection): IO[Boolean] = rows(c,"select to_regclass('tk_data.commitments') is not null")(_.getBoolean(1)).map(_.head)
  private final case class FK(table: String,name: String,parent: String,children: String,parents: String,definition: String)
  private val foreignKeysSql = """select t.relname,k.conname,p.relname,
    (select string_agg(a.attname,',' order by x.n) from unnest(k.conkey) with ordinality x(id,n) join pg_attribute a on a.attrelid=t.oid and a.attnum=x.id),
    (select string_agg(a.attname,',' order by x.n) from unnest(k.confkey) with ordinality x(id,n) join pg_attribute a on a.attrelid=p.oid and a.attnum=x.id),
    pg_get_constraintdef(k.oid)
    from pg_constraint k join pg_class t on t.oid=k.conrelid join pg_namespace n on n.oid=t.relnamespace
    join pg_class p on p.oid=k.confrelid where n.nspname='public' and k.contype='f'"""

  def upgrade(c: Connection): IO[Unit] = applied(c).flatMap(done => if done then verifySchema(c) else for
    _ <- tables.traverse_(t => rows(c,s"select count(*) from public.$t")(_.getLong(1)).flatMap(n =>
      IO.raiseUnless(n.head==0)(new IllegalStateException("Ownership migration refuses legacy records; use a new empty public database"))))
    keys <- rows(c,foreignKeysSql)(r => FK(r.getString(1),r.getString(2),r.getString(3),r.getString(4),r.getString(5),r.getString(6)))
    columns <- tables.traverse(t => rows(c,s"select attname from pg_attribute where attrelid='public.$t'::regclass and attnum>0 and not attisdropped order by attnum")(_.getString(1)).map(t->_))
    uniques <- rows(c,"""select t.relname,k.conname,pg_get_constraintdef(k.oid) from pg_constraint k join pg_class t on t.oid=k.conrelid
      join pg_namespace n on n.oid=t.relnamespace where n.nspname='public' and k.contype='u'""")(r => (r.getString(1),r.getString(2),r.getString(3)))
    indexes <- rows(c,"""select t.relname,i.relname,pg_get_indexdef(i.oid) from pg_index x join pg_class i on i.oid=x.indexrelid
      join pg_class t on t.oid=x.indrelid join pg_namespace n on n.oid=t.relnamespace
      where n.nspname='public' and x.indisunique and not x.indisprimary and not exists(select 1 from pg_constraint k where k.conindid=i.oid)""")(r => (r.getString(1),r.getString(2),r.getString(3)))
    _ <- exec(c,"""create schema tk_data;
      alter table tk_auth.sessions add column authenticated_at timestamptz not null default to_timestamp(0);
      create function tk_auth.current_user_id() returns uuid language sql stable parallel safe as
        $$select nullif(current_setting('threadkeeper.user_id',true),'')::uuid$$;
      revoke create on schema public from public;
      create table tk_data.commitment_owners(id uuid primary key,owner_id uuid not null default tk_auth.current_user_id() references tk_auth.users(id),unique(owner_id,id));
      create function tk_data.keep_owner() returns trigger language plpgsql as $$begin
        if NEW.owner_id is distinct from OLD.owner_id then raise insufficient_privilege using message='Owner is immutable';end if;return NEW;end$$;
      create function tk_data.register_commitment_owner() returns trigger language plpgsql as $$begin
        insert into tk_data.commitment_owners(id,owner_id) values(NEW.id,NEW.owner_id) on conflict(id) do nothing;return NEW;end$$;
      create table tk_auth.export_limits(user_id uuid primary key references tk_auth.users(id),next_allowed_at timestamptz not null);
      """)
    _ <- keys.traverse_(k => exec(c,s"alter table public.${k.table} drop constraint ${k.name}"))
    _ <- tables.traverse_(t => exec(c,s"alter table public.$t add column owner_id uuid not null default tk_auth.current_user_id() references tk_auth.users(id); alter table public.$t set schema tk_data"))
    _ <- uniques.filter(x => tables.contains(x._1)).traverse_ { (t,name,definition) =>
      val scoped = definition.replaceFirst("UNIQUE \\(","UNIQUE (owner_id,")
      exec(c,s"alter table tk_data.$t drop constraint $name; alter table tk_data.$t add constraint $name $scoped")
    }
    _ <- indexes.filter(x => tables.contains(x._1)).traverse_ { (t,name,definition) =>
      val scoped = definition.replace(s"public.$t",s"tk_data.$t").replaceFirst("USING btree \\(","USING btree (owner_id,")
      exec(c,s"drop index tk_data.$name; $scoped")
    }
    _ <- tables.traverse_ { t =>
      val id = if t=="dependencies" then "commitment_id,blocking_commitment_id" else if t=="schedule_event_exceptions" then "event_id,original_date" else if t=="reward_claims" then "milestone_id" else "id"
      exec(c,s"create unique index ${t}_owner_key on tk_data.$t(owner_id,$id)")
    }
    _ <- keys.map(k => (k.parent,k.parents)).distinct.zipWithIndex.traverse_ { case ((parent,fields),i) =>
      exec(c,s"create unique index relation_owner_key_$i on tk_data.$parent(owner_id,$fields)")
    }
    _ <- keys.traverse_ { k =>
      val delete = if k.definition.contains("ON DELETE CASCADE") then "on delete cascade"
        else if k.definition.contains("ON DELETE SET NULL") then
          val subset = "ON DELETE SET NULL \\(([^)]+)\\)".r.findFirstMatchIn(k.definition).map(_.group(1)).getOrElse(k.children)
          s"on delete set null ($subset)"
        else "on delete restrict"
      exec(c,s"alter table tk_data.${k.table} add constraint ${k.name} foreign key(owner_id,${k.children}) references tk_data.${k.parent}(owner_id,${k.parents}) $delete")
    }
    _ <- exec(c,"""create trigger register_owner before insert on tk_data.commitments for each row execute function tk_data.register_commitment_owner();
      alter table tk_data.commitments add constraint commitment_reserved_owner foreign key(owner_id,id) references tk_data.commitment_owners(owner_id,id);
      """)
    _ <- List("commitment_completion_events","commitment_study_events","reward_milestones").traverse_(t => exec(c,
      s"alter table tk_data.$t add constraint source_reserved_owner foreign key(owner_id,source_commitment_id) references tk_data.commitment_owners(owner_id,id)"))
    _ <- protectedTables.traverse_(t => exec(c,s"""alter table tk_data.$t enable row level security; alter table tk_data.$t force row level security;
      create policy owner_isolation on tk_data.$t using(owner_id=tk_auth.current_user_id()) with check(owner_id=tk_auth.current_user_id());
      create trigger immutable_owner before update on tk_data.$t for each row execute function tk_data.keep_owner();
      create index ${t}_owner_idx on tk_data.$t(owner_id);"""))
    _ <- columns.traverse_ { (t,fields) => exec(c,s"create view public.$t with(security_barrier=true,security_invoker=true) as select ${fields.mkString(",")} from tk_data.$t where owner_id=tk_auth.current_user_id() with cascaded check option") }
    _ <- exec(c,"insert into public.schema_migrations(version) values(11)")
  yield ())

  def grantRuntime(c: Connection, role: String): IO[Unit] =
    IO.raiseUnless(role.matches("[a-z][a-z0-9_]{2,62}"))(new IllegalArgumentException("Invalid runtime role")) *>
      exec(c,s"""grant usage on schema public,tk_data,tk_auth to $role;
        grant select,insert,update,delete on all tables in schema tk_data to $role;
        revoke update,delete on tk_data.commitment_owners from $role;
        grant usage,select on all sequences in schema tk_data to $role;
        grant select on public.schema_migrations,tk_auth.schema_version to $role;
        grant select,insert,update,delete on tk_auth.users,tk_auth.sessions,tk_auth.login_attempts,tk_auth.export_limits to $role;
        """) *> tables.traverse_(t => exec(c,s"grant select,insert,update,delete on public.$t to $role"))

  def verifySchema(c: Connection): IO[Unit] =
    rows(c,"select version from public.schema_migrations where version=11")(_.getInt(1)).flatMap(v =>
      IO.raiseUnless(v==List(11))(new IllegalStateException("Ownership schema 11 is required"))) *>
      protectedTables.traverse_(t => rows(c,s"select relrowsecurity and relforcerowsecurity from pg_class where oid='tk_data.$t'::regclass")(_.getBoolean(1)).flatMap(v =>
        IO.raiseUnless(v==List(true))(new IllegalStateException("Forced ownership RLS is required"))))

  def verifyRuntime(c: Connection): IO[Unit] = verifySchema(c) *>
    rows(c,"""select not(rolsuper or rolbypassrls or rolcreaterole or rolcreatedb or rolreplication) from pg_roles where rolname=current_user""")(_.getBoolean(1)).flatMap(v =>
      IO.raiseUnless(v==List(true))(new IllegalStateException("Use a restricted non-bypass runtime role"))) *>
    protectedTables.traverse_(t => rows(c,s"select not pg_has_role(current_user,relowner,'MEMBER') from pg_class where oid='tk_data.$t'::regclass")(_.getBoolean(1)).flatMap(v =>
      IO.raiseUnless(v==List(true))(new IllegalStateException("Runtime cannot own or inherit ownership of protected tables")))) *>
    List("public","tk_data","tk_auth").traverse_(s => rows(c,s"select not has_schema_privilege(current_user,'$s','CREATE')")(_.getBoolean(1)).flatMap(v =>
      IO.raiseUnless(v==List(true))(new IllegalStateException("Runtime must not create database objects"))))
