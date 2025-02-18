package org.orglot.gosloto.bonus.games.service.grpc;

import com.google.protobuf.Empty;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.bonus.games.exception.ApiGrpcBonusGameException;
import org.orglot.gosloto.bonus.games.exception.GrpcBonusGameExceptionHandler;
import org.orglot.gosloto.bonus.games.service.puzzle.collection.PuzzleCollectionService;
import org.orglot.gosloto.reward.grpc.CollectPuzzleAndRefillBonusRequestGrpc;
import org.orglot.gosloto.reward.grpc.ReactorGrpcPuzzleCollectionServiceGrpc;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Slf4j
@Component
@RequiredArgsConstructor
public class PuzzleCollectionApi extends ReactorGrpcPuzzleCollectionServiceGrpc.GrpcPuzzleCollectionServiceImplBase {

  private final PuzzleCollectionService puzzleCollectionService;

  @Override
  public Mono<Empty> collectPuzzleAndRefillBonusToUser(CollectPuzzleAndRefillBonusRequestGrpc request) {
    return puzzleCollectionService.collectAndRefillBonusTransactional(request.getUserId(), request.getPuzzleId(), request.getMobile())
        .map(r -> Empty.getDefaultInstance())
        .defaultIfEmpty(Empty.getDefaultInstance())
        .onErrorResume(ex -> Mono.error(new ApiGrpcBonusGameException(ex, RewardApi.class.getName(), "collectPuzzleAndRefillBonusToUser")));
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
