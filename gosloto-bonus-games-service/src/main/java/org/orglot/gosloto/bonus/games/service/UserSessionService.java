package org.orglot.gosloto.bonus.games.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.orglot.bonus.games.model.request.BonusGameBuy;
import org.orglot.gosloto.bonus.games.model.SessionState;
import org.orglot.gosloto.bonus.games.model.UserSession;
import org.orglot.gosloto.bonus.games.model.UserSessionRedis;
import org.orglot.gosloto.bonus.games.repo.UsersSessionsRepository;
import org.springframework.stereotype.Service;

import java.util.UUID;
import javax.validation.constraints.NotNull;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserSessionService {
    private final UsersSessionsRepository usersSessionsRepository;

    public UserSession findByUUID(UUID uuid) {
        return usersSessionsRepository.findByUUID(uuid);
    }

    public UserSession findByUUIDAndUserId(UUID uuid, Long userId) {
        return usersSessionsRepository.findByUUIDAndUserId(uuid, userId);
    }

    public UserSessionRedis fillRedisSession(BonusGameBuy gameBuy, String puzzleItemId, Long nominalID, Integer price) {
        UserSessionRedis userSession = new UserSessionRedis();
        userSession.setUuid(UUID.randomUUID());
        userSession.setGameType(gameBuy.getGameType());
        userSession.setUserId(gameBuy.getUserId());
        userSession.setPuzzleItemId(puzzleItemId);
        userSession.setScalePositionId(nominalID);
        userSession.setMobile(gameBuy.getMobile());
        userSession.setPrice(price);
        return userSession;
    }

    public UUID createUserSession(UserSessionRedis rs, long ticketId) {
        UserSession userSession = new UserSession();
        userSession.setUuid(rs.getUuid());
        userSession.setGameType(rs.getGameType());
        userSession.setUserId(rs.getUserId());
        userSession.setPuzzleItemId(rs.getPuzzleItemId());
        userSession.setScalePositionId(rs.getScalePositionId());
        userSession.setTicketId(ticketId);
        return usersSessionsRepository.createUserSession(userSession);
    }

    public UUID createUserSession(UUID newUUID, String gameType, Long userId, String bet, Long invoiceId, String sapTransactionId,
                                  Long scalePositionId, String puzzleItemId) {
        UserSession userSession = new UserSession();
        userSession.setUuid(newUUID);
        userSession.setGameType(gameType);
        userSession.setUserId(userId);
        userSession.setBet(bet);
        userSession.setInvoiceId(invoiceId);
        userSession.setSapTransactionId(sapTransactionId);
        userSession.setPuzzleItemId(puzzleItemId);
        userSession.setScalePositionId(scalePositionId);
        return usersSessionsRepository.createUserSession(userSession);
    }

    public Boolean updateState(@NotNull UUID uuid, @NotNull SessionState sessionState) {
        return usersSessionsRepository.updateSessionState(uuid, sessionState);
    }

    public Boolean updatePuzzleItemId(@NotNull UUID uuid, @NotNull String puzzleItemId) {
        return usersSessionsRepository.updatePuzzleItem(uuid, puzzleItemId);
    }

    public Boolean playUserSession(UUID uuid, Integer prize) {
        return usersSessionsRepository.updatePrizeAndStateByUUID(uuid, prize, SessionState.IN_PROGRESS);
    }

    public Boolean endUserSession(UUID uuid, Integer prize) {
        return usersSessionsRepository.updatePrizeAndStateByUUID(uuid, prize, SessionState.COMPLETED);
    }

    public Boolean endUserSession(UUID uuid) {
        return usersSessionsRepository.updateSessionState(uuid, SessionState.COMPLETED);
    }
}
