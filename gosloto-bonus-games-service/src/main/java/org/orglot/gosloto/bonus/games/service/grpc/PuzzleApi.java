package org.orglot.gosloto.bonus.games.service.grpc;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.GrpcMapper;
import org.orglot.bonus.games.model.filter.puzzle.PuzzleFilter;
import org.orglot.bonus.games.model.puzzle.Puzzle;
import org.orglot.bonus.games.model.puzzle.PuzzleRequest;
import org.orglot.gosloto.bonus.games.exception.ApiGrpcBonusGameException;
import org.orglot.gosloto.bonus.games.exception.GrpcBonusGameExceptionHandler;
import org.orglot.gosloto.bonus.games.grpc.PuzzleFilterGrpc;
import org.orglot.gosloto.bonus.games.grpc.PuzzleGrpc;
import org.orglot.gosloto.bonus.games.grpc.PuzzleRequestGrpc;
import org.orglot.gosloto.bonus.games.grpc.ReactorPuzzleServiceGrpc;
import org.orglot.gosloto.bonus.games.grpc.UpdatePuzzleRequestGrpc;
import org.orglot.gosloto.bonus.games.grpc.model.NullableInt;
import org.orglot.gosloto.bonus.games.grpc.model.NullableLong;
import org.orglot.gosloto.bonus.games.service.puzzle.collection.PuzzleService;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Slf4j
@Component
@RequiredArgsConstructor
public class PuzzleApi extends ReactorPuzzleServiceGrpc.PuzzleServiceImplBase {

  private final PuzzleService puzzleService;

  @Override
  public Flux<PuzzleGrpc> search(PuzzleFilterGrpc request) {
    PuzzleFilter filter = GrpcMapper.toPuzzleFilterModel(request);
    return puzzleService.search(filter)
        .map(GrpcMapper::toPuzzleGrpc)
        .onErrorResume(ex ->
            Mono.error(new ApiGrpcBonusGameException(ex, PuzzleApi.class.getName(), "search"))
        )
        .doOnError(ex -> log.error("Error in search puzzle: {}", ex.getMessage(), ex));
  }

  @Override
  public Mono<PuzzleGrpc> getPuzzle(NullableLong request) {
    return puzzleService.getPuzzle(request.getValue())
        .map(GrpcMapper::toPuzzleGrpc)
        .defaultIfEmpty(PuzzleGrpc.getDefaultInstance());
  }

  @Override
  public Mono<NullableLong> save(PuzzleRequestGrpc request) {
    PuzzleRequest dto = new PuzzleRequest(
        request.getName().getValue(),
        request.getType().getValue(),
        request.getGameType().getValue(),
        request.getRarity().getValue(),
        request.getUrl().getValue(),
        request.getPrize().getValue()
    );
    return puzzleService.save(dto)
        .map(id -> NullableLong.newBuilder().setValue(id).build());
  }

  @Override
  public Mono<NullableInt> update(UpdatePuzzleRequestGrpc request) {
    PuzzleRequest dto = new PuzzleRequest(
        request.getPayload().getName().getValue(),
        request.getPayload().getType().getValue(),
        request.getPayload().getGameType().getValue(),
        request.getPayload().getRarity().getValue(),
        request.getPayload().getUrl().getValue(),
        request.getPayload().getPrize().getValue()
    );
    return puzzleService.update(request.getPuzzleId().getValue(), dto)
        .map(result -> NullableInt.newBuilder().setValue(result).build())
        .onErrorResume(ex ->
            Mono.error(new ApiGrpcBonusGameException(ex, PuzzleApi.class.getName(), "update")));
  }

  @Override
  public Mono<NullableLong> updateById(PuzzleGrpc request) {
    Puzzle domain = GrpcMapper.toPuzzle(request);
    return puzzleService.updatePuzzleById(domain)
        .map(id -> NullableLong.newBuilder().setValue(id).build())
        .onErrorResume(ex ->
            Mono.error(new ApiGrpcBonusGameException(ex, PuzzleApi.class.getName(), "updateById")));
  }

  @Override
  protected Throwable onErrorMap(Throwable throwable) {
    log.error("handled in puzzle handler - {} ", throwable.getMessage(), throwable);
    if (throwable instanceof ApiGrpcBonusGameException grpcBonusGameException) {
      return GrpcBonusGameExceptionHandler.forException(grpcBonusGameException);
    }
    return GrpcBonusGameExceptionHandler.forException(throwable);
  }

}
