package services.system.ownership
import cats.effect.{IO,IOApp}
import services.system.ApplyApplicationMigrations
import services.system.auth.AuthSchema
object D2MigrationCheck extends IOApp.Simple:
  def run: IO[Unit] =
    D2Database.adminFor("threadkeeper_public_d2_migrationcheck").use { c => for
      _ <- IO.blocking(c.setAutoCommit(false))
      _ <- AuthSchema.migrate(c)
      _ <- ApplyApplicationMigrations.upgrade(c)
      _ <- ApplyApplicationMigrations.upgrade(c)
      _ <- OwnershipSchema.grantRuntime(c,D2Database.runtimeRole)
      authColumn <- D2Database.rows(c,"select count(*) from information_schema.columns where table_schema='tk_auth' and table_name='sessions' and column_name='authenticated_at'")(_.getInt(1))
      _ <- IO.raiseUnless(authColumn==List(1))(new AssertionError("Verified provider auth time migration missing"))
      _ <- IO.blocking(c.commit())
      _ <- IO.println("PASS: complete schema 1–11 migration on a second fresh database and idempotent rerun")
    yield () } *>
    D2Database.adminFor("threadkeeper_public_d2_legacycheck").use { c => for
      _ <- IO.blocking(c.setAutoCommit(false))
      _ <- AuthSchema.migrate(c)
      _ <- ApplyApplicationMigrations.legacyUpgrade(c)
      _ <- D2Database.exec(c,"insert into commitments(id,title,description,area,status,priority,consequence_of_delay,next_action,plan_b,created_at,updated_at) values(gen_random_uuid(),'SYNTHETIC_LEGACY','','work','active','high','','','',now(),now())")
      _ <- IO.blocking(c.commit())
      refused <- OwnershipSchema.upgrade(c).attempt
      _ <- IO.blocking(c.rollback())
      retained <- D2Database.rows(c,"select title from commitments")(_.getString(1))
      owner <- D2Database.rows(c,"select count(*) from information_schema.columns where table_schema='public' and table_name='commitments' and column_name='owner_id'")(_.getInt(1))
      _ <- IO.raiseUnless(refused.isLeft && retained==List("SYNTHETIC_LEGACY") && owner==List(0))(new AssertionError("Legacy refusal must retain unowned data unchanged"))
      _ <- IO.println("PASS: synthetic legacy schema refused without assigning owners or changing records")
    yield () }
