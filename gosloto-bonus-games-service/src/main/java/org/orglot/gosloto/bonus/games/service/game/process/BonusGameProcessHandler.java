package org.orglot.gosloto.bonus.games.service.game.process;

import org.orglot.bonus.games.model.BonusGameType;
import org.orglot.bonus.games.model.response.GameCompleteResult;
import org.orglot.gosloto.bonus.games.model.UserSession;
import reactor.core.publisher.Mono;

public interface BonusGameProcessHandler {

    /**
     * Поддерживается ли данный тип игры хэндлером
     *
     * @param game - тип игры
     * @return
     */
    boolean supportedGame(BonusGameType game);

    Mono<GameCompleteResult> completeBonusGame(UserSession userSession,
                                               Boolean isWin,
                                               int score,
                                               int avscore,
                                               String mobile);

}
