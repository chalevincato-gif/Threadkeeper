package services.focus.api

import cats.effect.IO
import services.focus.objects.apiTypes.WhatIfComparisonListResponse
import services.focus.tables.whatifcomparison.WhatIfComparisonTable
import services.focus.utils.WhatIfRules
import services.system.api.NoRequestMessage

import java.sql.Connection

final case class ListWhatIfComparisonsAPIMessage() extends NoRequestMessage[WhatIfComparisonListResponse]:

  override def plan(connection: Connection): IO[WhatIfComparisonListResponse] =
    WhatIfComparisonTable.listAll(connection)
      .map(records => WhatIfComparisonListResponse(records.map(WhatIfRules.evaluate)))
