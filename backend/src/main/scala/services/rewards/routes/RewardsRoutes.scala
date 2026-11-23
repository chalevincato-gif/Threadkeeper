package services.rewards.routes

import io.circe.generic.auto.*
import services.rewards.api.*
import services.rewards.objects.apiTypes.*
import services.system.api.RegisteredAPIMessage
import services.system.api.RegisteredAPIMessage.api

object RewardsRoutes:
  val apiMessages: List[RegisteredAPIMessage] = List(
    api[ClaimTaskRewardAPIMessage, ClaimTaskRewardResponse],
    api[CreateTaskRewardAPIMessage, CreateTaskRewardResponse],
    api[EditTaskRewardAPIMessage, EditTaskRewardResponse],
    api[ArchiveTaskRewardAPIMessage, ArchiveTaskRewardResponse],
    api[GetTaskRewardAPIMessage, GetTaskRewardResponse],
    api[ListPersonalRewardsAPIMessage, ListPersonalRewardsResponse],
    api[ReconcileTaskRewardsAPIMessage, ReconcileTaskRewardsResponse]
  )
