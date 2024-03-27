package org.orglot.gosloto.bonus.games.repo.impl.sql;

public final class UserSessionRepositorySql {
    public static final String createUserSession = """
            insert into users_sessions 
            (uuid, user_id, game_type, session_state, puzzle_item_id, scale_position_id, bet, invoice_id, sap_transaction_id,
             create_date, update_date) 
            values 
            (:uuid, :user_id, :game_type, :session_state, :puzzle_item_id, :scale_position_id, CAST(:bet AS JSONB), :invoice_id,
             :sap_transaction_id, now(), now())
            """;

    public static final String updateSessionState = """
            update users_sessions SET session_state = :session_state WHERE uuid = :uuid
            """;

    public static final String findByUserIdAndSessionStateAndGameType = """
            select * from users_sessions where game_type = :game_type and user_id = :user_id and session_state = :session_state 
            """;

    public static final String updateSessionTicket = """
            update users_sessions set ticket_id = :ticket_id where uuid = :uuid
            """;

    public static final String findById = "select * from users_sessions where uuid = :uuid";

    public static final String findByIdAndUserId = "select * from users_sessions where uuid = :uuid and user_id = :user_id";

    public static final String findByUserIdAndPuzzleItemId = """
            select * from users_sessions where user_id = :user_id and puzzle_item_id = :puzzle_item_id
            """;

    public static final String findByUserIdAndModeAndPrice = """
            select * from users_sessions where user_id = :user_id and price = :price and mode = :mode
            """;

    public static final String endUserSession = """
            update users_sessions set session_state = :session_state, prize = :prize where uuid = :uuid
            """;

}
