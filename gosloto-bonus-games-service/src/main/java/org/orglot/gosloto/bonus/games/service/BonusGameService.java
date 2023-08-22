package org.orglot.gosloto.bonus.games.service;

import com.google.common.reflect.TypeToken;
import com.google.gson.Gson;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.request.BonusGameBuy;
import org.orglot.bonus.games.model.response.BonusGame;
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

    private final GameConfig gameConfig;
    private final PurchaseClient purchaseClient;
    private final SiteSettings siteSettings;
    private final ScalePositionService scalePositionService;
    private final UsersSessionsRepository usersSessionsRepository;
    private final Gson gson = new Gson();
    private final BonusGameBuyRegistrationPublisher publisher;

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
        UserSession userSession = usersSessionsRepository.findBySessionState(userId, gameType, SessionState.START);
        if (Objects.isNull(userSession)) {
            return createSampleBonusGame(gameType, userId);
        }
        if (isUserSessionExpired(userSession)) {
            return BonusGame.buildBonusGameWithSessionId(userSession.getId());
        }
        usersSessionsRepository.updateSessionState(userSession.getId(), SessionState.EXPIRED);
        return createSampleBonusGame(gameType, userId);
    }

    public Map<String, String> buyGame(BonusGameBuy gameBuy, String data) {
        var session = usersSessionsRepository.findBySessionState(gameBuy.getUserId(), gameBuy.getGameType(),
                SessionState.START);
        if (session == null || SessionState.START.equals(session.getSessionState())) {
            log.error("buyGame: Session not found session={}", session);
            return Map.of("status", "error", "error", "session.notfound");
        }

        if (siteSettings.isPaymentsDisabled()) {
            String e = String.format("Payments disabled. Data is %s", data);
            log.warn(e);
            return Map.of("status", "error", "error", "payments.disabled");
        }
        // TODO: переделть бет дату
        Map<String, Integer> br = Map.of("naperstki_bonus", 1);
        List<BetData> bets = getBetData(br);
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

        publisher.publish(new BonusGameBuyRegistrationMessage(registrationRequest.getId(), gameBuy.getUserId(), gameBuy.getMobile(),
                session.getId()));

        return Map
                .of("status", "ok", "statusUrl", "/bonus/services/spa/buy/registration-status/" + registrationRequest.getId());
    }

    private boolean isUserSessionExpired(@NonNull UserSession userSession) {
        return LocalDateTime.from(userSession.getCreateDate().toInstant())
                .plusDays(30)
                .isBefore(LocalDateTime.now());
    }

    private BonusGame createSampleBonusGame(@NonNull String gameType, long userId) {
        var scalePositionsEnrichedPuzzleItem =
                scalePositionService.getScalePositionsEnrichedPuzzleItem(gameType, userId);
        return BonusGame.buildBonusGameWithScalePositions(scalePositionsEnrichedPuzzleItem.getScalePositionWithPuzzleItemList());
    }

    private List<BetData> getBetData(Map<String, Integer> br) {
        List<BetData> bets = new ArrayList<>();
        for (String g : br.keySet()) {
            GameVariant gameVariant = gameConfig.resolveVariant(g);
            GameType game = gameVariant.getGameType();
            BetData betData = null;
            if (GameType.NAPERSTKI_BONUS.equals(game) || GameType.NAPERSTKI_2CLICK_BONUS.equals(game)) {
                ThimbleType type = ThimbleType.valueOf(gameVariant.getDesign().toUpperCase());
                betData = new ThimblesBetData(game, BetType.STANDARD, type, GameType.NAPERSTKI_BONUS.equals(game));
            } else if (GameType.FIFTY_FIFTY_BONUS.equals(game)) {
                betData = new SimpleInstantBetData(game, BetType.AUTO);
            } else if (GameType.TOCHNO_BONUS.equals(game)) {
                betData = new SimpleInstantBetData(game, BetType.AUTO,
                        new TochnoExtra(TochnoExtra.SerialType.valueOf(gameVariant.getDesign())));
            } else if (GameType.POBELOCHKA_BONUS.equals(game)) {
                betData = new SimpleInstantBetData(game, BetType.AUTO, new PobelochkaExtra(
                        PobelochkaExtra.SerialType.valueOf(gameVariant.getDesign())));
            } else if (GameType.MINESWEEPER_BONUS.equals(game)) {
                MinesweeperExtra.SerialType st = MinesweeperExtra.SerialType.S1;
                if (gameVariant.getDesign() != null) {
                    st = MinesweeperExtra.SerialType.valueOf(gameVariant.getDesign());
                }
                betData = new SimpleInstantBetData(game, BetType.AUTO, new MinesweeperExtra(st));
            }
            if (betData != null) {
                for (int i = 0; i < br.get(g); i++) {
                    bets.add(betData);
                }
            }
        }
        return bets;
    }


}
