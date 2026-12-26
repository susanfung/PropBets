package com.example.application.data;

import com.example.application.jooq.tables.UserBets;
import com.example.application.security.User;
import com.example.application.supabase.SupabaseService;
import org.jooq.Condition;
import org.jooq.DSLContext;
import org.jooq.impl.DSL;
import org.json.JSONArray;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.example.application.jooq.Tables.PROPBETS;
import static com.example.application.jooq.Tables.PROPBETS_SUMMARY;
import static com.example.application.jooq.Tables.RESULTS;
import static com.example.application.jooq.Tables.SCOREBETS_SUMMARY;
import static com.example.application.jooq.Tables.USER_BETS;
import static com.example.application.jooq.Tables.USER_BETS_SUMMARY;
import static com.example.application.jooq.tables.UserProfile.USER_PROFILE;

@Service
public class DataService {
    public static final String TABLE_USER_BETS_SUMMARY = "user_bets_summary";
    public static final String TABLE_PROP_BETS_SUMMARY = "propbets_summary";
    public static final String TABLE_SCORE_BETS_SUMMARY = "scorebets_summary";
    public static final String TABLE_USER_BETS = "user_bets";
    public static final String TABLE_PROP_BETS = "propbets";
    public static final String TABLE_RESULTS = "results";
    public static final String TABLE_SCORE = "score";
    public static final String TABLE_SCOREBOARD_EVENTS_TRACKER = "scoreboard_events_tracker";

    private static final String USERNAME = "username";
    private static final String BET_TYPE = "bet_type";
    private static final String BET_VALUE = "bet_value";
    private static final String BETTERS = "betters";
    private static final String NUMBER_OF_BETS_MADE = "number_of_bets_made";
    private static final String AMOUNT_OWING = "amount_owing";
    private static final String NUMBER_OF_BETS_WON = "number_of_bets_won";
    private static final String AMOUNT_WON = "amount_won";
    private static final String NET_AMOUNT = "net_amount";
    private static final String QUESTION = "question";
    private static final String CHOICES = "choices";
    private static final String WINNING_BET_VALUE = "winning_bet_value";
    private static final String IS_WINNER = "is_winner";
    private static final String IS_LOCKED = "is_locked";
    private static final String COUNT = "count";
    private static final String SCORE_BET_TYPE = "Score";

    private static final String TOTAL_AMOUNT_OF_BETS = "total_amount_of_bets";
    private static final String NUMBER_OF_WINNING_EVENTS = "number_of_winning_events";
    private static final String TOTAL_AMOUNT_WON_PER_EVENT = "total_amount_won_per_event";
    private static final String NUMBER_OF_PROPBETS_WON = "number_of_propbets_won";
    private static final String AMOUNT_OF_PROPBETS_WON = "amount_of_propbets_won";
    private static final String NUMBER_OF_SCOREBOARD_BETS_WON = "number_of_scoreboard_bets_won";
    private static final String AMOUNT_OF_SCOREBOARD_BETS_WON = "amount_of_scoreboard_bets_won";
    private static final Double AMOUNT_PER_BET = 2.0;
    private static final String UNLOCKED_FILTER = "&or=(is_locked.eq.false,is_locked.is.null)";

    private final SupabaseService supabaseService;
    private final DSLContext dslContext;

    @Autowired
    public DataService(SupabaseService supabaseService, DSLContext dslContext) {
        this.supabaseService = supabaseService;
        this.dslContext = dslContext;
    }

    public List<UserBetsSummary> getUserBetsSummary() {
        return dslContext.select()
                         .from(USER_BETS_SUMMARY)
                         .fetch()
                         .stream()
                         .map(record -> new UserBetsSummary(
                                 record.get(USER_BETS_SUMMARY.USERNAME),
                                 record.get(USER_BETS_SUMMARY.NUMBER_OF_BETS_MADE),
                                 record.get(USER_BETS_SUMMARY.AMOUNT_OWING),
                                 record.get(USER_BETS_SUMMARY.NUMBER_OF_BETS_WON),
                                 record.get(USER_BETS_SUMMARY.AMOUNT_WON),
                                 record.get(USER_BETS_SUMMARY.NET_AMOUNT)
                         ))
                         .toList();
    }

    public List<PropBetsSummary> getPropBetsSummary(Boolean lockPropBets) {
        Condition condition = Boolean.TRUE.equals(lockPropBets)
                ? PROPBETS_SUMMARY.IS_LOCKED.eq(false)
                                            .or(PROPBETS_SUMMARY.IS_LOCKED.isNull())
                : DSL.trueCondition();

        return dslContext.select()
                         .from(PROPBETS_SUMMARY)
                         .where(condition)
                         .fetch()
                         .stream()
                         .map(record -> new PropBetsSummary(
                                 record.get(PROPBETS_SUMMARY.BET_TYPE),
                                 record.get(PROPBETS_SUMMARY.BET_VALUE),
                                 Optional.ofNullable(record.get(PROPBETS_SUMMARY.BETTERS))
                                         .map(Arrays::asList)
                                         .map(HashSet::new)
                                         .orElseGet(HashSet::new),
                                 record.get(PROPBETS_SUMMARY.QUESTION),
                                 Optional.ofNullable(record.get(PROPBETS_SUMMARY.IS_WINNER)),
                                 Optional.ofNullable(record.get(PROPBETS_SUMMARY.IS_LOCKED)).orElse(false)
                         ))
                         .toList();
    }

