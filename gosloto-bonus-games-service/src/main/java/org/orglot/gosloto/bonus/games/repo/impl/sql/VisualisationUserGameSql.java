package org.orglot.gosloto.bonus.games.repo.impl.sql;

import lombok.experimental.UtilityClass;

@UtilityClass
public class VisualisationUserGameSql {

  public static final String FIND_ACTIVE_SESSION_BY_USER = """
        SELECT id, session_id, game_type, user_id, draw_id, combinations, cell_rewards, status, created_date
        FROM "bonus-games".visualization_user_games
        WHERE game_type = :gameType AND user_id = :userId AND status != 'SUCCESS'
        ORDER BY id DESC
        LIMIT 1
        """;

  public static final String FIND_STATUS_BY_USER_AND_DRAW = """
        SELECT status FROM "bonus-games".visualization_user_games
        WHERE user_id = :userId AND draw_id = :drawId
        ORDER BY id DESC
        LIMIT 1
        """;

  public static final String INSERT = """
        insert into "bonus-games".visualization_user_games
            (session_id, game_type, user_id, draw_id, combinations, cell_rewards, status)
        values
            (:sessionId::uuid, :gameType, :userId, :drawId, :combinations::jsonb, :cellRewards::jsonb, :status)
        """;

  public static final String UPDATE_STATUS = """
        update "bonus-games".visualization_user_games
        set status = :status
        where id = :id
        """;
}
