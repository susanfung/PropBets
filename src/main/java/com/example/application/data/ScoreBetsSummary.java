package com.example.application.data;

import java.util.Set;
import java.util.Optional;

public record ScoreBetsSummary(String betValue,
                               Set<String> betters,
                               Optional<Integer> count,
                               Boolean isLocked) {
}
