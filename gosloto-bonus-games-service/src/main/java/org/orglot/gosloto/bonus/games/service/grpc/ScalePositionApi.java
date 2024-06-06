package org.orglot.gosloto.bonus.games.service.grpc;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.bonus.games.exception.ApiGrpcBonusGameException;
import org.orglot.gosloto.bonus.games.exception.GrpcBonusGameExceptionHandler;
import org.orglot.gosloto.bonus.games.grpc.scale.positions.AllScalePositionsEnrichedPuzzleItemGrpc;
import org.orglot.gosloto.bonus.games.grpc.scale.positions.GetAllScalePositionsEnrichedPuzzleItemRequest;
import org.orglot.gosloto.bonus.games.grpc.scale.positions.GetScalePositionsEnrichedPuzzleItemRequest;
import org.orglot.gosloto.bonus.games.grpc.scale.positions.ReactorGrpcScalePositionServiceGrpc;
import org.orglot.gosloto.bonus.games.grpc.scale.positions.ScalePositionsEnrichedPuzzleItemGrpc;
import org.orglot.gosloto.bonus.games.service.ScalePositionService;
import org.orglot.gosloto.bonus.games.service.grpc.mapper.GrpcMapper;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Slf4j
@Component
@RequiredArgsConstructor
public class ScalePositionApi extends ReactorGrpcScalePositionServiceGrpc.GrpcScalePositionServiceImplBase {

    private final ScalePositionService scalePositionService;

    @Override
    public Mono<ScalePositionsEnrichedPuzzleItemGrpc> getScalePositionsEnrichedPuzzleItem(
            GetScalePositionsEnrichedPuzzleItemRequest request) {
        return scalePositionService.getScalePositionsEnrichedPuzzleItem(request.getGameType(), request.getUserId())
                .map(GrpcMapper::toScalePositionsEnrichedPuzzleItemGrpc)
                .switchIfEmpty(Mono.just(ScalePositionsEnrichedPuzzleItemGrpc.getDefaultInstance()))
                .onErrorResume(ex -> Mono.error(new ApiGrpcBonusGameException(ex, BonusGameApi.class.getName(),
                        "transfergetScalePositionsEnrichedPuzzleItemStatus")))
                .doOnError(ex -> log.error(ex.getMessage(), ex));
    }

    @Override
    public Mono<AllScalePositionsEnrichedPuzzleItemGrpc> getAllScalePositionsEnrichedPuzzleItem(
            GetAllScalePositionsEnrichedPuzzleItemRequest request) {
        return scalePositionService.getAllScalePositionsEnrichedPuzzleItem(request.getUserId())
                .map(GrpcMapper::toAllScalePositionsEnrichedPuzzleItemGrpc)
                .switchIfEmpty(Mono.just(AllScalePositionsEnrichedPuzzleItemGrpc.getDefaultInstance()))
                .onErrorResume(ex -> Mono.error(new ApiGrpcBonusGameException(ex, BonusGameApi.class.getName(),
                        "getAllScalePositionsEnrichedPuzzleItem")))
                .doOnError(ex -> log.error(ex.getMessage(), ex));
    }

    @Override
    protected Throwable onErrorMap(Throwable throwable) {
        log.error("handled in global handler - {} ", throwable.getMessage(), throwable);
        if (throwable instanceof ApiGrpcBonusGameException grpcBonusGameException) {
            return GrpcBonusGameExceptionHandler.forException(grpcBonusGameException);
        }
        return GrpcBonusGameExceptionHandler.forException(throwable);
    }
}
