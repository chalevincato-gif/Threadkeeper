package services.commitments.utils

import services.commitments.objects.{CommitmentId, DependencyRecord}

object DependencyGraph:

  private[commitments] def createsCycle(
    existing: List[DependencyRecord],
    commitmentId: CommitmentId,
    blockingCommitmentId: CommitmentId
  ): Boolean =
    val adjacency: Map[CommitmentId, List[CommitmentId]] =
      existing.groupBy(_.commitmentId).view.mapValues(_.map(_.blockingCommitmentId)).toMap

    def reachesFrom(current: CommitmentId, visited: Set[CommitmentId]): Boolean =
      if current == commitmentId then true
      else if visited.contains(current) then false
      else adjacency.getOrElse(current, Nil).exists(next => reachesFrom(next, visited + current))

    reachesFrom(blockingCommitmentId, Set.empty)
