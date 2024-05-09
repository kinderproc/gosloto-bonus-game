package org.orglot.gosloto.bonus.games.service.grpc.mapper;

import com.google.protobuf.NullValue;
import com.google.protobuf.Timestamp;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import org.orglot.bonus.games.model.request.BonusGameBuy;
import org.orglot.bonus.games.model.response.AllScalePositionsEnrichedPuzzleItem;
import org.orglot.bonus.games.model.response.BonusGameBuyStatus;
import org.orglot.bonus.games.model.response.BonusGameCollection;
import org.orglot.bonus.games.model.response.BonusGameConfigOrLastSession;
import org.orglot.bonus.games.model.response.BonusGamePlayStatus;
import org.orglot.bonus.games.model.response.BonusGameTransferStatus;
import org.orglot.bonus.games.model.response.GameCompleteResult;
import org.orglot.bonus.games.model.response.GameModeResponse;
import org.orglot.bonus.games.model.response.PriceAndScaleOfMode;
import org.orglot.bonus.games.model.response.Reward;
import org.orglot.bonus.games.model.response.ScalePositionWithPuzzleItem;
import org.orglot.bonus.games.model.response.ScalePositionsEnrichedPuzzleItem;
import org.orglot.bonus.games.model.response.config.ModeTypeGameConfig;
import org.orglot.gosloto.bonus.games.grpc.BonusGameBuyRequest;
import org.orglot.gosloto.bonus.games.grpc.BonusGameBuyStatusGrpc;
import org.orglot.gosloto.bonus.games.grpc.BonusGameCollectionItem;
import org.orglot.gosloto.bonus.games.grpc.BonusGameConfigOrLastSessionResponse;
import org.orglot.gosloto.bonus.games.grpc.BonusGamePlayStatusGrpc;
import org.orglot.gosloto.bonus.games.grpc.BonusGameTransferStatusGrpc;
import org.orglot.gosloto.bonus.games.grpc.GameCompleteResultGrpc;
import org.orglot.gosloto.bonus.games.grpc.GameConfig;
import org.orglot.gosloto.bonus.games.grpc.GameModeResponseGrpc;
import org.orglot.gosloto.bonus.games.grpc.GameTypeResponseGrpc;
import org.orglot.gosloto.bonus.games.grpc.GetUserCollectionElement;
import org.orglot.gosloto.bonus.games.grpc.GetUserCollectionResponse;
import org.orglot.gosloto.bonus.games.grpc.LastSession;
import org.orglot.gosloto.bonus.games.grpc.NullableLastSession;
import org.orglot.gosloto.bonus.games.grpc.NullableRewardsGrpc;
import org.orglot.gosloto.bonus.games.grpc.PriceAndScaleOfModeGrpc;
import org.orglot.gosloto.bonus.games.grpc.RewardGrpc;
import org.orglot.gosloto.bonus.games.grpc.RewardsGrpc;
import org.orglot.gosloto.bonus.games.grpc.StatusGrpc;
import org.orglot.gosloto.bonus.games.grpc.model.IntegerList;
import org.orglot.gosloto.bonus.games.grpc.model.NullableInt;
import org.orglot.gosloto.bonus.games.grpc.model.NullableInteger;
import org.orglot.gosloto.bonus.games.grpc.model.NullableIntegerList;
import org.orglot.gosloto.bonus.games.grpc.model.NullableString;
import org.orglot.gosloto.bonus.games.grpc.model.NullableStringList;
import org.orglot.gosloto.bonus.games.grpc.model.ScalePositionWithPuzzleItemGrpc;
import org.orglot.gosloto.bonus.games.grpc.model.StringList;
import org.orglot.gosloto.bonus.games.grpc.scale.positions.AllScalePositionsEnrichedPuzzleItemGrpc;
import org.orglot.gosloto.bonus.games.grpc.scale.positions.ScalePositionsEnrichedPuzzleItemGrpc;
import org.orglot.gosloto.bonus.games.model.Game;
import org.springframework.util.CollectionUtils;