    public List<ScoreBetsSummary> getScoreBetsSummary(Boolean lockPropBets) {
        Condition condition = Boolean.TRUE.equals(lockPropBets)
                ? SCOREBETS_SUMMARY.IS_LOCKED.eq(false)
                                             .or(SCOREBETS_SUMMARY.IS_LOCKED.isNull())
                : DSL.trueCondition();

        return dslContext.select()
                         .from(SCOREBETS_SUMMARY)
                         .where(condition)
                         .fetch()
                         .stream()
                         .map(record -> new ScoreBetsSummary(
                                 record.get(SCOREBETS_SUMMARY.BET_VALUE),
                                 Optional.ofNullable(record.get(SCOREBETS_SUMMARY.BETTERS))
                                         .map(Arrays::asList)
                                         .map(HashSet::new)
                                         .orElseGet(HashSet::new),
                                 Optional.ofNullable(record.get(SCOREBETS_SUMMARY.COUNT)),
                                 Optional.ofNullable(record.get(SCOREBETS_SUMMARY.IS_LOCKED)).orElse(false)
                         ))
                         .toList();
    }

    public List<UserBet> getUserBets(Boolean lockPropBets) {
        Condition condition = Boolean.TRUE.equals(lockPropBets)
                ? USER_BETS.IS_LOCKED.eq(false)
                                     .or(USER_BETS.IS_LOCKED.isNull())
                : DSL.trueCondition();

        return dslContext.select()
                         .from(USER_BETS)
                         .where(condition)
                         .fetch()
                         .stream()
                         .map(record -> new UserBet(
                                 record.get(USER_BETS.USERNAME),
                                 record.get(USER_BETS.BET_TYPE),
                                 record.get(USER_BETS.BET_VALUE),
                                 Optional.ofNullable(record.get(USER_BETS.IS_LOCKED)).orElse(false)
                         ))
                         .toList();
    }

    public List<PropBet> getPropBets(Boolean lockPropBets) {
        Condition condition = Boolean.TRUE.equals(lockPropBets)
                ? PROPBETS.IS_LOCKED.eq(false)
                                    .or(PROPBETS.IS_LOCKED.isNull())
                : DSL.trueCondition();

        return dslContext.select()
                         .from(PROPBETS)
                         .where(condition)
                         .fetch()
                         .stream()
                         .map(record -> new PropBet(
                                 record.get(PROPBETS.BET_TYPE),
                                 record.get(PROPBETS.QUESTION),
                                 List.of(record.get(PROPBETS.CHOICES)),
                                 Optional.ofNullable(record.get(PROPBETS.IS_LOCKED))
                         ))
                         .toList();
    }

    public List<UserBet> findUserBetsByUsername(String username) {
        return dslContext.select()
                         .from(USER_BETS)
                         .where(USER_BETS.USERNAME.eq(username))
                         .fetch()
                         .stream()
                         .map(record -> new UserBet(
                                 record.get(USER_BETS.USERNAME),
                                 record.get(USER_BETS.BET_TYPE),
                                 record.get(USER_BETS.BET_VALUE),
                                 Optional.ofNullable(record.get(USER_BETS.IS_LOCKED)).orElse(false)
                         ))
                         .toList();
    }

    public List<Result> findResults() {
        return dslContext.select()
                         .from(RESULTS)
                         .fetch()
                         .stream()
                         .map(record -> new Result(
                                 record.get(RESULTS.BET_TYPE),
                                 record.get(RESULTS.WINNING_BET_VALUE)
                         ))
                         .toList();
    }

    public boolean isPropBetNameTaken(String name) {
        List<PropBet> propBetsList = dslContext.select()
                                           .from(PROPBETS)
                                           .where(PROPBETS.BET_TYPE.equalIgnoreCase(toCamelCase(name)))
                                           .fetch()
                                           .stream()
                                           .map(record -> new PropBet(
                                                   record.get(PROPBETS.BET_TYPE),
                                                   record.get(PROPBETS.QUESTION),
                                                   List.of(record.get(PROPBETS.CHOICES)),
                                                   Optional.ofNullable(record.get(PROPBETS.IS_LOCKED))
                                           ))
                                           .toList();

        return !propBetsList.isEmpty();
    }

    public void deletePreviousBets(String username) {
        try {
            String deleteUserBetsQuery = buildUnlockedUsernameQuery(username);
            supabaseService.delete(TABLE_USER_BETS, deleteUserBetsQuery);

            String bettersQuery = buildUnlockedBettersQuery(username);
            processPropBetsSummaryDeletion(username, bettersQuery);
            processScoreBetsSummaryDeletion(username, bettersQuery);
        } catch (Exception e) {
            throw new RuntimeException("Failed to delete previous bets in Supabase", e);
        }
    }

