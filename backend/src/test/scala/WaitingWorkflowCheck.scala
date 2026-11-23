import cats.effect.{IO, IOApp, Resource}
import io.circe.Json
import services.commitments.api.*
import services.commitments.objects.*
import services.commitments.routes.CommitmentsRoutes
import services.commitments.tables.commitment.CommitmentTable
import services.commitments.tables.waitingitem.WaitingItemTable
import services.system.{DatabaseConfig, HttpError}

import java.sql.{Connection, DriverManager}
import java.time.LocalDate
import java.util.UUID

/** Real PostgreSQL integration checks. All fixtures are uncommitted and always rolled back.
  * Does not initialize schemas, execute deletes, or touch pre-existing rows.
  * Run: sbt "Test / runMain WaitingWorkflowCheck" with DB_* configured.
  */
object WaitingWorkflowCheck extends IOApp.Simple:
  private def check(condition: Boolean, label: String): IO[Unit] =
    IO.raiseUnless(condition)(new AssertionError(label)) *> IO.println(s"PASS: $label")

  private def rejected(action: IO[?], label: String): IO[Unit] =
    action.attempt.flatMap(result => check(result.left.exists(_.isInstanceOf[HttpError]), label))

  private def connection: Resource[IO, Connection] =
    Resource.make(DatabaseConfig.default.flatMap { config => IO.blocking {
      val conn = DriverManager.getConnection(config.url, config.user, config.password)
      conn.setAutoCommit(false)
      conn
    } })(conn => IO.blocking(conn.rollback()).guarantee(IO.blocking(conn.close())))

  private def call(name: String, payload: Json, conn: Connection): IO[Json] =
    IO.fromOption(CommitmentsRoutes.apiMessages.find(_.apiName == name))(
      new AssertionError(s"Missing route $name")
    ).flatMap(_.planJson(payload, conn))

  def run: IO[Unit] = IO(LocalDate.now()).flatMap { today => connection.use { conn =>
    for
      parent <- CommitmentTable.insert(conn, CommitmentSaveData(
        "ROLLBACK ONLY waiting workflow check", "", "test", Priority.Low, None, "", "", None
      ))
      createdJson <- call("createwaitingitemapi", Json.obj(
        "commitmentId" -> Json.fromString(parent.id.value.toString),
        "personOrOrganization" -> Json.fromString("  Test office  "),
        "expectedDescription" -> Json.fromString("  Test response  "),
        "requestDate" -> Json.fromString(today.minusDays(3).toString),
        "followUpDate" -> Json.fromString(today.minusDays(1).toString)
      ), conn)
      created <- IO.fromEither(createdJson.as[WaitingItemRecord])
      _ <- check(created.personOrOrganization == "Test office" && created.status == WaitingStatus.Pending, "create via registered JSON API, trim text")
      pending <- ListWaitingItemsAPIMessage(true).plan(conn)
      _ <- check(pending.waitingItems.exists(_.id == created.id), "pending filter includes new overdue request")
      updatedJson <- call("updatewaitingitemapi", Json.obj(
        "id" -> Json.fromString(created.id.value.toString),
        "personOrOrganization" -> Json.fromString("Updated office"),
        "expectedDescription" -> Json.fromString("Updated response"),
        "requestDate" -> Json.fromString(created.requestDate.toString),
        "followUpDate" -> Json.fromString(today.toString)
      ), conn)
      updated <- IO.fromEither(updatedJson.as[WaitingItemRecord])
      _ <- check(updated.id == created.id && updated.personOrOrganization == "Updated office" && updated.status == created.status, "edit fields and preserve identity/status")
      followJson <- call("recordfollowupapi", Json.obj(
        "id" -> Json.fromString(created.id.value.toString),
        "followUpDate" -> Json.fromString(today.toString),
        "nextFollowUpDate" -> Json.fromString(today.plusDays(2).toString)
      ), conn)
      followed <- IO.fromEither(followJson.as[WaitingItemRecord])
      _ <- check(followed.lastFollowUpDate.contains(today) && followed.followUpDate == today.plusDays(2), "record activity and reschedule follow-up")
      _ <- rejected(RecordFollowUpAPIMessage(created.id, today, today).plan(conn), "reject same-day next follow-up")
      _ <- rejected(RecordFollowUpAPIMessage(created.id, today.plusDays(1), today.plusDays(2)).plan(conn), "reject future activity")
      _ <- rejected(RecordFollowUpAPIMessage(created.id, today.minusDays(1), today.plusDays(2)).plan(conn), "reject activity before last follow-up")
      _ <- rejected(UpdateWaitingItemAPIMessage(created.id, "office", "response", today, today.minusDays(1)).plan(conn), "reject reversed dates")
      _ <- rejected(UpdateWaitingItemAPIMessage(created.id, "office", "response", today.minusDays(3), today.minusDays(1)).plan(conn), "reject edits that contradict recorded activity")
      _ <- rejected(CreateWaitingItemAPIMessage(parent.id, " ", "response", today, today).plan(conn), "reject blank person")
      _ <- rejected(CreateWaitingItemAPIMessage(parent.id, "x" * 161, "response", today, today).plan(conn), "reject oversized person")
      _ <- rejected(CreateWaitingItemAPIMessage(parent.id, "office", "response", today.plusDays(1), today.plusDays(2)).plan(conn), "reject future request")
      _ <- rejected(UpdateWaitingItemAPIMessage(WaitingItemId(UUID.randomUUID()), "office", "response", today, today).plan(conn), "reject missing waiting item")
      _ <- rejected(call("recordfollowupapi", Json.obj("id" -> Json.fromString("invalid")), conn), "reject invalid JSON API payload")
      receivedJson <- call("markwaitingreceivedapi", Json.obj("id" -> Json.fromString(created.id.value.toString)), conn)
      received <- IO.fromEither(receivedJson.as[WaitingItemRecord])
      _ <- check(received.status == WaitingStatus.Received && received.lastFollowUpDate.contains(today), "mark received and preserve activity")
      _ <- rejected(RecordFollowUpAPIMessage(created.id, today, today.plusDays(3)).plan(conn), "reject follow-up on received request")
      afterPending <- ListWaitingItemsAPIMessage(true).plan(conn)
      all <- ListWaitingItemsAPIMessage(false).plan(conn)
      _ <- check(!afterPending.waitingItems.exists(_.id == created.id) && all.waitingItems.exists(_.id == created.id), "received excluded from pending, included in all")
      editedHistory <- UpdateWaitingItemAPIMessage(created.id, "History office", "History response", created.requestDate, today.plusDays(3)).plan(conn)
      _ <- check(editedHistory.status == WaitingStatus.Received && editedHistory.lastFollowUpDate.contains(today), "edit received history without reopening or losing activity")
      _ <- IO.blocking(conn.rollback())
      parentAfter <- CommitmentTable.findById(conn, parent.id)
      itemAfter <- WaitingItemTable.findById(conn, created.id)
      _ <- check(parentAfter.isEmpty && itemAfter.isEmpty, "rollback removes all test fixtures; no persisted test data")
    yield ()
  }
  }
