package services.schedule.routes
import io.circe.generic.auto.*
import services.schedule.api.*
import services.schedule.objects.*
import services.schedule.objects.apiTypes.*
import services.system.api.RegisteredAPIMessage
import services.system.api.RegisteredAPIMessage.api
object ScheduleRoutes:
  val apiMessages: List[RegisteredAPIMessage] = List(
    api[SetScheduleExceptionAPIMessage,ScheduleException],
    api[DeleteScheduleExceptionAPIMessage,ScheduleException],
    api[CreateScheduleEventAPIMessage,ScheduleEvent],
    api[UpdateScheduleEventAPIMessage,ScheduleEvent],
    api[DeleteScheduleEventAPIMessage,DeleteScheduleEventResponse],
    api[ListScheduleEventsAPIMessage,ScheduleListResponse],
    api[GetScheduleAvailabilityAPIMessage,ScheduleAvailabilityResponse]
  )