    private String buildUnlockedUsernameQuery(String username) {
        return "username=eq." + URLEncoder.encode(username, StandardCharsets.UTF_8) + UNLOCKED_FILTER;
    }

    private String buildUnlockedBettersQuery(String username) {
        String bettersJsonFilter = "[\"" + username + "\"]";
        return "betters.cs." + URLEncoder.encode(bettersJsonFilter, StandardCharsets.UTF_8) + UNLOCKED_FILTER;
    }

    private void removeUsernameFromBetters(String tableName, String updateQuery, JSONObject betSummary, String username) throws Exception {
        Set<String> betters = toStringSet(betSummary.optJSONArray(BETTERS));
        betters.remove(username);

        if (betters.isEmpty()) {
            supabaseService.delete(tableName, updateQuery);
        } else {
            JSONObject updateObj = new JSONObject();
            updateObj.put(BETTERS, new JSONArray(betters.stream().sorted().collect(Collectors.toList())));
            supabaseService.patch(tableName, updateQuery, updateObj.toString());
        }
    }

    private void processPropBetsSummaryDeletion(String username, String bettersQuery) throws Exception {
        JSONArray propBetsSummaries = new JSONArray(supabaseService.get(TABLE_PROP_BETS_SUMMARY, bettersQuery));

        for (int i = 0; i < propBetsSummaries.length(); i++) {
            JSONObject propBetSummary = propBetsSummaries.getJSONObject(i);
            String betType = propBetSummary.optString(BET_TYPE);
            String betValue = propBetSummary.optString(BET_VALUE);

            String updateQuery = "bet_type=eq." + URLEncoder.encode(betType, StandardCharsets.UTF_8) +
                               "&bet_value=eq." + URLEncoder.encode(betValue, StandardCharsets.UTF_8) +
                               UNLOCKED_FILTER;

            removeUsernameFromBetters(TABLE_PROP_BETS_SUMMARY, updateQuery, propBetSummary, username);
        }
    }

    private void processScoreBetsSummaryDeletion(String username, String bettersQuery) throws Exception {
        JSONArray scoreBetsSummaries = new JSONArray(supabaseService.get(TABLE_SCORE_BETS_SUMMARY, bettersQuery));

        for (int i = 0; i < scoreBetsSummaries.length(); i++) {
            JSONObject scoreBetSummary = scoreBetsSummaries.getJSONObject(i);
            String betValue = scoreBetSummary.optString(BET_VALUE);

            String updateQuery = "bet_value=eq." + URLEncoder.encode(betValue, StandardCharsets.UTF_8) + UNLOCKED_FILTER;

            removeUsernameFromBetters(TABLE_SCORE_BETS_SUMMARY, updateQuery, scoreBetSummary, username);
        }
    }

    public void addUserBet(UserBet userBet) {
        try {
            JSONObject obj = new JSONObject();
            obj.put(USERNAME, userBet.username());
            obj.put(BET_TYPE, userBet.betType());
            obj.put(BET_VALUE, userBet.betValue());

            supabaseService.post(TABLE_USER_BETS, obj.toString());
        } catch (Exception e) {
            throw new RuntimeException("Failed to add user bet to Supabase", e);
        }
    }

    public void createNewPropBet(String name, String question, String choices) {
        try {
            List<String> choicesList = Stream.of(choices.split(","))
                                             .map(String::trim)
                                             .map(this::toCamelCase)
                                             .toList();

            JSONObject obj = new JSONObject();
            obj.put(BET_TYPE, toCamelCase(name));
            String string = question.substring(0, 1).toUpperCase() + question.substring(1);

            obj.put(QUESTION, string.endsWith("?") ? string : string + "?");
            obj.put(CHOICES, new JSONArray(choicesList));

            supabaseService.post(TABLE_PROP_BETS, obj.toString());
        } catch (Exception e) {
            throw new RuntimeException("Failed to create new prop bet in Supabase", e);
        }
    }

