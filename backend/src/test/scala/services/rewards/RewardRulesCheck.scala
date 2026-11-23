package services.rewards

import cats.effect.{IO, IOApp}
import cats.syntax.all.*
import io.circe.Json
import io.circe.syntax.*
import services.rewards.objects.*
import services.rewards.utils.RewardRules
import java.time.Instant

object RewardRulesCheck extends IOApp.Simple:
  def run: IO[Unit] =
    for
      _ <- RewardTestSupport.check(RewardRules.validateChoices(List(RewardChoiceInput("  Movie  ")))
        .contains(List(RewardChoiceInput("Movie"))), "choice validation trims canonical text")
      _ <- List(Nil, List(RewardChoiceInput(" ")), List(RewardChoiceInput("x" * 301)),
        List.fill(4)(RewardChoiceInput("x")), List(RewardChoiceInput("Movie"), RewardChoiceInput(" movie "))).traverse_(choices =>
        RewardTestSupport.check(RewardRules.validateChoices(choices).isLeft, "invalid choice set rejected"))
      now = Instant.parse("2026-11-06T00:00:00Z")
      _ <- RewardTestSupport.check(RewardRules.progress(None, None) == RewardProgress.AwaitingCompletion &&
        RewardRules.progress(Some(now), None) == RewardProgress.Unlocked &&
        RewardRules.progress(Some(now), Some(now)) == RewardProgress.Claimed, "all three reward progress calculations")
      _ <- RewardProgress.values.toList.traverse_(state => RewardTestSupport.check(
        state.asJson.as[RewardProgress].contains(state), s"progress codec ${RewardProgress.toString(state)}"))
      _ <- RewardTestSupport.check(Json.fromString("invented").as[RewardProgress].isLeft, "unknown progress rejected")
    yield ()