import java.sql.Date;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@UtilityClass
public class GrpcMapper {

    public static NullableStringList toNullableStringList(List<String> strings) {
        List<NullableString> stringList = new ArrayList<>();
        if (CollectionUtils.isEmpty(strings)) {
            return NullableStringList.newBuilder().setNull(NullValue.NULL_VALUE).build();
        }
        strings.forEach(string -> stringList.add(Objects.isNull(string) ?
                NullableString.newBuilder().setNull(NullValue.NULL_VALUE).build() :
                toNullableString(string)));

        return NullableStringList.newBuilder()
                .setData(StringList.newBuilder().addAllData(stringList).build())
                .build();
    }

    public static NullableString toNullableString(String string) {
        if (Objects.isNull(string)) {
            return NullableString.newBuilder().setNull(NullValue.NULL_VALUE).build();
        }
        return NullableString.newBuilder().setValue(string).build();
    }

    public static GameTypeResponseGrpc toGameTypeResponseGrpc(Game game) {
        return GameTypeResponseGrpc.newBuilder().setGameName(game.name()).setCode(game.getCode()).build();
    }

    public static BonusGameConfigOrLastSessionResponse toBonusGameConfigOrUserSessionResponse(BonusGameConfigOrLastSession response) {
        if (Objects.isNull(response)) {
            return BonusGameConfigOrLastSessionResponse.getDefaultInstance();
        }
        var bonusGameConfigOrLastSessionResponse = BonusGameConfigOrLastSessionResponse.newBuilder();
        if (Objects.nonNull(response.getGameConfig())) {
            bonusGameConfigOrLastSessionResponse.setGameConfig(toGameConfig(response.getGameConfig()));
        }
        if (Objects.nonNull(response.getSessionUUID())) {
            bonusGameConfigOrLastSessionResponse
                    .setSessionUUID(NullableString.newBuilder().setValue(response.getSessionUUID().toString()).build());
        }
        if (Objects.nonNull(response.getLastSession())) {
            var lastSession = response.getLastSession();
            bonusGameConfigOrLastSessionResponse
                    .setLastSession(NullableLastSession.newBuilder()
                            .setValue(LastSession.newBuilder()
                                    .putAllScale(Objects.nonNull(lastSession.getScale()) ? lastSession.getScale() : Map.of())
                                    .setSessionUUID(lastSession.getSessionUUID().toString())
                                    .setModeNumber(Objects.nonNull(lastSession.getModeNumber()) ?
                                            NullableInt.newBuilder().setValue(lastSession.getModeNumber()).build() :
                                            NullableInt.newBuilder().setNull(NullValue.NULL_VALUE).build())
                                    .setPrice(Objects.nonNull(lastSession.getPrice()) ?
                                            NullableInt.newBuilder().setValue(lastSession.getPrice()).build() :
                                            NullableInt.newBuilder().setNull(NullValue.NULL_VALUE).build())
                                    .setPrizes(Objects.nonNull(lastSession.getPrizes()) ?
                                            NullableIntegerList.newBuilder().setData(toIntegerList(lastSession.getPrizes())).build() :
                                            NullableIntegerList.newBuilder().setNull(NullValue.NULL_VALUE).build())
                                    .build())
                            .build());
        }
        if (Objects.nonNull(response.getScalePositionWithPuzzleItemList())) {
            bonusGameConfigOrLastSessionResponse
                    .addAllScalePositionWithPuzzleItemList(
                            toScalePositionWithPuzzleItemGrpc(response.getScalePositionWithPuzzleItemList())
                    );
        }
        return bonusGameConfigOrLastSessionResponse.build();
    }

    public static IntegerList toIntegerList(List<Integer> integerList) {
        return IntegerList.newBuilder().addAllData(integerList.stream()
                .map(integer -> Objects.isNull(integer) ? NullableInteger.newBuilder().setNull(NullValue.NULL_VALUE).build() :
                        NullableInteger.newBuilder().setValue(integer).build())
                .collect(Collectors.toList())
        ).build();
    }