    public void updatePropBetsSummary(String betType, String betValue, String username) {
        try {
            String query = "bet_type=eq." + URLEncoder.encode(betType, StandardCharsets.UTF_8) +
                          "&bet_value=eq." + URLEncoder.encode(betValue, StandardCharsets.UTF_8);
            JSONArray arr = new JSONArray(supabaseService.get(TABLE_PROP_BETS_SUMMARY, query));

            if (arr.length() > 0) {
                JSONObject existingRecord = arr.getJSONObject(0);
                Set<String> betters = toStringSet(existingRecord.optJSONArray(BETTERS));
                betters.add(username);

                JSONObject updateObj = new JSONObject();
                updateObj.put(BETTERS, new JSONArray(betters.stream().sorted().collect(Collectors.toList())));

                supabaseService.patch(TABLE_PROP_BETS_SUMMARY, query, updateObj.toString());
            } else {
                JSONObject newRecord = new JSONObject();
                newRecord.put(BET_TYPE, betType);
                newRecord.put(BET_VALUE, betValue);
                newRecord.put(BETTERS, new JSONArray(List.of(username)));

                String propBetQuery = "bet_type=eq." + URLEncoder.encode(betType, StandardCharsets.UTF_8);
                String propBetResponse = supabaseService.get(TABLE_PROP_BETS, propBetQuery);
                JSONArray propBetArr = new JSONArray(propBetResponse);

                if (propBetArr.length() > 0) {
                    JSONObject propBet = propBetArr.getJSONObject(0);
                    String question = propBet.optString(QUESTION);

                    if (!question.isEmpty()) {
                        newRecord.put(QUESTION, question);
                    }
                }

                supabaseService.post(TABLE_PROP_BETS_SUMMARY, newRecord.toString());
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to update prop bets summary in Supabase", e);
        }
    }

    public void updateScoreBetsSummary(String betValue, String username) {
        try {
            String query = "bet_value=eq." + URLEncoder.encode(betValue, StandardCharsets.UTF_8);
            JSONArray arr = new JSONArray(supabaseService.get(TABLE_SCORE_BETS_SUMMARY, query));

            if (arr.length() > 0) {
                JSONObject existingRecord = arr.getJSONObject(0);
                Set<String> betters = toStringSet(existingRecord.optJSONArray(BETTERS));
                betters.add(username);

                JSONObject updateObj = new JSONObject();
                updateObj.put(BETTERS, new JSONArray(betters.stream().sorted().collect(Collectors.toList())));

                supabaseService.patch(TABLE_SCORE_BETS_SUMMARY, query, updateObj.toString());
            } else {
                JSONObject newRecord = new JSONObject();
                newRecord.put(BET_VALUE, betValue);
                newRecord.put(BETTERS, new JSONArray(List.of(username)));

                supabaseService.post(TABLE_SCORE_BETS_SUMMARY, newRecord.toString());
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to update score bets summary in Supabase", e);
        }
    }

    public void updateUserBetsSummary(String username, Integer amountPerBet) {
        try {
            String query = "username=eq." + URLEncoder.encode(username, StandardCharsets.UTF_8);
            JSONArray arr = new JSONArray(supabaseService.get(TABLE_USER_BETS_SUMMARY, query));

            List<UserBet> userBetsList = findUserBetsByUsername(username);
            Integer numberOfBetsMade = userBetsList.size();
            Double amountOwing = Double.valueOf(numberOfBetsMade * amountPerBet);

            if (arr.length() > 0) {
                JSONObject existingUser = arr.getJSONObject(0);
                Double amountWon = existingUser.optDouble(AMOUNT_WON, 0.0);

                JSONObject updateObj = new JSONObject();
                updateObj.put(NUMBER_OF_BETS_MADE, numberOfBetsMade);
                updateObj.put(AMOUNT_OWING, amountOwing);
                updateObj.put(NET_AMOUNT, amountWon - amountOwing);

                supabaseService.patch(TABLE_USER_BETS_SUMMARY, query, updateObj.toString());
            } else {
                JSONObject newUser = new JSONObject();
                newUser.put(USERNAME, username);
                newUser.put(NUMBER_OF_BETS_MADE, numberOfBetsMade);
                newUser.put(AMOUNT_OWING, amountOwing);
                newUser.put(NUMBER_OF_BETS_WON, 0);
                newUser.put(AMOUNT_WON, 0.0);
                newUser.put(NET_AMOUNT, -amountOwing);

                supabaseService.post(TABLE_USER_BETS_SUMMARY, newUser.toString());
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to update user bets summary in Supabase", e);
        }
    }

    public void saveScoreBets(String username, List<String> bets) {
        bets.forEach(betValue -> {
            UserBet bet = new UserBet(username, SCORE_BET_TYPE, betValue, false);

            addUserBet(bet);
            updateScoreBetsSummary(betValue, username);
        });
    }

    public void savePropBets(String username, java.util.Map<String, String> bets) {
        bets.forEach((betType, betValue) -> {
            UserBet bet = new UserBet(username, betType, betValue, false);

            addUserBet(bet);
            updatePropBetsSummary(betType, betValue, username);
        });
    }

    public void saveResult(String betType, String winningBetValue) {
        try {
            JSONObject resultObj = new JSONObject();
            resultObj.put(BET_TYPE, betType);
            resultObj.put(WINNING_BET_VALUE, winningBetValue);
            supabaseService.post(TABLE_RESULTS, resultObj.toString());

            String propBetQuery = "bet_type=eq." + URLEncoder.encode(betType, StandardCharsets.UTF_8);
            JSONArray propBetsResponse = new JSONArray(supabaseService.get(TABLE_PROP_BETS, propBetQuery));

            List<String> winningBetters = new ArrayList<>();
            List<String> losingBetters = new ArrayList<>();

            if (propBetsResponse.length() > 0) {
                JSONObject foundPropBet = propBetsResponse.getJSONObject(0);

                updatePropBetsSummaryWithResults(betType, winningBetValue, foundPropBet, winningBetters, losingBetters);
            }

            BigDecimal totalBetters = BigDecimal.valueOf(winningBetters.size() + losingBetters.size());

            if (winningBetters.size() > 0) {
                Double amountWonPerBetter = totalBetters.multiply(BigDecimal.valueOf(AMOUNT_PER_BET))
                                                        .divide(BigDecimal.valueOf(winningBetters.size()), 2, RoundingMode.HALF_UP)
                                                        .doubleValue();

                updateUserBetsSummaryForAllWinningBetters(winningBetters, amountWonPerBetter);
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to save result to Supabase", e);
        }
    }

    private void updatePropBetsSummaryWithResults(String betType,
                                                  String winningBetValue,
                                                  JSONObject foundPropBet,
                                                  List<String> winningBetters,
                                                  List<String> losingBetters) {
        try {
            List<String> betValues = toStringList(foundPropBet.optJSONArray(CHOICES));

            betValues.forEach(betValue -> {
                try {
                    String summaryQuery = "bet_type=eq." + URLEncoder.encode(betType, StandardCharsets.UTF_8) +
                            "&bet_value=eq." + URLEncoder.encode(betValue, StandardCharsets.UTF_8);
                    String summaryResponse = supabaseService.get(TABLE_PROP_BETS_SUMMARY, summaryQuery);

                    if (summaryResponse != null) {
                        JSONArray summaryArray = new JSONArray(summaryResponse);

                        if (summaryArray.length() > 0) {
                            JSONObject foundPropBetsSummary = summaryArray.getJSONObject(0);
                            Set<String> betters = toStringSet(foundPropBetsSummary.optJSONArray(BETTERS));

                            JSONObject updateObj = new JSONObject();

                            if (betValue.equals(winningBetValue)) {
                                winningBetters.addAll(betters);
                                updateObj.put(IS_WINNER, true);
                            } else {
                                losingBetters.addAll(betters);
                                updateObj.put(IS_WINNER, false);
                            }

                            supabaseService.patch(TABLE_PROP_BETS_SUMMARY, summaryQuery, updateObj.toString());
                        }
                    }
                } catch (Exception e) {
                    throw new RuntimeException("Failed to process bet value: " + betValue, e);
                }
            });
        } catch (Exception e) {
            throw new RuntimeException("Failed to update prop bets summary with results", e);
        }
    }

    private void updateUserBetsSummaryForAllWinningBetters(List<String> winningBetters, Double amountWonPerBetter) {
        try {
            for (String username : winningBetters) {
                String userSummaryQuery = "username=eq." + URLEncoder.encode(username, StandardCharsets.UTF_8);
                JSONArray userSummaryArray = new JSONArray(supabaseService.get(TABLE_USER_BETS_SUMMARY, userSummaryQuery));

                if (userSummaryArray.length() > 0) {
                    JSONObject foundUserBetSummary = userSummaryArray.getJSONObject(0);

                    Double amountOwing = foundUserBetSummary.optDouble(AMOUNT_OWING, 0.0);
                    Integer numberOfScoreBoardBetsWon = foundUserBetSummary.optInt(NUMBER_OF_SCOREBOARD_BETS_WON, 0);
                    Double amountOfScoreBoardBetsWon = foundUserBetSummary.optDouble(AMOUNT_OF_SCOREBOARD_BETS_WON, 0.0);
                    Integer numberOfPropBetsWon = foundUserBetSummary.optInt(NUMBER_OF_PROPBETS_WON, 0) + 1;
                    Double amountOfPropBetsWon = BigDecimal.valueOf(foundUserBetSummary.optDouble(AMOUNT_OF_PROPBETS_WON, 0.0) + amountWonPerBetter)
                                                           .setScale(2, RoundingMode.HALF_UP)
                                                           .doubleValue();
                    Integer numberOfBetsWon = numberOfScoreBoardBetsWon + numberOfPropBetsWon;
                    Double amountWon = BigDecimal.valueOf(amountOfScoreBoardBetsWon + amountOfPropBetsWon)
                                                 .setScale(2, RoundingMode.HALF_UP)
                                                 .doubleValue();
                    Double netAmount = BigDecimal.valueOf(amountWon - amountOwing).setScale(2, RoundingMode.HALF_UP).doubleValue();

                    JSONObject updateObj = new JSONObject();
                    updateObj.put(NUMBER_OF_PROPBETS_WON, numberOfPropBetsWon);
                    updateObj.put(AMOUNT_OF_PROPBETS_WON, amountOfPropBetsWon);
                    updateObj.put(NUMBER_OF_BETS_WON, numberOfBetsWon);
                    updateObj.put(AMOUNT_WON, amountWon);
                    updateObj.put(NET_AMOUNT, netAmount);

                    supabaseService.patch(TABLE_USER_BETS_SUMMARY, userSummaryQuery, updateObj.toString());
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to update user bets summary for winning betters", e);
        }
    }

    public void saveScore(String team1Name, String team1Score, String team2Name, String team2Score) {
        saveResultsToTable(team1Name, team1Score, team2Name, team2Score);

        String betValue = team1Score.substring(team1Score.length() - 1) + "," + team2Score.substring(team2Score.length() - 1);

        ScoreBetsSummary foundPropBetsSummary = getScoreBoardBetsSummaryByBetValue(betValue);

        if (foundPropBetsSummary != null) {
            JSONObject scoreBoardEventsTracker = getScoreBoardEventsTracker();
            Double totalAmountWonPerEvent = 0.0;

            if (scoreBoardEventsTracker != null) {
                totalAmountWonPerEvent = updateScoreBoardEventsTracker(scoreBoardEventsTracker);
            }

            updateScoreInScoreBetsSummary(betValue);

            java.util.Map<String, Integer> winningBettersCountMap = new java.util.HashMap<>();
            java.util.Map<String, Double> winningBettersTotalMap = new java.util.HashMap<>();

            findAllWinningScoreEvents(winningBettersCountMap, winningBettersTotalMap, totalAmountWonPerEvent);

            updateScoreBoardBetsInUserBetsSummary(winningBettersCountMap, winningBettersTotalMap);
        }
    }

    private void saveResultsToTable(String team1Name, String team1Score, String team2Name, String team2Score) {
        try {
            JSONObject scoreDocument = new JSONObject();
            scoreDocument.put(team1Name, team1Score);
            scoreDocument.put(team2Name, team2Score);

            supabaseService.post(TABLE_SCORE, scoreDocument.toString());
        } catch (Exception e) {
            throw new RuntimeException("Failed to save results to Supabase", e);
        }
    }

    private ScoreBetsSummary getScoreBoardBetsSummaryByBetValue(String betValue) {
        try {
            String query = "bet_value=eq." + URLEncoder.encode(betValue, StandardCharsets.UTF_8);
            String response = supabaseService.get(TABLE_SCORE_BETS_SUMMARY, query);
            JSONArray arr = new JSONArray(response);

            if (arr.length() > 0) {
                JSONObject obj = arr.getJSONObject(0);
                Set<String> betters = toStringSet(obj.optJSONArray(BETTERS));
                Optional<Integer> count = obj.has(COUNT) ? Optional.of(obj.optInt(COUNT)) : Optional.empty();
                Boolean isLocked = obj.optBoolean(IS_LOCKED, false);
                return new ScoreBetsSummary(betValue, betters, count, isLocked);
            }
            return null;
        } catch (Exception e) {
            throw new RuntimeException("Failed to get scoreboard bets summary by bet value from Supabase", e);
        }
    }

    private JSONObject getScoreBoardEventsTracker() {
        try {
            String response = supabaseService.get(TABLE_SCOREBOARD_EVENTS_TRACKER, "");
            JSONArray arr = new JSONArray(response);

            if (arr.length() > 0) {
                return arr.getJSONObject(0);
            }

            return null;
        } catch (Exception e) {
            throw new RuntimeException("Failed to get scoreboard events tracker from Supabase", e);
        }
    }

    public boolean getScoreBoardLockStatus() {
        JSONObject tracker = getScoreBoardEventsTracker();

        if (tracker == null) {
            return false;
        }

        return tracker.optBoolean(IS_LOCKED, false);
    }

    private Double updateScoreBoardEventsTracker(JSONObject scoreBoardEventsTracker) {
        try {
            Integer id = scoreBoardEventsTracker.getInt("id");
            Double totalAmountOfBets = scoreBoardEventsTracker.getDouble(TOTAL_AMOUNT_OF_BETS);
            Integer numberOfWinningEvents = scoreBoardEventsTracker.getInt(NUMBER_OF_WINNING_EVENTS);

            numberOfWinningEvents += 1;

            Double totalAmountWonPerEvent = BigDecimal.valueOf(totalAmountOfBets / numberOfWinningEvents)
                                                  .setScale(2, RoundingMode.HALF_UP)
                                                  .doubleValue();

            JSONObject updateObj = new JSONObject();
            updateObj.put(NUMBER_OF_WINNING_EVENTS, numberOfWinningEvents);
            updateObj.put(TOTAL_AMOUNT_WON_PER_EVENT, totalAmountWonPerEvent);

            String query = "id=eq." + id;
            supabaseService.patch(TABLE_SCOREBOARD_EVENTS_TRACKER, query, updateObj.toString());

            return totalAmountWonPerEvent;
        } catch (Exception e) {
            throw new RuntimeException("Failed to update scoreboard events tracker in Supabase", e);
        }
    }

    private void findAllWinningScoreEvents(Map<String, Integer> winningBettersCountMap,
                                           Map<String, Double> winningBettersTotalMap,
                                           Double totalAmountWonPerEvent) {
        try {
            String query = "count=not.is.null&count=neq.0";
            String response = supabaseService.get(TABLE_SCORE_BETS_SUMMARY, query);
            JSONArray arr = new JSONArray(response);

            for (int i = 0; i < arr.length(); i++) {
                JSONObject document = arr.getJSONObject(i);

                Set<String> winningBetters = toStringSet(document.optJSONArray(BETTERS));
                Integer count = document.optInt(COUNT, 0);

                Double amountWonPerBetter = BigDecimal.valueOf((count * totalAmountWonPerEvent) / winningBetters.size())
                                                      .setScale(2, RoundingMode.HALF_UP)
                                                      .doubleValue();

                winningBetters.forEach(username -> {
                    winningBettersCountMap.put(username, winningBettersCountMap.getOrDefault(username, 0) + count);
                    winningBettersTotalMap.put(username, winningBettersTotalMap.getOrDefault(username, 0.0) + amountWonPerBetter);
                });
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to find all winning score events in Supabase", e);
        }
    }

    private void updateScoreInScoreBetsSummary(String betValue) {
        try {
            String query = "bet_value=eq." + URLEncoder.encode(betValue, StandardCharsets.UTF_8);
            String response = supabaseService.get(TABLE_SCORE_BETS_SUMMARY, query);
            JSONArray arr = new JSONArray(response);

            if (arr.length() > 0) {
                JSONObject foundPropBetsSummary = arr.getJSONObject(0);
                Integer count = foundPropBetsSummary.optInt(COUNT, 0);

                JSONObject updateObj = new JSONObject();
                updateObj.put(COUNT, count + 1);

                supabaseService.patch(TABLE_SCORE_BETS_SUMMARY, query, updateObj.toString());
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to update score in prop bets summary in Supabase", e);
        }
    }

    private void updateScoreBoardBetsInUserBetsSummary(java.util.Map<String, Integer> winningBettersCountMap,
                                                       java.util.Map<String, Double> winningBettersTotalMap) {
        try {
            winningBettersCountMap.forEach((username, numberOfScoreBoardBetsWon) -> {
                try {
                    String query = "username=eq." + URLEncoder.encode(username, StandardCharsets.UTF_8);
                    String response = supabaseService.get(TABLE_USER_BETS_SUMMARY, query);
                    JSONArray arr = new JSONArray(response);

                    if (arr.length() > 0) {
                        JSONObject foundUserBetSummary = arr.getJSONObject(0);

                        Double amountOwing = foundUserBetSummary.getDouble(AMOUNT_OWING);
                        Integer numberOfPropBetsWon = foundUserBetSummary.optInt(NUMBER_OF_PROPBETS_WON, 0);
                        Double amountOfPropBetsWon = foundUserBetSummary.optDouble(AMOUNT_OF_PROPBETS_WON, 0.0);

                        Double amountOfScoreBoardBetsWon = winningBettersTotalMap.get(username);
                        Integer numberOfBetsWon = numberOfPropBetsWon + numberOfScoreBoardBetsWon;
                        Double amountWon = BigDecimal.valueOf(amountOfPropBetsWon + amountOfScoreBoardBetsWon)
                                                     .setScale(2, RoundingMode.HALF_UP)
                                                     .doubleValue();
                        Double netAmount = BigDecimal.valueOf(amountWon - amountOwing).setScale(2, RoundingMode.HALF_UP).doubleValue();

                        JSONObject updateObj = new JSONObject();
                        updateObj.put(NUMBER_OF_SCOREBOARD_BETS_WON, numberOfScoreBoardBetsWon);
                        updateObj.put(AMOUNT_OF_SCOREBOARD_BETS_WON, amountOfScoreBoardBetsWon);
                        updateObj.put(NUMBER_OF_BETS_WON, numberOfBetsWon);
                        updateObj.put(AMOUNT_WON, amountWon);
                        updateObj.put(NET_AMOUNT, netAmount);

                        supabaseService.patch(TABLE_USER_BETS_SUMMARY, query, updateObj.toString());
                    }
                } catch (Exception e) {
                    throw new RuntimeException("Failed to update scoreboard bets in user bets summary for user: " + username, e);
                }
            });
        } catch (Exception e) {
            throw new RuntimeException("Failed to update scoreboard bets in user bets summary in Supabase", e);
        }
    }

    public void lockPropBets() {
        try {
            List<PropBet> propBets = getPropBets(true);
            List<PropBetsSummary> propBetsSummary = getPropBetsSummary(true);
            List<ScoreBetsSummary> scoreBetsSummary = getScoreBetsSummary(true);
            List<UserBet> userBets = getUserBets(true);

            JSONObject updateObj = new JSONObject();
            updateObj.put(IS_LOCKED, true);

            propBets.forEach(propBet -> {
                try {
                    String query = "bet_type=eq." + URLEncoder.encode(propBet.betType(), StandardCharsets.UTF_8);
                    supabaseService.patch(TABLE_PROP_BETS, query, updateObj.toString());
                } catch (Exception e) {
                    throw new RuntimeException("Failed to lock prop bet: " + propBet.betType(), e);
                }
            });

            propBetsSummary.forEach(summary -> {
                try {
                    String query = "bet_type=eq." + URLEncoder.encode(summary.betType(), StandardCharsets.UTF_8) +
                            "&bet_value=eq." + URLEncoder.encode(summary.betValue(), StandardCharsets.UTF_8);
                    supabaseService.patch(TABLE_PROP_BETS_SUMMARY, query, updateObj.toString());
                } catch (Exception e) {
                    throw new RuntimeException("Failed to lock prop bet summary: " + summary.betType() + " - " + summary.betValue(), e);
                }
            });

            scoreBetsSummary.forEach(summary -> {
                try {
                    String query = "bet_value=eq." + URLEncoder.encode(summary.betValue(), StandardCharsets.UTF_8);
                    supabaseService.patch(TABLE_SCORE_BETS_SUMMARY, query, updateObj.toString());
                } catch (Exception e) {
                    throw new RuntimeException("Failed to lock score bet summary: " + summary.betValue(), e);
                }
            });

            userBets.forEach(userBet -> {
                try {
                    String query = "username=eq." + URLEncoder.encode(userBet.username(), StandardCharsets.UTF_8) +
                            "&bet_type=eq." + URLEncoder.encode(userBet.betType(), StandardCharsets.UTF_8) +
                            "&bet_value=eq." + URLEncoder.encode(userBet.betValue(), StandardCharsets.UTF_8);
                    supabaseService.patch(TABLE_USER_BETS, query, updateObj.toString());
                } catch (Exception e) {
                    throw new RuntimeException("Failed to lock user bet: " + userBet.username() + " - " + userBet.betType() + " - " + userBet.betValue(), e);
                }
            });

            try {
                handleScoreboardEventsTracker(userBets);
            } catch (Exception e) {
                System.err.println("Failed to handle scoreboard events tracker: " + e.getMessage());
            }

        } catch (Exception e) {
            throw new RuntimeException("Failed to lock prop bets in Supabase", e);
        }
    }

    private void handleScoreboardEventsTracker(List<UserBet> userBets) {
        try {
            long scoreBetCount = userBets.stream()
                    .filter(bet -> SCORE_BET_TYPE.equals(bet.betType()))
                    .count();

            Double totalAmountOfBets = scoreBetCount * AMOUNT_PER_BET;

            JSONObject existingTracker = getScoreBoardEventsTracker();

            if (existingTracker == null) {
                JSONObject newTracker = new JSONObject();
                newTracker.put(TOTAL_AMOUNT_OF_BETS, totalAmountOfBets);
                newTracker.put(NUMBER_OF_WINNING_EVENTS, 0);
                newTracker.put(TOTAL_AMOUNT_WON_PER_EVENT, 0.0);
                newTracker.put(IS_LOCKED, true);

                supabaseService.post(TABLE_SCOREBOARD_EVENTS_TRACKER, newTracker.toString());
            } else {
                boolean isLocked = existingTracker.optBoolean(IS_LOCKED, false);

                if (!isLocked) {
                    int id = existingTracker.getInt("id");
                    Integer numberOfWinningEvents = existingTracker.optInt(NUMBER_OF_WINNING_EVENTS, 0);

                    Double totalAmountWonPerEvent = 0.0;
                    if (numberOfWinningEvents > 0) {
                        totalAmountWonPerEvent = BigDecimal.valueOf(totalAmountOfBets / numberOfWinningEvents)
                                .setScale(2, RoundingMode.HALF_UP)
                                .doubleValue();
                    }

                    JSONObject updateTrackerObj = new JSONObject();
                    updateTrackerObj.put(TOTAL_AMOUNT_OF_BETS, totalAmountOfBets);
                    updateTrackerObj.put(TOTAL_AMOUNT_WON_PER_EVENT, totalAmountWonPerEvent);
                    updateTrackerObj.put(IS_LOCKED, true);

                    String query = "id=eq." + id;
                    supabaseService.patch(TABLE_SCOREBOARD_EVENTS_TRACKER, query, updateTrackerObj.toString());
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to handle scoreboard events tracker in Supabase", e);
        }
    }

    private Set<String> toStringSet(JSONArray arr) {
        Set<String> set = new HashSet<>();

        if (arr != null) {
            for (int i = 0; i < arr.length(); i++) {
                set.add(arr.optString(i));
            }
        }

        return set;
    }

    private List<String> toStringList(JSONArray arr) {
        List<String> list = new ArrayList<>();

        if (arr != null) {
            for (int i = 0; i < arr.length(); i++) {
                list.add(arr.optString(i));
            }
        }

        return list;
    }

    private String toCamelCase(String input) {
        return Stream.of(input.split("\\s+")).filter(s -> !s.isEmpty()).map(s -> s.substring(0, 1).toUpperCase() + s.substring(1).toLowerCase()).collect(Collectors.joining(" ")).trim();
    }
}
