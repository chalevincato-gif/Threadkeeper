package services.system

sealed abstract class HttpError(message: String) extends Exception(message)

object HttpError:
  final case class BadRequest(message: String) extends HttpError(message)
  final case class Unauthorized(message: String) extends HttpError(message)
  final case class ServiceUnavailable(message: String) extends HttpError(message)
  final case class Forbidden(message: String) extends HttpError(message)
  final case class NotFound(message: String) extends HttpError(message)
  final case class Conflict(message: String) extends HttpError(message)
