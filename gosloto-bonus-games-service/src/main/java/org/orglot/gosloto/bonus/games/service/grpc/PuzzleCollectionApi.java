package org.orglot.gosloto.bonus.games.service.grpc;

import com.google.protobuf.Empty;
import com.google.protobuf.Int64Value;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.bonus.games.exception.ApiGrpcBonusGameException;
import org.orglot.gosloto.bonus.games.exception.GrpcBonusGameExceptionHandler;
import org.orglot.gosloto.bonus.games.service.grpc.mapper.GrpcMapper;
import org.orglot.gosloto.bonus.games.service.puzzle.collection.PuzzleCollectionService;
import org.orglot.gosloto.bonus.games.service.puzzle.collection.RarityService;
import org.orglot.gosloto.reward.grpc.CollectPuzzleAndRefillBonusRequestGrpc;
import org.orglot.gosloto.reward.grpc.DictionaryItem;
import org.orglot.gosloto.reward.grpc.ReactorGrpcPuzzleCollectionServiceGrpc;
import org.orglot.gosloto.reward.grpc.UserPuzzleWithCollectedCountGrpc;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Slf4j
@Component
@RequiredArgsConstructor
public class PuzzleCollectionApi extends ReactorGrpcPuzzleCollectionServiceGrpc.GrpcPuzzleCollectionServiceImplBase {

  private final PuzzleCollectionService puzzleCollectionService;
  private final RarityService rarityService;

  @Override
  public Mono<Empty> collectPuzzleAndRefillBonusToUser(CollectPuzzleAndRefillBonusRequestGrpc request) {
    return puzzleCollectionService.collectAndRefillBonusTransactional(request.getUserId(), request.getPuzzleId(), request.getMobile())
        .map(r -> Empty.getDefaultInstance())
        .defaultIfEmpty(Empty.getDefaultInstance())
        .onErrorResume(ex ->
            Mono.error(new ApiGrpcBonusGameException(ex, PuzzleCollectionApi.class.getName(), "collectPuzzleAndRefillBonusToUser")));
  }

  @Override
  public Flux<DictionaryItem> getRaritiesDictionary(Empty request) {
    return rarityService.findAllDisplayTrue()
        .map(GrpcMapper::toRarityGrpc)
        .onErrorResume(ex ->
            Mono.error(new ApiGrpcBonusGameException(ex, PuzzleCollectionApi.class.getName(), "getRaritiesDictionary")));
  }

  @Override
  public Flux<UserPuzzleWithCollectedCountGrpc> getUserCollectionGroupingByType(Int64Value request) {
    return puzzleCollectionService.getUserCollectionGroupingByType(request.getValue())
        .map(GrpcMapper::toUserPuzzleWithCollectedCountGrpc)
        .onErrorResume(ex ->
            Mono.error(new ApiGrpcBonusGameException(ex, PuzzleCollectionApi.class.getName(), "getUserCollectionGroupingByType")));
  }

  @Override
  public Flux<DictionaryItem> getRaritiesDictionaryFull(Empty request) {
    return rarityService.findAll()
        .map(GrpcMapper::toRarityGrpc)
        .onErrorResume(ex ->
            Mono.error(new ApiGrpcBonusGameException(ex, PuzzleCollectionApi.class.getName(), "getRaritiesDictionaryFull")));
  }

  @Override
  protected Throwable onErrorMap(Throwable throwable) {
    log.error("handled in collections of puzzles handler - {} ", throwable.getMessage(), throwable);
    if (throwable instanceof ApiGrpcBonusGameException grpcBonusGameException) {
      return GrpcBonusGameExceptionHandler.forException(grpcBonusGameException);
    }
    return GrpcBonusGameExceptionHandler.forException(throwable);
  }
}
