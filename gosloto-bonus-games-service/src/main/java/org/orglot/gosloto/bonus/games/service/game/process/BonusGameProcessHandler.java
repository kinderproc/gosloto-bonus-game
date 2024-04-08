package org.orglot.gosloto.bonus.games.service.game.process;

import lombok.NonNull;
import org.orglot.bonus.games.model.response.BonusGamePlayStatus;
import org.orglot.bonus.games.model.response.GameCompleteResult;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.UserSession;

public interface BonusGameProcessHandler {

    /**
     * Поддерживается ли данный тип игры хэндлером
     *
     * @param game - тип игры
     * @return
     */
    boolean supportedGame(Game game);

    BonusGamePlayStatus play(UserSession userSession);

    BonusGamePlayStatus playStatus(@NonNull UserSession userSession);

    GameCompleteResult endBonusGame(UserSession userSession, Boolean isWin, String mobile);

}
