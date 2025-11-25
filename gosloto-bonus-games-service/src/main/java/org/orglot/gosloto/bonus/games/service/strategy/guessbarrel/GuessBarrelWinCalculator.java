package org.orglot.gosloto.bonus.games.service.strategy.guessbarrel;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
@Slf4j
public class GuessBarrelWinCalculator {

  public boolean isWin(String betType, Integer selection, Integer generatedNumber) {
    if (betType == null) {
      return false;
    }
    return switch (betType) {
      case "DIRECT" -> selection.equals(generatedNumber);
      case "EVEN" -> generatedNumber % 2 == 0;
      case "ODD" -> generatedNumber % 2 != 0;
      case "DOZEN" -> {
        int start = (selection - 1) * 10 + 1;
        int end = selection * 10;
        yield generatedNumber >= start && generatedNumber <= end;
      }
      default -> false;
    };
  }

  public int calculateWinAmount(Double multiplier, long baseAmount) {
    if (multiplier == null) {
      throw new IllegalArgumentException("Multiplier must not be null");
    }
    var value = BigDecimal.valueOf(multiplier);
    return value.multiply(BigDecimal.valueOf(baseAmount))
        .setScale(0, RoundingMode.HALF_UP)
        .intValue();
  }
}
