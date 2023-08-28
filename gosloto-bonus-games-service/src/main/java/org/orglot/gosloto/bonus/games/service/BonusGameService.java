package org.orglot.gosloto.bonus.games.service;

import com.google.common.reflect.TypeToken;
import com.google.gson.Gson;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.request.BonusGameBuy;
import org.orglot.bonus.games.model.response.BonusGame;
import org.orglot.bonus.games.model.response.BonusGameBuyResponse;
import org.orglot.gosloto.app.model.game.GameVariant;
import org.orglot.gosloto.app.model.game.config.GameConfig;
import org.orglot.gosloto.app.model.utils.SiteSettings;
import org.orglot.gosloto.app.model.web.bet.BetRequest;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.repo.UsersSessionsRepository;
import org.orglot.gosloto.bonus.games.service.rabbit.BonusGameBuyRegistrationMessage;
import org.orglot.gosloto.bonus.games.service.rabbit.BonusGameBuyRegistrationPublisher;
import org.orglot.gosloto.bonus.games.service.rabbit.RabbitProperties;
import org.orglot.gosloto.game.GameType;
import org.orglot.gosloto.game.betdata.BetData;
import org.orglot.gosloto.game.betdata.BetType;
import org.orglot.gosloto.game.games.instant.SimpleInstantBetData;
import org.orglot.gosloto.game.games.instant.extra.MinesweeperExtra;
import org.orglot.gosloto.game.games.instant.extra.PobelochkaExtra;
import org.orglot.gosloto.game.games.instant.extra.TochnoExtra;
import org.orglot.gosloto.game.games.thimbles.ThimbleType;
import org.orglot.gosloto.game.games.thimbles.ThimblesBetData;
import org.orglot.gosloto.model.invoice.CustomerData;
import org.orglot.gosloto.model.invoice.Source;
import org.orglot.gosloto.model.purchase.PaymentServiceAndCategory;
import org.orglot.gosloto.model.purchase.PurchaseServiceType;
import org.orglot.gosloto.purchase.client.PurchaseClient;
import org.orglot.gosloto.purchase.models.invoice.request.InvoiceRequestMessage;
import org.orglot.gosloto.web.domain.CurrentDomain;
import org.springframework.stereotype.Service;

import java.lang.reflect.Type;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class BonusGameService {
    private static final List<String> GAMES = Arrays.stream(Game.values()).map(Enum::name).toList();

    private final PurchaseClient purchaseClient;
    private final SiteSettings siteSettings;
    private final ScalePositionService scalePositionService;
    private final UsersSessionsRepository usersSessionsRepository;
    private final UserSessionService userSessionService;
    private final Gson gson = new Gson();
    private final BonusGameBuyRegistrationPublisher publisher;
    private final RabbitProperties properties;

    @SuppressWarnings("serial")
    private final Type buyType = new TypeToken<Map<String, Integer>>() {
    }.getType();

    public List<String> getAvailableBonusGames() {
        return GAMES;
    }

    /**
     * Метод для получения информации о бонусной игре для указанного типа игры и идентификатора пользователя.
     * Если существует активная сессия пользователя для указанного типа игры и идентификатора пользователя,
     * и сессия была создана до текущей даты и времени, возвращает объект BonusGame с идентификатором сессии.
     *
     * Если не найдена активная сессия пользователя или сессия была создана после текущей даты и времени,
     * получает позиции шкалы и элементы пазла, связанные с указанным типом игры и идентификатором пользователя,
     * и возвращает объект BonusGame с полученными позициями шкалы и элементами пазла.
     *
     * @param gameType тип игры
     * @param userId   идентификатор пользователя
     * @return объект BonusGame
     */
    public BonusGame getBonusGame(@NonNull String gameType, long userId) {
        Game game = Game.valueOf(gameType);
        UserSession userSession = usersSessionsRepository.findBySessionState(userId, game, SessionState.START);
        if (Objects.isNull(userSession)) {
            return createSampleBonusGame(game, userId);
        }
        if (isUserSessionExpired(userSession)) {
            return BonusGame.buildBonusGameWithSessionId(userSession.getId());
        }
        usersSessionsRepository.updateSessionState(userSession.getId(), SessionState.EXPIRED);
        return createSampleBonusGame(game, userId);
    }

    public BonusGameBuyResponse buyGame(BonusGameBuy gameBuy) {
        if (siteSettings.isPaymentsDisabled()) {
            log.warn("Payments disabled. gameBuy = {}", gameBuy);
            return new BonusGameBuyResponse("error", "payments.disabled");
        }
        List<BetData> bets = getBetData(gameBuy);
        Map<String, Object> extra = Map.of("v2", true);
        BetRequest betRequest = BetRequest
                .forBets(CurrentDomain.get().getOrigin(), Source.PURCHASE, bets, null, null, extra);
        var registrationRequest = purchaseClient.invoiceRegistrationRequestOps()
                .create(betRequest.getGameId(), gson.toJson(betRequest),
                        CustomerData.idAndMobile(gameBuy.getUserId(), gameBuy.getMobile()),
                        PaymentServiceAndCategory.valueOf(PurchaseServiceType.BONUS), extra);
        if (!registrationRequest.isExisting()) {
            purchaseClient.invoiceRequestPublisherOps()
                    .register(new InvoiceRequestMessage(registrationRequest.getId(), betRequest.isRequiresResservtion()));
        }
        var sessionId = userSessionService.createUserSession(gameBuy);
        publisher.publishWithDelay(new BonusGameBuyRegistrationMessage(registrationRequest.getId(), gameBuy.getUserId(),
                gameBuy.getMobile(), sessionId), properties.getRegistrationDelay());

       return new BonusGameBuyResponse("ok");
    }

    private boolean isUserSessionExpired(@NonNull UserSession userSession) {
        return LocalDateTime.from(userSession.getCreateDate().toInstant())
                .plusDays(30)
                .isBefore(LocalDateTime.now());
    }

    private BonusGame createSampleBonusGame(@NonNull Game gameType, long userId) {
        var scalePositionsEnrichedPuzzleItem =
                scalePositionService.getScalePositionsEnrichedPuzzleItem(gameType, userId);
        return BonusGame.buildBonusGameWithScalePositions(scalePositionsEnrichedPuzzleItem.getScalePositionWithPuzzleItemList());
    }

    // TODO связать betData с ценой
    private List<BetData> getBetData(BonusGameBuy gameBuy) {
        List<BetData> bets = new ArrayList<>();
        Game game = Game.valueOf(gameBuy.getGameType());
        BetData betData = null;
        if (Game.SWEETS_CARNIVAL.equals(game)) {
            // Карнавал сладостей — TOCHNO_BONUS / tochno_bonus
            betData = new SimpleInstantBetData(GameType.TOCHNO_BONUS, BetType.AUTO,
                    new TochnoExtra(TochnoExtra.SerialType.A));
        } else if (Game.LUCKY_CHARGE.equals(game)) {
            // Заряд удачи — TOCHNO_BONUS / tochno_bonus
            betData = new SimpleInstantBetData(GameType.TOCHNO_BONUS, BetType.AUTO,
                    new TochnoExtra(TochnoExtra.SerialType.A));
        } else if (Game.TREASURE_ISLAND.equals(game)) {
            // Остров сокровищ — MINESWEEPER_BONUS / sapper_bonus
            MinesweeperExtra.SerialType st = MinesweeperExtra.SerialType.S1;
            betData = new SimpleInstantBetData(GameType.MINESWEEPER_BONUS, BetType.AUTO, new MinesweeperExtra(st));
        }
        if (betData != null) {
            bets.add(betData);
        }
        return bets;
    }

}
