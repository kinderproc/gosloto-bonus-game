package org.orglot.gosloto.bonus.games.client;

import io.grpc.ManagedChannel;
import lombok.extern.slf4j.Slf4j;
import org.orglot.gosloto.bonus.games.client.operations.main.BonusGameOperations;
import org.orglot.gosloto.bonus.games.client.operations.main.BonusGameOperationsImpl;
import org.orglot.gosloto.grpc.starter.client.GrpcClient;

import java.util.Objects;

@Slf4j
public class BonusGameClientImpl implements BonusGameClient {

    private BonusGameOperations bonusGameOperations;
    private GrpcClient grpcClient;

    public BonusGameClientImpl(GrpcClient grpcClient) {
        try {
            this.grpcClient = grpcClient;
            ManagedChannel grpcChannel = grpcClient.getChannel();
            this.bonusGameOperations = new BonusGameOperationsImpl(grpcChannel);
        } catch (Exception exception) {
            log.error("Error while eager bonus game grpc connection ", exception);
        }
    }

    @Override
    public BonusGameOperations bonusGameOperations() {
        if (Objects.isNull(this.bonusGameOperations)) {
            this.bonusGameOperations = new BonusGameOperationsImpl(grpcClient.getChannel());
        }
        return this.bonusGameOperations;
    }

}
