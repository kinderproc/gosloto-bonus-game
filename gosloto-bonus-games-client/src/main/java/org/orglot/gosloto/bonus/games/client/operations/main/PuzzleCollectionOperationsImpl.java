package org.orglot.gosloto.bonus.games.client.operations.main;

import io.grpc.ManagedChannel;
import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.reward.grpc.CollectPuzzleAndRefillBonusRequestGrpc;
import org.orglot.gosloto.reward.grpc.ReactorGrpcPuzzleCollectionServiceGrpc;
import reactor.core.publisher.Mono;

@Slf4j
public class PuzzleCollectionOperationsImpl implements PuzzleCollectionOperations {

  private final ReactorGrpcPuzzleCollectionServiceGrpc.ReactorGrpcPuzzleCollectionServiceStub puzzleCollectionService;

  public PuzzleCollectionOperationsImpl(ManagedChannel channel) {
    this.puzzleCollectionService = ReactorGrpcPuzzleCollectionServiceGrpc.newReactorStub(channel);
  }

  @Override
  public Mono<Void> collectPuzzleAndRefillBonusToUser(long userId, long puzzleId, String mobile) {
    return puzzleCollectionService.collectPuzzleAndRefillBonusToUser(CollectPuzzleAndRefillBonusRequestGrpc.newBuilder()
            .setUserId(userId)
            .setPuzzleId(puzzleId)
            .setMobile(mobile)
            .build())
        .then();
  }
}
