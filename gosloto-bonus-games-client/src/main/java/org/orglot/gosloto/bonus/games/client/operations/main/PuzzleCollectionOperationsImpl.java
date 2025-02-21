package org.orglot.gosloto.bonus.games.client.operations.main;

import com.google.protobuf.Empty;
import com.google.protobuf.Int64Value;
import io.grpc.ManagedChannel;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.GrpcMapper;
import org.orglot.bonus.games.model.response.DictionaryItem;
import org.orglot.bonus.games.model.response.UserPuzzleWithCollectedCount;
import org.orglot.gosloto.reward.grpc.CollectPuzzleAndRefillBonusRequestGrpc;
import org.orglot.gosloto.reward.grpc.ReactorGrpcPuzzleCollectionServiceGrpc;
import reactor.core.publisher.Flux;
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

  @Override
  public Flux<DictionaryItem> getRaritiesDictionary() {
    return puzzleCollectionService.getRaritiesDictionary(Empty.getDefaultInstance())
        .map(item -> new DictionaryItem(item.getKey(), item.getTitle(), item.getOrder()));
  }

  @Override
  public Flux<DictionaryItem> getRaritiesDictionaryFull() {
    return puzzleCollectionService.getRaritiesDictionaryFull(Empty.getDefaultInstance())
        .map(item -> new DictionaryItem(item.getKey(), item.getTitle(), item.getOrder()));
  }

  @Override
  public Flux<UserPuzzleWithCollectedCount> getUserCollectionGroupingByType(long userId) {
    return puzzleCollectionService.getUserCollectionGroupingByType(Int64Value.newBuilder().setValue(userId).build())
        .map(GrpcMapper::toUserPuzzleWithCollectedCount);
  }
}
