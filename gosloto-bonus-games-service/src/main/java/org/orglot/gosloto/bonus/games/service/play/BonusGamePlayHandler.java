package org.orglot.gosloto.bonus.games.service.play;

import lombok.NonNull;
import org.orglot.bonus.games.model.response.BonusGamePlayStatus;
import org.orglot.gosloto.bonus.games.model.Game;
import org.orglot.gosloto.bonus.games.model.UserSession;

public interface BonusGamePlayHandler {

    /**
     * Поддерживается ли данный тип игры хэндлером
     *
     * @param game - тип игры
     * @return
     */
    boolean supportedGame(Game game);

    BonusGamePlayStatus play(UserSession userSession);

    BonusGamePlayStatus playStatus(@NonNull UserSession userSession);
}
