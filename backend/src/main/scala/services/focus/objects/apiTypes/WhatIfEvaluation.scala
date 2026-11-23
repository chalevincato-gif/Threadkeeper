package services.focus.objects.apiTypes

import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}
import services.focus.objects.WhatIfComparisonRecord

final case class WhatIfEvaluation(
  comparison: WhatIfComparisonRecord,
  scoreA: Int,
  scoreB: Int,
  recommendation: String
)

object WhatIfEvaluation:
  given Encoder[WhatIfEvaluation] = deriveEncoder[WhatIfEvaluation]
  given Decoder[WhatIfEvaluation] = deriveDecoder[WhatIfEvaluation]
