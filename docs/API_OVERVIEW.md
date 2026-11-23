# API overview

The authenticated Scala backend registers 61 JSON application endpoints. Transport is `POST /api/<message class minus Message, lowercase>`. Backend message codecs and frontend src/apis callers are authoritative for fields and defaults.

OIDC Authorization Code with PKCE is handled server-side. `GET /auth/login` starts login, `GET /auth/callback` completes it, and `GET /auth/session` restores session state. Logout and all-device revocation use CSRF-protected POST routes; see [authentication](AUTHENTICATION.md). Requests use secure opaque cookies, the exact configured Origin and X-CSRF-Token; callers never send an owner ID. All business operations execute under the authenticated user's transaction context with database ownership isolation.

Anonymous API requests return 401; invalid origin/CSRF is rejected. Domain responses include 400 for invalid input, 404 for missing records/routes and 409 for stale/conflicting state. Hardening can reject excessive payloads (413), quotas (429) or unavailable requests (503). Responses are no-store. Do not infer another user's record existence from errors or replace failures with sample responses.

Export requires recent authentication and a persistent per-user permit. Write APIs such as applyrescueplanapi must not be used as read-only smoke tests. ReserveRecoveryBlockAPIMessage is internal and unregistered.

| Owner | POST route | Backend message |
| --- | --- | --- |
| academics | `/api/simulaterescueapi` | `SimulateRescueAPIMessage` |
| academics | `/api/preparerescueplanapi` | `PrepareRescuePlanAPIMessage` |
| academics | `/api/applyrescueplanapi` | `ApplyRescuePlanAPIMessage` |
| academics | `/api/getsemesterjourneyapi` | `GetSemesterJourneyAPIMessage` |
| academics | `/api/savesemesterapi` | `SaveSemesterAPIMessage` |
| academics | `/api/archivesemesterapi` | `ArchiveSemesterAPIMessage` |
| academics | `/api/saveacademiccourseapi` | `SaveAcademicCourseAPIMessage` |
| academics | `/api/archiveacademiccourseapi` | `ArchiveAcademicCourseAPIMessage` |
| academics | `/api/createacademicmilestoneapi` | `CreateAcademicMilestoneAPIMessage` |
| academics | `/api/editacademicmilestoneapi` | `EditAcademicMilestoneAPIMessage` |
| academics | `/api/unlinkacademicmilestoneapi` | `UnlinkAcademicMilestoneAPIMessage` |
| commitments | `/api/createcommitmentapi` | `CreateCommitmentAPIMessage` |
| commitments | `/api/updatecommitmentapi` | `UpdateCommitmentAPIMessage` |
| commitments | `/api/completecommitmentapi` | `CompleteCommitmentAPIMessage` |
| commitments | `/api/reopencommitmentapi` | `ReopenCommitmentAPIMessage` |
| commitments | `/api/saveplanbapi` | `SavePlanBAPIMessage` |
| commitments | `/api/changecommitmentstatusapi` | `ChangeCommitmentStatusAPIMessage` |
| commitments | `/api/deletecommitmentapi` | `DeleteCommitmentAPIMessage` |
| commitments | `/api/listcommitmentsapi` | `ListCommitmentsAPIMessage` |
| commitments | `/api/getcommitmentdetailapi` | `GetCommitmentDetailAPIMessage` |
| commitments | `/api/adddependencyapi` | `AddDependencyAPIMessage` |
| commitments | `/api/removedependencyapi` | `RemoveDependencyAPIMessage` |
| commitments | `/api/createwaitingitemapi` | `CreateWaitingItemAPIMessage` |
| commitments | `/api/markwaitingreceivedapi` | `MarkWaitingReceivedAPIMessage` |
| commitments | `/api/updatewaitingitemapi` | `UpdateWaitingItemAPIMessage` |
| commitments | `/api/recordfollowupapi` | `RecordFollowUpAPIMessage` |
| commitments | `/api/listwaitingitemsapi` | `ListWaitingItemsAPIMessage` |
| commitments | `/api/getdashboardapi` | `GetDashboardAPIMessage` |
| commitments | `/api/gettodayapi` | `GetTodayAPIMessage` |
| commitments | `/api/gettimelineapi` | `GetTimelineAPIMessage` |
| focus | `/api/getcommitmenttimesummaryapi` | `GetCommitmentTimeSummaryAPIMessage` |
| focus | `/api/startfocussessionapi` | `StartFocusSessionAPIMessage` |
| focus | `/api/pausefocussessionapi` | `PauseFocusSessionAPIMessage` |
| focus | `/api/resumefocussessionapi` | `ResumeFocusSessionAPIMessage` |
| focus | `/api/completefocussessionapi` | `CompleteFocusSessionAPIMessage` |
| focus | `/api/listcommitmentfocussessionsapi` | `ListCommitmentFocusSessionsAPIMessage` |
| focus | `/api/getactivefocussessionapi` | `GetActiveFocusSessionAPIMessage` |
| focus | `/api/createwhatifcomparisonapi` | `CreateWhatIfComparisonAPIMessage` |
| focus | `/api/listwhatifcomparisonsapi` | `ListWhatIfComparisonsAPIMessage` |
| insights | `/api/getstudyintelligenceapi` | `GetStudyIntelligenceAPIMessage` |
| insights | `/api/getfocusreviewapi` | `GetFocusReviewAPIMessage` |
| insights | `/api/createfrictionapi` | `CreateFrictionAPIMessage` |
| insights | `/api/listfrictionapi` | `ListFrictionAPIMessage` |
| insights | `/api/resolvefrictionapi` | `ResolveFrictionAPIMessage` |
| insights | `/api/getweeklyreviewapi` | `GetWeeklyReviewAPIMessage` |
| planning | `/api/getrecommendationapi` | `GetRecommendationAPIMessage` |
| rewards | `/api/claimtaskrewardapi` | `ClaimTaskRewardAPIMessage` |
| rewards | `/api/createtaskrewardapi` | `CreateTaskRewardAPIMessage` |
| rewards | `/api/edittaskrewardapi` | `EditTaskRewardAPIMessage` |
| rewards | `/api/archivetaskrewardapi` | `ArchiveTaskRewardAPIMessage` |
| rewards | `/api/gettaskrewardapi` | `GetTaskRewardAPIMessage` |
| rewards | `/api/listpersonalrewardsapi` | `ListPersonalRewardsAPIMessage` |
| rewards | `/api/reconciletaskrewardsapi` | `ReconcileTaskRewardsAPIMessage` |
| schedule | `/api/setscheduleexceptionapi` | `SetScheduleExceptionAPIMessage` |
| schedule | `/api/deletescheduleexceptionapi` | `DeleteScheduleExceptionAPIMessage` |
| schedule | `/api/createscheduleeventapi` | `CreateScheduleEventAPIMessage` |
| schedule | `/api/updatescheduleeventapi` | `UpdateScheduleEventAPIMessage` |
| schedule | `/api/deletescheduleeventapi` | `DeleteScheduleEventAPIMessage` |
| schedule | `/api/listscheduleeventsapi` | `ListScheduleEventsAPIMessage` |
| schedule | `/api/getscheduleavailabilityapi` | `GetScheduleAvailabilityAPIMessage` |
| system | `/api/exportpersonaldataapi` | `ExportPersonalDataAPIMessage` |
