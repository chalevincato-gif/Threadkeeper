import cats.effect.{IO, IOApp}
import io.circe.{Decoder, Encoder, Json}
import java.time.{Instant, LocalDate}

object CourseCodecCheck extends IOApp.Simple:
  private def verify(name: String)(using dateDecoder: Decoder[LocalDate], instantDecoder: Decoder[Instant], dateEncoder: Encoder[LocalDate], instantEncoder: Encoder[Instant]): IO[Unit] =
    val valid = dateDecoder.decodeJson(Json.fromString("2024-02-29"))
    val invalid = dateDecoder.decodeJson(Json.fromString("2023-02-29"))
    val time = Instant.parse("2026-11-02T00:00:00Z")
    val checks = List(
      valid.contains(LocalDate.of(2024, 2, 29)),
      invalid.left.exists(_.message == "Invalid LocalDate value: 2023-02-29"),
      dateDecoder.decodeJson(Json.fromString("not-a-date")).isLeft,
      instantDecoder.decodeJson(instantEncoder(time)).contains(time),
      instantDecoder.decodeJson(Json.fromString("invalid")).left.exists(_.message == "Invalid Instant value: invalid"),
      dateEncoder(LocalDate.of(2026, 11, 2)) == Json.fromString("2026-11-02")
    )
    IO.raiseUnless(checks.forall(identity))(new AssertionError(s"$name codecs changed")) *>
      IO.println(s"PASS: $name codecs: 6 valid/invalid/round-trip checks; wire values and error messages preserved")

  private def commitments: IO[Unit] =
    import services.commitments.objects.TimeCodecs.given
    verify("commitments")

  private def focus: IO[Unit] =
    import services.focus.objects.TimeCodecs.given
    verify("focus")

  private def insights: IO[Unit] =
    import services.insights.objects.TimeCodecs.given
    verify("insights")

  def run: IO[Unit] = commitments *> focus *> insights
