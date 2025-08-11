package org.orglot.gosloto.bonus.games.client.operations.main;

import io.grpc.ManagedChannel;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.GrpcMapper;
import org.orglot.bonus.games.model.filter.puzzle.PuzzleFilter;
import org.orglot.bonus.games.model.puzzle.Puzzle;
import org.orglot.bonus.games.model.puzzle.PuzzleRequest;
import org.orglot.gosloto.bonus.games.grpc.ReactorPuzzleServiceGrpc;
import org.orglot.gosloto.bonus.games.grpc.model.NullableLong;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Slf4j
public class PuzzleOperationsImpl implements PuzzleOperations {

  private final ReactorPuzzleServiceGrpc.ReactorPuzzleServiceStub puzzleService;

  public PuzzleOperationsImpl(ManagedChannel channel) {
    this.puzzleService = ReactorPuzzleServiceGrpc.newReactorStub(channel);
  }

  @Override
  public Flux<Puzzle> search(PuzzleFilter filter) {
    return puzzleService.search(GrpcMapper.toPuzzleFilterGrpc(filter))
        .map(GrpcMapper::toPuzzle)
        .doOnError(e -> log.error("Error in search puzzle: {}", e.getMessage()));
  }

  @Override
  public Mono<Puzzle> getPuzzle(Long puzzleId) {
    NullableLong request = puzzleId != null ?
        NullableLong.newBuilder().setValue(puzzleId).build() :
        NullableLong.newBuilder().build();
    return puzzleService.getPuzzle(request)
        .map(GrpcMapper::toPuzzle)
        .doOnError(e -> log.error("Error in getPuzzle: {}", e.getMessage()));
  }

  @Override
  public Mono<Long> save(PuzzleRequest request) {
    return puzzleService.save(GrpcMapper.toPuzzleRequestGrpc(request))
        .map(res -> res.hasValue() ? res.getValue() : null)
        .doOnError(e -> log.error("Error in save puzzle: {}", e.getMessage()));
  }

  @Override
  public Mono<Integer> update(Long puzzleId, PuzzleRequest request) {
    return puzzleService.update(GrpcMapper.toUpdatePuzzleRequestGrpc(puzzleId, request))
        .map(res -> res.hasValue() ? res.getValue() : null)
        .doOnError(e -> log.error("Error in update puzzle: {}", e.getMessage()));
  }

  @Override
  public Mono<Long> updatePuzzleById(Puzzle puzzle) {
    return puzzleService.updateById(GrpcMapper.toPuzzleGrpc(puzzle))
        .map(res -> res.hasValue() ? res.getValue() : null)
        .doOnError(e -> log.error("Error in updatePuzzleById: {}", e.getMessage()));
  }

}

