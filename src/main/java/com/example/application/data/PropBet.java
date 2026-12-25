package com.example.application.data;

import java.util.List;
import java.util.Optional;

public record PropBet(String betType, String question, List<String> choices, Optional<Boolean> isLocked) {
}
