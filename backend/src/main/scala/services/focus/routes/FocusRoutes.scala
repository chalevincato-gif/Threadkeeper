package services.focus.routes

import io.circe.generic.auto.*
import services.focus.api.*
import services.focus.objects.TimeCodecs.given
import services.focus.objects.apiTypes.*
import services.system.api.RegisteredAPIMessage
import services.system.api.RegisteredAPIMessage.{api, noRequest}

object FocusRoutes:

  val apiMessages: List[RegisteredAPIMessage] = List(
    api[GetCommitmentTimeSummaryAPIMessage, CommitmentTimeSummary],
    api[StartFocusSessionAPIMessage, services.focus.objects.FocusSession],
    api[PauseFocusSessionAPIMessage, services.focus.objects.FocusSession],
    api[ResumeFocusSessionAPIMessage, services.focus.objects.FocusSession],
    api[CompleteFocusSessionAPIMessage, services.focus.objects.FocusSession],
    api[ListCommitmentFocusSessionsAPIMessage, List[services.focus.objects.FocusSession]],
    noRequest[GetActiveFocusSessionAPIMessage, List[services.focus.objects.FocusSession]](GetActiveFocusSessionAPIMessage()),
    api[CreateWhatIfComparisonAPIMessage, WhatIfEvaluation],
    noRequest[ListWhatIfComparisonsAPIMessage, WhatIfComparisonListResponse](ListWhatIfComparisonsAPIMessage())
  )
