package services.focus.objects.apiTypes

import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}

final case class WhatIfComparisonListResponse(comparisons: List[WhatIfEvaluation])

object WhatIfComparisonListResponse:
  given Encoder[WhatIfComparisonListResponse] = deriveEncoder[WhatIfComparisonListResponse]
  given Decoder[WhatIfComparisonListResponse] = deriveDecoder[WhatIfComparisonListResponse]
