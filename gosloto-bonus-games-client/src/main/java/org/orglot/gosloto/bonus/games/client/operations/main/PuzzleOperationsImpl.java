package org.orglot.gosloto.bonus.games.client.operations.main;

import com.google.protobuf.Int32Value;
import com.google.protobuf.Int64Value;
import io.grpc.ManagedChannel;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.filter.puzzle.PuzzleFilter;
import org.orglot.bonus.games.model.puzzle.PuzzleRequest;
import org.orglot.gosloto.bonus.games.grpc.ReactorPuzzleServiceGrpc;
import org.orglot.gosloto.bonus.games.model.Puzzle;
import org.orglot.gosloto.bonus.games.service.grpc.mapper.GrpcMapper;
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
  public Mono<Puzzle> getPuzzle(long puzzleId) {
    return puzzleService.getPuzzle(GrpcMapper.toIdValue(puzzleId))
        .map(GrpcMapper::toPuzzle)
        .doOnError(e -> log.error("Error in getPuzzle: {}", e.getMessage()));
  }

  @Override
  public Mono<Long> save(PuzzleRequest request) {
    return puzzleService.save(GrpcMapper.toPuzzleRequestGrpc(request))
        .map(Int64Value::getValue)
        .doOnError(e -> log.error("Error in save puzzle: {}", e.getMessage()));
  }

  @Override
  public Mono<Integer> update(long puzzleId, PuzzleRequest request) {
    return puzzleService.update(GrpcMapper.toUpdatePuzzleRequestGrpc(puzzleId, request))
        .map(Int32Value::getValue)
        .doOnError(e -> log.error("Error in update puzzle: {}", e.getMessage()));
  }

  @Override
  public Mono<Long> updatePuzzleById(Puzzle puzzle) {
    return puzzleService.updateById(GrpcMapper.toPuzzleGrpc(puzzle))
        .map(Int64Value::getValue)
        .doOnError(e -> log.error("Error in updatePuzzleById: {}", e.getMessage()));
  }

}

