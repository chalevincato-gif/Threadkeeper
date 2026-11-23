package services.commitments.routes

import io.circe.generic.auto.*
import services.commitments.api.*
import services.commitments.objects.{CommitmentRecord, WaitingItemRecord}
import services.commitments.objects.apiTypes.*
import services.commitments.objects.TimeCodecs.given
import services.system.api.RegisteredAPIMessage
import services.system.api.RegisteredAPIMessage.{api, noRequest}

object CommitmentsRoutes:

  val apiMessages: List[RegisteredAPIMessage] = List(
    api[CreateCommitmentAPIMessage, CommitmentRecord],
    api[UpdateCommitmentAPIMessage, CommitmentRecord],
    api[CompleteCommitmentAPIMessage, CommitmentRecord],
    api[ReopenCommitmentAPIMessage, CommitmentRecord],
    api[SavePlanBAPIMessage, CommitmentRecord],
    api[ChangeCommitmentStatusAPIMessage, CommitmentRecord],
    api[DeleteCommitmentAPIMessage, DeleteCommitmentResponse],
    api[ListCommitmentsAPIMessage, CommitmentListResponse],
    api[GetCommitmentDetailAPIMessage, CommitmentDetailResponse],
    api[AddDependencyAPIMessage, SimpleOkResponse],
    api[RemoveDependencyAPIMessage, SimpleOkResponse],
    api[CreateWaitingItemAPIMessage, WaitingItemRecord],
    api[MarkWaitingReceivedAPIMessage, WaitingItemRecord],
    api[UpdateWaitingItemAPIMessage, WaitingItemRecord],
    api[RecordFollowUpAPIMessage, WaitingItemRecord],
    api[ListWaitingItemsAPIMessage, WaitingItemListResponse],
    noRequest[GetDashboardAPIMessage, DashboardResponse](GetDashboardAPIMessage()),
    noRequest[GetTodayAPIMessage, TodayResponse](GetTodayAPIMessage()),
    noRequest[GetTimelineAPIMessage, TimelineResponse](GetTimelineAPIMessage())
  )
