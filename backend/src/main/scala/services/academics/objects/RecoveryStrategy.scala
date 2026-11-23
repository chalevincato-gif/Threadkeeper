package services.academics.objects
import io.circe.{Decoder,Encoder}
enum RecoveryStrategy(val code: String):
  case DeadlineFirst extends RecoveryStrategy("deadline_first")
  case DependencyFirst extends RecoveryStrategy("dependency_first")
  case Balanced extends RecoveryStrategy("balanced")
object RecoveryStrategy:
  given Encoder[RecoveryStrategy] = Encoder.encodeString.contramap(_.code)
  given Decoder[RecoveryStrategy] = Decoder.decodeString.emap(s=>values.find(_.code==s).toRight("Invalid recovery strategy"))
