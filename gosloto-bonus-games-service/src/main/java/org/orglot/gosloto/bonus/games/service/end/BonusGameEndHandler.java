package org.orglot.gosloto.bonus.games.service.end;

import org.orglot.bonus.games.model.response.GameCompleteResult;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.UserSession;

public interface BonusGameEndHandler {

    /**
     * Поддерживается ли данный тип игры хэндлером
     *
     * @param game - тип игры
     * @return
     */
    boolean supportedGame(Game game);

    GameCompleteResult endBonusGame(UserSession userSession, Boolean isWin, String mobile);

}
