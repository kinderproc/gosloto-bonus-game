package org.orglot.bonus.games.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BonusGameTransferStatus {
    private PurchaseStatus status;
    private String error;

    public BonusGameTransferStatus(PurchaseStatus status) {
        this.status = status;
    }

    public static BonusGameTransferStatus empty() {
        return BonusGameTransferStatus.builder().build();
    }

}
