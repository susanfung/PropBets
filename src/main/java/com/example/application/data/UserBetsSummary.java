package com.example.application.data;

public record UserBetsSummary(String username,
                              Integer numberOfBetsMade,
                              Double amountOwing,
                              Integer numberOfBetsWon,
                              Double amountWon,
                              Double netAmount) {
}