    public static org.orglot.gosloto.bonus.games.grpc.NullableGameConfig toGameConfig(ModeTypeGameConfig gameConfig) {
        return org.orglot.gosloto.bonus.games.grpc.NullableGameConfig.newBuilder()
                .setValue(GameConfig.newBuilder()
                        .setGameType(gameConfig.getGameType())
                        .addAllModes(toGameModeResponseGrpc(gameConfig.getModes()))
                        .build())
                .build();
    }

    public static List<GameModeResponseGrpc> toGameModeResponseGrpc(List<GameModeResponse> response) {
        return response.stream()
                .map(mode -> GameModeResponseGrpc.newBuilder()
                        .addAllPriceAndScale(toPriceAndScaleOfModeGrpcList(mode.getPriceAndScale()))
                        .setModeNumber(mode.getModeNumber())
                        .setDescription(StringUtils.isBlank(mode.getDescription()) ?
                                NullableString.newBuilder().setNull(NullValue.NULL_VALUE).build() :
                                NullableString.newBuilder().setValue(mode.getDescription()).build())
                        .build())
                .collect(Collectors.toList());
    }

    private List<PriceAndScaleOfModeGrpc> toPriceAndScaleOfModeGrpcList(List<PriceAndScaleOfMode> priceAndScaleOfModes) {
        return priceAndScaleOfModes.stream()
                .map(priceAndScaleOfMode -> PriceAndScaleOfModeGrpc.newBuilder()
                        .setPrice(priceAndScaleOfMode.getPrice())
                        .putAllScale(priceAndScaleOfMode.getScale())
                        .build())
                .collect(Collectors.toList());
    }

    public static List<ScalePositionWithPuzzleItemGrpc> toScalePositionWithPuzzleItemGrpc(List<ScalePositionWithPuzzleItem> response) {
        return response.stream()
                .map(item -> ScalePositionWithPuzzleItemGrpc.newBuilder().setPuzzleItemId(item.getPuzzleItemId())
                        .setNominalId(item.getNominalID()).setPrice(item.getPrice()).setUrl(item.getUrl()).build())
                .collect(Collectors.toList());

    }

    public static BonusGameBuy toBonusGameBuy(BonusGameBuyRequest request) {
        return BonusGameBuy.builder()
                .gameType(request.getGameType())
                .mode(request.getMode().hasValue() ? request.getMode().getValue() : null)
                .price(request.getPrice().hasValue() ? request.getPrice().getValue() : null)
                .userId(request.getUserId())
                .nominalID(request.getNominalID().hasValue() ? request.getNominalID().getValue() : null)
                .mobile(request.getMobile())
                .build();
    }

    public static BonusGameBuyStatusGrpc toBonusGameBuyStatusGrpc(BonusGameBuyStatus bonusGameBuyStatus) {
        var bonusGameBuyStatusGrpc = BonusGameBuyStatusGrpc.newBuilder()
                .setStatus(StatusGrpc.valueOf(bonusGameBuyStatus.getStatus().name()));

        if (Objects.nonNull(bonusGameBuyStatus.getSessionUUID())) {
            bonusGameBuyStatusGrpc.setSessionUUID(NullableString.newBuilder()
                    .setValue(bonusGameBuyStatus.getSessionUUID().toString())
                    .build());
        }

        if (Objects.nonNull(bonusGameBuyStatus.getError())) {
            bonusGameBuyStatusGrpc.setError(NullableString.newBuilder()
                    .setValue(bonusGameBuyStatus.getError())
                    .build());
        }
        return bonusGameBuyStatusGrpc.build();
    }

