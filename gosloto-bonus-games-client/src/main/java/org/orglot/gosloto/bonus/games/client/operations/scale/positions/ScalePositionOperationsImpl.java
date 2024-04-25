package org.orglot.gosloto.bonus.games.client.operations.scale.positions;

import io.grpc.ManagedChannel;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.GrpcMapper;
import org.orglot.bonus.games.model.response.AllScalePositionsEnrichedPuzzleItem;
import org.orglot.bonus.games.model.response.ScalePositionsEnrichedPuzzleItem;
import org.orglot.gosloto.bonus.games.grpc.scale.positions.GetAllScalePositionsEnrichedPuzzleItemRequest;
import org.orglot.gosloto.bonus.games.grpc.scale.positions.GetScalePositionsEnrichedPuzzleItemRequest;
import org.orglot.gosloto.bonus.games.grpc.scale.positions.ReactorGrpcScalePositionServiceGrpc;
import reactor.core.publisher.Mono;

@Slf4j
public class ScalePositionOperationsImpl implements ScalePositionOperations {

    private final ReactorGrpcScalePositionServiceGrpc.ReactorGrpcScalePositionServiceStub scalePositionService;

    public ScalePositionOperationsImpl(ManagedChannel channel) {
        this.scalePositionService = ReactorGrpcScalePositionServiceGrpc.newReactorStub(channel);
    }
    
    @Override
    public Mono<ScalePositionsEnrichedPuzzleItem> getScalePositionsEnrichedPuzzleItem(@NonNull String gameType, long userId) {
        return scalePositionService.getScalePositionsEnrichedPuzzleItem(GetScalePositionsEnrichedPuzzleItemRequest.newBuilder()
                        .setGameType(gameType)
                        .setUserId(userId)
                        .build())
                .map(GrpcMapper::toScalePositionsEnrichedPuzzleItem)
                .defaultIfEmpty(ScalePositionsEnrichedPuzzleItem.builder().build())
                .doOnError(error -> log.error("Error when getScalePositionsEnrichedPuzzleItem: {}", error.getMessage()));
    }

    @Override
    public Mono<AllScalePositionsEnrichedPuzzleItem> getAllScalePositionsEnrichedPuzzleItem(long userId) {
        return scalePositionService.getAllScalePositionsEnrichedPuzzleItem(
                GetAllScalePositionsEnrichedPuzzleItemRequest.newBuilder().setUserId(userId).build())
                .map(GrpcMapper::toAllScalePositionsEnrichedPuzzleItem)
                .defaultIfEmpty(AllScalePositionsEnrichedPuzzleItem.builder().build())
                .doOnError(error -> log.error("Error when getAllScalePositionsEnrichedPuzzleItem: {}", error.getMessage()));
    }
}
