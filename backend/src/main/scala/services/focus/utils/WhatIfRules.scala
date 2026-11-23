package services.focus.utils

import services.focus.objects.WhatIfComparisonRecord
import services.focus.objects.apiTypes.WhatIfEvaluation

object WhatIfRules:

  private[focus] def evaluate(comparison: WhatIfComparisonRecord): WhatIfEvaluation =
    val scoreA = comparison.impactA * 2 - comparison.effortA
    val scoreB = comparison.impactB * 2 - comparison.effortB
    val recommendation =
      if scoreA == scoreB then
        val lowerEffort = if comparison.effortA <= comparison.effortB then comparison.optionA else comparison.optionB
        s"Both options score the same ($scoreA). Prefer the lower-effort option: $lowerEffort."
      else
        val winner = if scoreA > scoreB then comparison.optionA else comparison.optionB
        val (winnerScore, loserScore) = if scoreA > scoreB then (scoreA, scoreB) else (scoreB, scoreA)
        s"$winner scores higher ($winnerScore vs $loserScore): more likely payoff per unit of effort. Score = impact × 2 − effort."
    WhatIfEvaluation(
      comparison = comparison,
      scoreA = scoreA,
      scoreB = scoreB,
      recommendation = recommendation
    )