    public static BonusGamePlayStatusGrpc toBonusGamePlayStatusGrpc(BonusGamePlayStatus bonusGamePlayStatus) {
        var bonusGameBuyStatusGrpc = BonusGamePlayStatusGrpc.newBuilder()
                .setStatus(StatusGrpc.valueOf(bonusGamePlayStatus.getStatus().name()));

        if (Objects.nonNull(bonusGamePlayStatus.getSessionUUID())) {
            bonusGameBuyStatusGrpc.setSessionUUID(NullableString.newBuilder()
                    .setValue(bonusGamePlayStatus.getSessionUUID().toString())
                    .build());
        }

        if (Objects.nonNull(bonusGamePlayStatus.getError())) {
            bonusGameBuyStatusGrpc.setError(NullableString.newBuilder()
                    .setValue(bonusGamePlayStatus.getError())
                    .build());
        }

        if (Objects.nonNull(bonusGamePlayStatus.getPrizes())) {
            bonusGameBuyStatusGrpc.setPrizes(NullableIntegerList.newBuilder()
                    .setData(toIntegerList(bonusGamePlayStatus.getPrizes()))
                    .build()
            );
        } else {
            bonusGameBuyStatusGrpc.setPrizes(NullableIntegerList.newBuilder()
                    .setNull(NullValue.NULL_VALUE)
                    .build()
            );
        }

        if (Objects.nonNull(bonusGamePlayStatus.getScale())) {
            bonusGameBuyStatusGrpc.putAllScale(bonusGamePlayStatus.getScale());
        }

        return bonusGameBuyStatusGrpc.build();
    }

    public static GameCompleteResultGrpc toGameCompleteResultGrpc(GameCompleteResult gameCompleteResult) {
        var gameCompleteResultGrpc = GameCompleteResultGrpc.newBuilder()
                .setStatus(StatusGrpc.valueOf(gameCompleteResult.getStatus().name()));
            gameCompleteResultGrpc.setTotalPrize(gameCompleteResult.getTotalPrize());
        if (Objects.nonNull(gameCompleteResult.getError())) {
            gameCompleteResultGrpc.setError(NullableString.newBuilder().setValue(gameCompleteResult.getError()).build());
        } else {
            gameCompleteResultGrpc.setError(NullableString.newBuilder().setNull(NullValue.NULL_VALUE).build());

        }
        if (CollectionUtils.isEmpty(gameCompleteResult.getRewards())) {
            gameCompleteResultGrpc.setRewards(NullableRewardsGrpc.newBuilder()
                    .setNull(NullValue.NULL_VALUE)
                    .build()
            );
        } else {
            gameCompleteResultGrpc.setRewards(NullableRewardsGrpc.newBuilder()
                    .setRewards(RewardsGrpc.newBuilder()
                            .addAllReward(toRewardGrpcList(gameCompleteResult.getRewards()))
                            .build())
                    .build());
        }
        return gameCompleteResultGrpc.build();
    }

    public List<RewardGrpc> toRewardGrpcList(List<Reward> rewards) {
        return rewards.stream()
                .map(reward -> {
                    var r = RewardGrpc.newBuilder().setId(reward.getId()).setUrl(reward.getUrl());
                    if (Objects.nonNull(reward.getValue())) {
                        r.setValue(NullableInt.newBuilder().setValue(reward.getValue()).build());
                    } else {
                        r.setValue(NullableInt.newBuilder().setNull(NullValue.NULL_VALUE).build());
                    }
                    return r.build();
                })
                .collect(Collectors.toList());
    }

    public static GetUserCollectionResponse toGetUserCollectionResponse(List<BonusGameCollection> collection) {
        var list = collection.stream()
                .map(element -> GetUserCollectionElement.newBuilder()
                        .setGameType(element.getGameType())
                        .setPuzzleID(element.getPuzzleID())
                        .setCreateDate(dateToTimestamp(element.getCreateDate()))
                        .setPuzzleURL(element.getPuzzleURL())
                        .addAllPuzzleItems(toPuzzleItems(element.getPuzzleItems()))
                        .build())
                .collect(Collectors.toList());
        return GetUserCollectionResponse.newBuilder().addAllGetUserCollectionElements(list).build();
    }

