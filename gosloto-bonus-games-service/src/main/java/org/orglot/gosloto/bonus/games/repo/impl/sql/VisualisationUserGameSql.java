package org.orglot.gosloto.bonus.games.repo.impl.sql;

import lombok.experimental.UtilityClass;

@UtilityClass
public class VisualisationUserGameSql {

  public static final String FIND_BY_USER = """
        SELECT id, session_id, game_type, user_id, draw_id, combinations, cell_rewards, status, created_date
        FROM "bonus-games".visualization_user_games
        WHERE game_type = :gameType AND user_id = :userId AND status != 'SUCCESS'
        ORDER BY id DESC
        LIMIT 1
        """;

  public static final String EXISTS_BY_USER_AND_DRAW = """
        select exists(
            select 1 from "bonus-games".visualization_user_games
            where user_id = :userId AND draw_id = :drawId AND status != 'SUCCESS'
        ) AS exists_flag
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
    select id, session_id, game_type, user_id, draw_id, combinations, cell_rewards, status, created_date
    from "bonus-games".visualization_user_games
    where session_id = :sessionId::uuid and status IN ('START', 'IN_PROGRESS')
    """;

  public static final String MARK_CELL_REWARD_COLLECTED = """
    update "bonus-games".visualization_user_games
    SET cell_rewards = (
        SELECT jsonb_agg(
            CASE
                WHEN coupon->>'barCode' = :barCode THEN
                    jsonb_set(coupon, '{cells}',
                        (SELECT jsonb_agg(
                            CASE
                                WHEN (cell->>'number')::int = :number AND cell->>'is_collected' = 'false'
                                THEN jsonb_set(cell, '{is_collected}', 'true') ELSE cell
                            END
                        ) FROM jsonb_array_elements(coupon->'cells') AS cell)
                    )
                ELSE coupon
            END
        ) FROM jsonb_array_elements(cell_rewards) AS coupon
    )
    WHERE session_id = :sessionId::uuid
    """;

  public static final String ADD_CELL_REWARD = """
    update "bonus-games".visualization_user_games
    SET cell_rewards = (
        SELECT jsonb_agg(
            CASE
                WHEN coupon->>'barCode' = :barCode THEN
                    jsonb_set(coupon, '{cells}',
                        coupon->'cells' || CAST(:newCell AS jsonb)
                    )
                ELSE coupon
            END
        ) FROM jsonb_array_elements(cell_rewards) AS coupon
    )
    WHERE session_id = CAST(:sessionId AS uuid)
    """;
}
