package org.orglot.gosloto.bonus.games.repo.impl.sql;

import lombok.experimental.UtilityClass;

@UtilityClass
public class VisualisationUserGameSql {

  public static final String FIND_ACTIVE_SESSION_BY_USER = """
        SELECT id, session_id, game_type, user_id, draw_id, combinations, cell_rewards, status, created_date, rewards
        FROM "bonus-games".visualization_user_games
        WHERE game_type = :gameType AND user_id = :userId AND status != 'SUCCESS'
        ORDER BY id DESC
        LIMIT 1
        """;

  public static final String UPDATE_REWARDS = """
        UPDATE "bonus-games".visualization_user_games
        SET rewards = CAST(:rewards AS jsonb)
        WHERE session_id = CAST(:sessionId AS uuid)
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

  public static final String FIND_BY_SESSION_AND_ACTIVE_STATUS = """
    select id, session_id, game_type, user_id, draw_id, combinations, cell_rewards, status, created_date, rewards
    from "bonus-games".visualization_user_games
    where session_id = :sessionId::uuid and user_id = :userId and status IN ('START', 'IN_PROGRESS')
    """;

  public static final String UPDATE_CELL_REWARDS = """
    UPDATE "bonus-games".visualization_user_games
    SET cell_rewards = CAST(:cellRewards AS jsonb)
    WHERE session_id = CAST(:sessionId AS uuid)
    """;
}