    public static Timestamp dateToTimestamp(Date date) {
        if (Objects.isNull(date)) {
            return Timestamp.getDefaultInstance();
        }
        long milliseconds = date.getTime();
        long seconds = milliseconds / 1000;
        int nanos = (int) ((milliseconds % 1000) * 1000000);
        return Timestamp.newBuilder().setSeconds(seconds).setNanos(nanos).build();
    }

    public static List<BonusGameCollectionItem> toPuzzleItems(List<org.orglot.bonus.games.model.response.BonusGameCollectionItem> items) {
        if (Objects.isNull(items)) {
            return Collections.emptyList();
        }
        return items.stream()
                .map(item -> BonusGameCollectionItem.newBuilder().setId(item.getId()).setUrl(item.getUrl()).build())
                .collect(Collectors.toList());
    }

    public static BonusGameTransferStatusGrpc toBonusGameTransferStatusGrpc(BonusGameTransferStatus bonusGameTransferStatus) {
        var bonusGameTransferStatusGrpc = BonusGameTransferStatusGrpc.newBuilder()
                .setStatus(StatusGrpc.valueOf(bonusGameTransferStatus.getStatus().name()));
        if (Objects.nonNull(bonusGameTransferStatus.getError())) {
            bonusGameTransferStatusGrpc.setError(NullableString.newBuilder()
                    .setValue(bonusGameTransferStatus.getError())
                    .build());
        }
        return bonusGameTransferStatusGrpc.build();
    }

    public static ScalePositionsEnrichedPuzzleItemGrpc toScalePositionsEnrichedPuzzleItemGrpc(ScalePositionsEnrichedPuzzleItem item) {
        if (Objects.isNull(item)) {
            return ScalePositionsEnrichedPuzzleItemGrpc.getDefaultInstance();
        }
        var scalePositionsEnrichedPuzzleItemGrpc = ScalePositionsEnrichedPuzzleItemGrpc.newBuilder();
        if (Objects.nonNull(item.getGameType())) {
            scalePositionsEnrichedPuzzleItemGrpc.setGameType(item.getGameType());
        }
        if (Objects.nonNull(item.getScalePositionWithPuzzleItemList())) {
            scalePositionsEnrichedPuzzleItemGrpc.addAllScalePositionWithPuzzleItemList(
                    toScalePositionWithPuzzleItemGrpc(item.getScalePositionWithPuzzleItemList())
            );
        }
        return scalePositionsEnrichedPuzzleItemGrpc.build();
    }

    public static AllScalePositionsEnrichedPuzzleItemGrpc toAllScalePositionsEnrichedPuzzleItemGrpc(
            AllScalePositionsEnrichedPuzzleItem allScalePositionsEnrichedPuzzleItem) {
        if (Objects.isNull(allScalePositionsEnrichedPuzzleItem)) {
            return AllScalePositionsEnrichedPuzzleItemGrpc.getDefaultInstance();
        }
        var allScalePositionsEnrichedPuzzleItemGrpc =
                AllScalePositionsEnrichedPuzzleItemGrpc.newBuilder();
        if (Objects.nonNull(allScalePositionsEnrichedPuzzleItem.getItems())) {
            allScalePositionsEnrichedPuzzleItemGrpc.addAllItems(
                    toScalePositionsEnrichedPuzzleItemGrpcList(allScalePositionsEnrichedPuzzleItem.getItems())
            );
        }
        return allScalePositionsEnrichedPuzzleItemGrpc.build();
    }

    public static List<ScalePositionsEnrichedPuzzleItemGrpc> toScalePositionsEnrichedPuzzleItemGrpcList(
            List<ScalePositionsEnrichedPuzzleItem> items) {
        return items.stream()
                .map(item -> ScalePositionsEnrichedPuzzleItemGrpc.newBuilder()
                        .setGameType(item.getGameType())
                        .addAllScalePositionWithPuzzleItemList(toScalePositionWithPuzzleItemGrpc(item.getScalePositionWithPuzzleItemList()))
                        .build()
                )
                .collect(Collectors.toList());
    }
}
