package org.orglot.gosloto.bonus.games.client;

import org.orglot.gosloto.bonus.games.client.operations.main.BonusGameOperations;
import org.orglot.gosloto.bonus.games.client.operations.scale.positions.ScalePositionOperations;

public interface BonusGameClient {
    BonusGameOperations bonusGameOperations();

    ScalePositionOperations scalePositionOperations();
}
