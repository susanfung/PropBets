package com.example.application.data;

import java.util.Optional;
import java.util.Set;

public record PropBetsSummary(String betType,
                              String betValue,
                              Set<String> betters,
                              String question,
                              Optional<Boolean> isWinner,
                              Boolean isLocked) {
}
