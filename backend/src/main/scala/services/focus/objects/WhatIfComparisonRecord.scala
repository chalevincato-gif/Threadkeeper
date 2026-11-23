package services.focus.objects

import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}
import services.commitments.objects.CommitmentId
import services.focus.objects.TimeCodecs.given

import java.time.Instant

final case class WhatIfComparisonRecord(
  id: WhatIfComparisonId,
  commitmentId: Option[CommitmentId],
  optionA: String,
  optionB: String,
  effortA: Int,
  effortB: Int,
  impactA: Int,
  impactB: Int,
  createdAt: Instant
)

object WhatIfComparisonRecord:
  given Encoder[WhatIfComparisonRecord] = deriveEncoder[WhatIfComparisonRecord]
  given Decoder[WhatIfComparisonRecord] = deriveDecoder[WhatIfComparisonRecord]
