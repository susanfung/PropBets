package com.example.application.data;

import com.example.application.jooq.tables.records.ScorebetsSummaryRecord;
import com.example.application.supabase.SupabaseService;
import org.jooq.Condition;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.jooq.SQLDialect;
import org.jooq.impl.DSL;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import static com.example.application.data.DataService.TABLE_PROP_BETS;
import static com.example.application.data.DataService.TABLE_PROP_BETS_SUMMARY;
import static com.example.application.data.DataService.TABLE_RESULTS;
import static com.example.application.data.DataService.TABLE_SCORE;
import static com.example.application.data.DataService.TABLE_SCOREBOARD_EVENTS_TRACKER;
import static com.example.application.data.DataService.TABLE_SCORE_BETS_SUMMARY;
import static com.example.application.data.DataService.TABLE_USER_BETS;
import static com.example.application.data.DataService.TABLE_USER_BETS_SUMMARY;
import static com.example.application.jooq.Tables.PROPBETS;
import static com.example.application.jooq.Tables.PROPBETS_SUMMARY;
import static com.example.application.jooq.Tables.RESULTS;
import static com.example.application.jooq.Tables.SCOREBETS_SUMMARY;
import static com.example.application.jooq.Tables.USER_BETS;
import static com.example.application.jooq.Tables.USER_BETS_SUMMARY;
import static org.approvaltests.Approvals.verify;
import static org.approvaltests.Approvals.verifyAll;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.never;

class DataServiceTest {
    @Mock
    private SupabaseService mockSupabaseService;

    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    private DSLContext mockDslContext;

    private DataService dataService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        dataService = new DataService(mockSupabaseService, mockDslContext);
    }

    @Test
    void getUserBetsSummary() {
        Record record = mock(Record.class);

        when(record.get(USER_BETS_SUMMARY.USERNAME))
                .thenReturn("john_doe");
        when(record.get(USER_BETS_SUMMARY.NUMBER_OF_BETS_MADE))
                .thenReturn(5);
        when(record.get(USER_BETS_SUMMARY.AMOUNT_OWING))
                .thenReturn(100.0);
        when(record.get(USER_BETS_SUMMARY.NUMBER_OF_BETS_WON))
                .thenReturn(3);
        when(record.get(USER_BETS_SUMMARY.AMOUNT_WON))
                .thenReturn(150.0);
        when(record.get(USER_BETS_SUMMARY.NET_AMOUNT))
                .thenReturn(50.0);

        when(mockDslContext.select()
                           .from(USER_BETS_SUMMARY)
                           .fetch()
                           .stream())
                .thenReturn(Stream.of(record));

        List<UserBetsSummary> result = dataService.getUserBetsSummary();

        verify(result);
    }

    @Test
    void getPropBetsSummary() {
        PropBetsSummary propBetsSummary1 = new PropBetsSummary(
                "Proposal",
                "Yes",
                Set.of("jane_doe", "john_doe"),
                "Will Kelce propose at the game?",
                Optional.of(true),
                true
        );

        PropBetsSummary propBetsSummary2 = new PropBetsSummary(
                "Proposal",
                "No",
                Set.of("jack_doe", "jill_doe"),
                "Will Kelce propose at the game?",
                Optional.of(false),
                false
        );

        PropBetsSummary propBetsSummary3 = new PropBetsSummary(
                "Coin Toss",
                "Chiefs",
                Set.of("jack_doe", "jill_doe"),
                "Who wins the coin toss?",
                Optional.of(true),
                true
        );

        PropBetsSummary propBetsSummary4 = new PropBetsSummary(
                "Coin Toss",
                "Eagles",
                Set.of("jack_doe", "jill_doe"),
                "Who wins the coin toss?",
                Optional.of(false),
                false
        );

        List<PropBetsSummary> expected = List.of(
                propBetsSummary1,
                propBetsSummary2,
                propBetsSummary3,
                propBetsSummary4
        );

        DSLContext dsl = DSL.using(SQLDialect.POSTGRES);
        var records = dsl.newResult(PROPBETS_SUMMARY);

        for (PropBetsSummary summary : expected) {
            var record = dsl.newRecord(PROPBETS_SUMMARY);

            record.set(PROPBETS_SUMMARY.BET_TYPE, summary.betType());
            record.set(PROPBETS_SUMMARY.BET_VALUE, summary.betValue());
            record.set(
                    PROPBETS_SUMMARY.BETTERS,
                    summary.betters().toArray(String[]::new)
            );
            record.set(PROPBETS_SUMMARY.QUESTION, summary.question());
            record.set(
                    PROPBETS_SUMMARY.IS_WINNER,
                    summary.isWinner().orElse(null)
            );
            record.set(PROPBETS_SUMMARY.IS_LOCKED, summary.isLocked());

            records.add(record);
        }

        var query = mockDslContext.select()
                                  .from(PROPBETS_SUMMARY)
                                  .where(DSL.trueCondition());

        doReturn(records)
                .when(query)
                .fetch();

        List<PropBetsSummary> result =
                dataService.getPropBetsSummary(false);

        verifyAll("Prop Bets Summary", result);
    }

    @Test
    void getScoreBetsSummary(){
        ScoreBetsSummary scoreBetsSummary1 = new ScoreBetsSummary(
                "0,1",
                Set.of("jane_doe", "john_doe"),
                Optional.of(1),
                true
        );
        ScoreBetsSummary scoreBetsSummary2 = new ScoreBetsSummary(
                "0,0",
                Set.of("jack_doe", "jill_doe"),
                Optional.empty(),
                true
        );

        List<ScoreBetsSummary> expected = List.of(
                scoreBetsSummary1,
                scoreBetsSummary2
        );

        DSLContext dsl = DSL.using(SQLDialect.POSTGRES);
        var records = dsl.newResult(SCOREBETS_SUMMARY);

        for (ScoreBetsSummary summary : expected) {
            var record = dsl.newRecord(SCOREBETS_SUMMARY);

            record.set(SCOREBETS_SUMMARY.BET_VALUE, summary.betValue());
            record.set(
                    SCOREBETS_SUMMARY.BETTERS,
                    summary.betters().toArray(String[]::new)
            );
            record.set(SCOREBETS_SUMMARY.COUNT, summary.count().orElse(null));
            record.set(SCOREBETS_SUMMARY.IS_LOCKED, summary.isLocked());

            records.add(record);
        }

        var query = mockDslContext.select()
                                  .from(SCOREBETS_SUMMARY)
                                  .where(DSL.trueCondition());

        doReturn(records)
                .when(query)
                .fetch();

        List<ScoreBetsSummary> result = dataService.getScoreBetsSummary(false);

        verifyAll("Score Bets Summary", result);
    }

    @Test
    void getUserBets() {
        UserBet userBet1 = new UserBet("john_doe", "Team 1 Score", "100", true);
        UserBet userBet2 = new UserBet("jane_doe", "Team 2 Score", "75", false);

        List<UserBet> expected = List.of(userBet1, userBet2);

        DSLContext dsl = DSL.using(SQLDialect.POSTGRES);
        var records = dsl.newResult(USER_BETS);

        for (UserBet bet : expected) {
            var record = dsl.newRecord(USER_BETS);

            record.set(USER_BETS.USERNAME, bet.username());
            record.set(USER_BETS.BET_TYPE, bet.betType());
            record.set(USER_BETS.BET_VALUE, bet.betValue());
            record.set(USER_BETS.IS_LOCKED, bet.isLocked());

            records.add(record);
        }

        var query = mockDslContext.select()
                                  .from(USER_BETS)
                                  .where(DSL.trueCondition());

        doReturn(records)
                .when(query)
                .fetch();

        List<UserBet> result = dataService.getUserBets(false);

        verifyAll("User Bets", result);
    }

    @Test
    void getPropBets() {
        PropBet propBet1 = new PropBet(
                "Super Bowl MVP",
                "Who will be the Super Bowl MVP?",
                List.of("Tom Brady", "Patrick Mahomes", "Aaron Rodgers", "Josh Allen"),
                Optional.of(true)
        );
        PropBet propBet2 = new PropBet(
                "Coin Toss",
                "Who wins the coin toss?",
                List.of("Chiefs", "Eagles"),
                Optional.empty()
        );

        List<PropBet> expected = List.of(propBet1, propBet2);

        DSLContext dsl = DSL.using(SQLDialect.POSTGRES);
        var records = dsl.newResult(PROPBETS);

        for (PropBet bet : expected) {
            var record = dsl.newRecord(PROPBETS);

            record.set(PROPBETS.BET_TYPE, bet.betType());
            record.set(PROPBETS.QUESTION, bet.question());
            record.set(PROPBETS.CHOICES, bet.choices().toArray(new String[0]));
            record.set(PROPBETS.IS_LOCKED, bet.isLocked().orElse(false));

            records.add(record);
        }

        var query = mockDslContext.select()
                                  .from(PROPBETS)
                                  .where(DSL.trueCondition());

        doReturn(records)
                .when(query)
                .fetch();


        List<PropBet> result = dataService.getPropBets(false);

        verifyAll("Prop Bets", result);
    }

    @Test
    void findUserBetsByUsername() {
        String username = "john_doe";
        UserBet userBet1 = new UserBet(username, "Team 1 Score", "100", true);
        UserBet userBet2 = new UserBet(username, "Team 2 Score", "50", true);

        List<UserBet> expectedUserBets = List.of(userBet1, userBet2);

        DSLContext dsl = DSL.using(SQLDialect.POSTGRES);
        var records = dsl.newResult(USER_BETS);

        for (UserBet bet : expectedUserBets) {
            var record = dsl.newRecord(USER_BETS);

            record.set(USER_BETS.USERNAME, bet.username());
            record.set(USER_BETS.BET_TYPE, bet.betType());
            record.set(USER_BETS.BET_VALUE, bet.betValue());
            record.set(USER_BETS.IS_LOCKED, bet.isLocked());

            records.add(record);
        }

        var query = mockDslContext.select()
                                  .from(USER_BETS)
                                  .where(USER_BETS.USERNAME.eq(username));

        doReturn(records)
                .when(query)
                .fetch();


        List<UserBet> result = dataService.findUserBetsByUsername(username);

        verifyAll("User Bets", result);
    }

    @Test
    void findResults() {
        Result result1 = new Result("Team 1 Score", "100");
        Result result2 = new Result("Coin toss", "Chiefs");

        List<Result> expectedResults = List.of(result1, result2);

        DSLContext dsl = DSL.using(SQLDialect.POSTGRES);
        var records = dsl.newResult(RESULTS);

        for (Result result : expectedResults) {
            var record = dsl.newRecord(RESULTS);

            record.set(RESULTS.BET_TYPE, result.betType());
            record.set(RESULTS.WINNING_BET_VALUE, result.winningBetValue());

            records.add(record);
        }

        var query = mockDslContext.select()
                                  .from(RESULTS);

        doReturn(records)
                .when(query)
                .fetch();

        List<Result> result = dataService.findResults();

        verifyAll("Results", result);
    }

    @Test
    void isPropBetNameTaken_whenPropBetNameDoesNotExist_returnFalse() {
        org.jooq.Result<Record> mockResult = Mockito.mock(org.jooq.Result.class);

        when(mockResult.stream()).thenReturn(Stream.empty());

        doReturn(mockResult)
                .when(mockDslContext.select()
                                    .from(PROPBETS)
                                    .where(Mockito.any(Condition.class)))
                .fetch();

        verify(String.valueOf(dataService.isPropBetNameTaken("Super Bowl MVP")));
    }

    @Test
    void isPropBetNameTaken_whenPropBetNameExists_returnTrue() {
        PropBet propBet = new PropBet(
                "Super Bowl MVP",
                "Who will be the Super Bowl MVP?",
                List.of("Tom Brady", "Patrick Mahomes", "Aaron Rodgers", "Josh Allen"),
                Optional.of(true)
        );

        List<PropBet> propBets = List.of(propBet);

        DSLContext dsl = DSL.using(SQLDialect.POSTGRES);
        var records = dsl.newResult(PROPBETS);

        for (PropBet bet : propBets) {
            var record = dsl.newRecord(PROPBETS);

            record.set(PROPBETS.BET_TYPE, bet.betType());
            record.set(PROPBETS.QUESTION, bet.question());
            record.set(PROPBETS.CHOICES, bet.choices().toArray(new String[0]));
            record.set(PROPBETS.IS_LOCKED, bet.isLocked().orElse(false));

            records.add(record);
        }

        var query = mockDslContext.select()
                                  .from(PROPBETS)
                                  .where(PROPBETS.BET_TYPE.eq("Super Bowl MVP"));

        doReturn(records)
                .when(query)
                .fetch();

        verify(String.valueOf(dataService.isPropBetNameTaken("Super Bowl MVP")));
    }

    @Test
    void deletePreviousBets() {
        String username = "john_doe";

        DSLContext dsl = DSL.using(SQLDialect.POSTGRES);

        var propRecords = dsl.newResult(PROPBETS_SUMMARY);
        var scoreRecords = dsl.newResult(SCOREBETS_SUMMARY);

        var deleteQuery = mockDslContext.deleteFrom(USER_BETS)
                                        .where(USER_BETS.USERNAME.eq(username))
                                        .and(USER_BETS.IS_LOCKED.eq(false)
                                                                .or(USER_BETS.IS_LOCKED.isNull()));

        var propQuery = mockDslContext.selectFrom(PROPBETS_SUMMARY)
                                      .where(PROPBETS_SUMMARY.IS_LOCKED.eq(false)
                                                                       .or(PROPBETS_SUMMARY.IS_LOCKED.isNull()))
                                      .and(DSL.condition(
                                              "{0} @> ARRAY[{1}]::text[]",
                                              PROPBETS_SUMMARY.BETTERS,
                                              DSL.val(username)
                                      ));

        var scoreQuery = mockDslContext.selectFrom(SCOREBETS_SUMMARY)
                                       .where(SCOREBETS_SUMMARY.IS_LOCKED.eq(false)
                                                                         .or(SCOREBETS_SUMMARY.IS_LOCKED.isNull()))
                                       .and(DSL.condition(
                                               "{0} @> ARRAY[{1}]::text[]",
                                               SCOREBETS_SUMMARY.BETTERS,
                                               DSL.val(username)
                                       ));

        doReturn(1)
                .when(deleteQuery)
                .execute();

        doReturn(propRecords)
                .when(propQuery)
                .fetch();

        doReturn(scoreRecords)
                .when(scoreQuery)
                .fetch();

        dataService.deletePreviousBets(mockDslContext, username);

        Mockito.verify(deleteQuery).execute();
        Mockito.verify(propQuery).fetch();
        Mockito.verify(scoreQuery).fetch();
    }

    @Test
    void deletePreviousBets_removesUserFromScoreBetsSummary() {
        String username = "john_doe";

        DSLContext dsl = DSL.using(SQLDialect.POSTGRES);

        var propRecords = dsl.newResult(PROPBETS_SUMMARY);
        var scoreRecords = dsl.newResult(SCOREBETS_SUMMARY);

        ScorebetsSummaryRecord scoreRecord = mock(ScorebetsSummaryRecord.class);

        doReturn(new String[]{"john_doe", "jane_doe"})
                .when(scoreRecord)
                .get(SCOREBETS_SUMMARY.BETTERS);

        scoreRecords.add(scoreRecord);

        var deleteQuery = mockDslContext.deleteFrom(USER_BETS)
                                        .where(USER_BETS.USERNAME.eq(username))
                                        .and(USER_BETS.IS_LOCKED.eq(false)
                                                                .or(USER_BETS.IS_LOCKED.isNull()));

        var propQuery = mockDslContext.selectFrom(PROPBETS_SUMMARY)
                                      .where(PROPBETS_SUMMARY.IS_LOCKED.eq(false)
                                                                       .or(PROPBETS_SUMMARY.IS_LOCKED.isNull()))
                                      .and(DSL.condition(
                                              "{0} @> ARRAY[{1}]::text[]",
                                              PROPBETS_SUMMARY.BETTERS,
                                              DSL.val(username)
                                      ));

        var scoreQuery = mockDslContext.selectFrom(SCOREBETS_SUMMARY)
                                       .where(SCOREBETS_SUMMARY.IS_LOCKED.eq(false)
                                                                         .or(SCOREBETS_SUMMARY.IS_LOCKED.isNull()))
                                       .and(DSL.condition(
                                               "{0} @> ARRAY[{1}]::text[]",
                                               SCOREBETS_SUMMARY.BETTERS,
                                               DSL.val(username)
                                       ));

        doReturn(1)
                .when(deleteQuery)
                .execute();
        doReturn(propRecords)
                .when(propQuery)
                .fetch();
        doReturn(scoreRecords)
                .when(scoreQuery)
                .fetch();

        dataService.deletePreviousBets(mockDslContext, username);

        Mockito.verify(deleteQuery).execute();
        Mockito.verify(propQuery).fetch();
        Mockito.verify(scoreQuery).fetch();

        Mockito.<ScorebetsSummaryRecord>verify(scoreRecord)
               .set(
                       Mockito.eq(SCOREBETS_SUMMARY.BETTERS),
                       Mockito.argThat(betters ->
                                               Arrays.equals(betters, new String[]{"jane_doe"})
                       )
               );

        Mockito.<ScorebetsSummaryRecord>verify(scoreRecord).update();
        Mockito.<ScorebetsSummaryRecord>verify(scoreRecord, Mockito.never()).delete();
    }

    @Test
    void deletePreviousBets_deletesScoreBetsSummaryWhenUserIsOnlyBetter() {
        String username = "john_doe";

        DSLContext dsl = DSL.using(SQLDialect.POSTGRES);

        var propRecords = dsl.newResult(PROPBETS_SUMMARY);
        var scoreRecords = dsl.newResult(SCOREBETS_SUMMARY);

        ScorebetsSummaryRecord scoreRecord = mock(ScorebetsSummaryRecord.class);

        doReturn(new String[]{username}).when(scoreRecord).get(SCOREBETS_SUMMARY.BETTERS);

        scoreRecords.add(scoreRecord);

        var deleteQuery = mockDslContext.deleteFrom(USER_BETS)
                                        .where(USER_BETS.USERNAME.eq(username))
                                        .and(USER_BETS.IS_LOCKED.eq(false).or(USER_BETS.IS_LOCKED.isNull()));

        var propQuery = mockDslContext.selectFrom(PROPBETS_SUMMARY)
                                      .where(PROPBETS_SUMMARY.IS_LOCKED.eq(false).or(PROPBETS_SUMMARY.IS_LOCKED.isNull()))
                                      .and(DSL.condition("{0} @> ARRAY[{1}]::text[]", PROPBETS_SUMMARY.BETTERS, DSL.val(username)));

        var scoreQuery = mockDslContext.selectFrom(SCOREBETS_SUMMARY)
                                       .where(SCOREBETS_SUMMARY.IS_LOCKED.eq(false).or(SCOREBETS_SUMMARY.IS_LOCKED.isNull()))
                                       .and(DSL.condition("{0} @> ARRAY[{1}]::text[]", SCOREBETS_SUMMARY.BETTERS, DSL.val(username)));

        doReturn(1).when(deleteQuery).execute();
        doReturn(propRecords).when(propQuery).fetch();
        doReturn(scoreRecords).when(scoreQuery).fetch();

        dataService.deletePreviousBets(mockDslContext, username);

        Mockito.verify(deleteQuery).execute();
        Mockito.verify(propQuery).fetch();
        Mockito.verify(scoreQuery).fetch();

        Mockito.verify(scoreRecord).delete();
        Mockito.verify(scoreRecord, never()).update();
    }

    @Test
    void addUserBet() throws Exception {
        UserBet userBet = new UserBet("john_doe", "Team 1 Score", "100", false);

        when(mockSupabaseService.post(Mockito.eq(TABLE_USER_BETS), Mockito.anyString())).thenReturn(null);

        dataService.addUserBet(userBet);

        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        Mockito.verify(mockSupabaseService, Mockito.times(1)).post(Mockito.eq(TABLE_USER_BETS), captor.capture());
    }

    @Test
    void createNewPropBet() throws Exception {
        when(mockSupabaseService.post(Mockito.eq(TABLE_PROP_BETS), Mockito.anyString())).thenReturn(null);

        dataService.createNewPropBet("Super Bowl MVP", "Who will be the Super Bowl MVP?",
                                     "Tom Brady, Patrick Mahomes, Aaron Rodgers, Josh Allen");

        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        Mockito.verify(mockSupabaseService, Mockito.times(1)).post(Mockito.eq(TABLE_PROP_BETS), captor.capture());
    }

    @Test
    void updatePropBetsSummary_whenRecordExists_updatesExistingBetters() throws Exception {
        String betType = "Coin Toss";
        String betValue = "Chiefs";
        String username = "new_user";

        String existingResponse = "[{\"bet_type\":\"Coin Toss\",\"bet_value\":\"Chiefs\",\"betters\":[\"existing_user\",\"another_user\"],\"is_locked\":true,\"question\":\"Who wins the coin toss?\"}]";

        when(mockSupabaseService.get(Mockito.eq(TABLE_PROP_BETS_SUMMARY), Mockito.anyString()))
               .thenReturn(existingResponse);
        when(mockSupabaseService.patch(Mockito.eq(TABLE_PROP_BETS_SUMMARY), Mockito.anyString(), Mockito.anyString()))
               .thenReturn(null);

        dataService.updatePropBetsSummary(betType, betValue, username);

        ArgumentCaptor<String> queryCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> bodyCaptor = ArgumentCaptor.forClass(String.class);

        Mockito.verify(mockSupabaseService, Mockito.times(1))
               .patch(Mockito.eq(TABLE_PROP_BETS_SUMMARY), queryCaptor.capture(), bodyCaptor.capture());

        verify("Query: " + queryCaptor.getValue() + "\nBody: " + bodyCaptor.getValue());
    }

    @Test
    void updatePropBetsSummary_whenNoRecordExists_createsNewRecord() throws Exception {
        String betType = "New Bet";
        String betValue = "Option A";
        String username = "test_user";

        String emptyResponse = "[]";
        String propBetResponse = "[{\"bet_type\":\"New Bet\",\"question\":\"What is the new bet about?\"}]";

        when(mockSupabaseService.get(Mockito.eq(TABLE_PROP_BETS_SUMMARY), Mockito.anyString()))
               .thenReturn(emptyResponse);
        when(mockSupabaseService.get(Mockito.eq(TABLE_PROP_BETS), Mockito.anyString()))
               .thenReturn(propBetResponse);
        when(mockSupabaseService.post(Mockito.eq(TABLE_PROP_BETS_SUMMARY), Mockito.anyString()))
               .thenReturn(null);

        dataService.updatePropBetsSummary(betType, betValue, username);

        ArgumentCaptor<String> bodyCaptor = ArgumentCaptor.forClass(String.class);
        Mockito.verify(mockSupabaseService, Mockito.times(1))
               .post(Mockito.eq(TABLE_PROP_BETS_SUMMARY), bodyCaptor.capture());

        verify("New record body: " + bodyCaptor.getValue());
    }

    @Test
    void updateScoreBetsSummary_whenRecordExists_updatesExistingBetters() throws Exception {
        String betValue = "1,2";
        String username = "new_user";

        String existingResponse = "[{\"bet_value\":\"1,2\",\"betters\":[\"existing_user\",\"another_user\"],\"is_locked\":true,\"count\":\"0\"}]";

        when(mockSupabaseService.get(Mockito.eq(TABLE_SCORE_BETS_SUMMARY), Mockito.anyString()))
               .thenReturn(existingResponse);
        when(mockSupabaseService.patch(Mockito.eq(TABLE_SCORE_BETS_SUMMARY), Mockito.anyString(), Mockito.anyString()))
               .thenReturn(null);

        dataService.updateScoreBetsSummary(betValue, username);

        ArgumentCaptor<String> queryCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> bodyCaptor = ArgumentCaptor.forClass(String.class);

        Mockito.verify(mockSupabaseService, Mockito.times(1))
               .patch(Mockito.eq(TABLE_SCORE_BETS_SUMMARY), queryCaptor.capture(), bodyCaptor.capture());

        verify("Query: " + queryCaptor.getValue() + "\nBody: " + bodyCaptor.getValue());
    }

    @Test
    void updateScoreBetsSummary_whenNoRecordExists_createsNewRecord() throws Exception {
        String betValue = "1,2";
        String username = "test_user";

        when(mockSupabaseService.get(Mockito.eq(TABLE_SCORE_BETS_SUMMARY), Mockito.anyString()))
               .thenReturn("[]");

        dataService.updateScoreBetsSummary(betValue, username);

        ArgumentCaptor<String> bodyCaptor = ArgumentCaptor.forClass(String.class);
        Mockito.verify(mockSupabaseService, Mockito.times(1))
               .post(Mockito.eq(TABLE_SCORE_BETS_SUMMARY), bodyCaptor.capture());

        verify("New record body: " + bodyCaptor.getValue());
    }

    @Test
    void updateUserBetsSummary_whenUserExists_updatesExistingUser() throws Exception {
        String username = "john_doe";
        Integer amountPerBet = 5;

        String existingUserResponse = "[{\"username\":\"john_doe\",\"number_of_bets_made\":3,\"amount_owing\":15.0,\"number_of_bets_won\":1,\"amount_won\":25.0,\"net_amount\":10.0}]";
        UserBet userBetsResponse1 = new UserBet(username, "Coin Toss", "Chiefs", true);
        UserBet userBetsResponse2 = new UserBet(username, "MVP", "Mahomes", true);

        List<UserBet> userBetsResponse = List.of(userBetsResponse1, userBetsResponse2);

        DSLContext dsl = DSL.using(SQLDialect.POSTGRES);
        var records = dsl.newResult(USER_BETS);

        for (UserBet userBet : userBetsResponse) {
            var record = dsl.newRecord(USER_BETS);

            record.set(USER_BETS.USERNAME, userBet.username());
            record.set(USER_BETS.BET_TYPE, userBet.betType());
            record.set(USER_BETS.BET_VALUE, userBet.betValue());
            record.set(USER_BETS.IS_LOCKED, userBet.isLocked());

            records.add(record);
        }

        var query = mockDslContext.select()
                              .from(USER_BETS)
                              .where(USER_BETS.USERNAME.eq(username));

        doReturn(records)
                .when(query)
                .fetch();

        when(mockSupabaseService.get(Mockito.eq(TABLE_USER_BETS_SUMMARY), Mockito.eq("username=eq.john_doe")))
               .thenReturn(existingUserResponse);
        when(mockSupabaseService.patch(Mockito.eq(TABLE_USER_BETS_SUMMARY), Mockito.anyString(), Mockito.anyString()))
               .thenReturn(null);

        dataService.updateUserBetsSummary(username, amountPerBet);

        ArgumentCaptor<String> queryCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> bodyCaptor = ArgumentCaptor.forClass(String.class);

        Mockito.verify(mockSupabaseService, Mockito.times(1))
               .patch(Mockito.eq(TABLE_USER_BETS_SUMMARY), queryCaptor.capture(), bodyCaptor.capture());

        verify("Existing User Update - Query: " + queryCaptor.getValue() + "\nBody: " + bodyCaptor.getValue());
    }

    @Test
    void updateUserBetsSummary_whenUserDoesNotExist_createsNewUser() throws Exception {
        String username = "new_user";
        Integer amountPerBet = 5;

        String emptyUserResponse = "[]";
        UserBet userBetsResponse1 = new UserBet(username, "Coin Toss", "Chiefs", true);
        UserBet userBetsResponse2 = new UserBet(username, "MVP", "Mahomes", true);
        UserBet userBetsResponse3 = new UserBet(username, "Score", "1,2", true);

        List<UserBet> userBetsResponseList = List.of(userBetsResponse1, userBetsResponse2, userBetsResponse3);

        DSLContext dsl = DSL.using(SQLDialect.POSTGRES);
        var records = dsl.newResult(USER_BETS);

        for (UserBet userBet : userBetsResponseList) {
            var record = dsl.newRecord(USER_BETS);

            record.set(USER_BETS.USERNAME, userBet.username());
            record.set(USER_BETS.BET_TYPE, userBet.betType());
            record.set(USER_BETS.BET_VALUE, userBet.betValue());
            record.set(USER_BETS.IS_LOCKED, userBet.isLocked());

            records.add(record);
        }

        var query = mockDslContext.select()
                              .from(USER_BETS)
                              .where(USER_BETS.USERNAME.eq(username));

        doReturn(records)
                .when(query)
                .fetch();

        when(mockSupabaseService.get(Mockito.eq(TABLE_USER_BETS_SUMMARY), Mockito.eq("username=eq.new_user")))
               .thenReturn(emptyUserResponse);
        when(mockSupabaseService.post(Mockito.eq(TABLE_USER_BETS_SUMMARY), Mockito.anyString()))
               .thenReturn(null);

        dataService.updateUserBetsSummary(username, amountPerBet);

        ArgumentCaptor<String> bodyCaptor = ArgumentCaptor.forClass(String.class);

        Mockito.verify(mockSupabaseService, Mockito.times(1))
               .post(Mockito.eq(TABLE_USER_BETS_SUMMARY), bodyCaptor.capture());

        verify("New User Creation - Body: " + bodyCaptor.getValue());
    }

    @Test
    void saveScoreBets_withEmptyBets_doesNotCallAnyMethods() throws Exception {
        String username = "john_doe";
        List<String> emptyBets = new ArrayList<>();

        dataService.saveScoreBets(username, emptyBets);

        Mockito.verify(mockSupabaseService, Mockito.never()).post(Mockito.anyString(), Mockito.anyString());
        Mockito.verify(mockSupabaseService, Mockito.never()).get(Mockito.anyString(), Mockito.anyString());
        Mockito.verify(mockSupabaseService, Mockito.never()).patch(Mockito.anyString(), Mockito.anyString(), Mockito.anyString());
    }

    @Test
    void saveScoreBets_withSingleBet_callsCorrectMethods() throws Exception {
        String username = "john_doe";
        List<String> bets = List.of("1,2");

        when(mockSupabaseService.get(Mockito.eq(TABLE_SCORE_BETS_SUMMARY), Mockito.anyString()))
               .thenReturn("[]");

        dataService.saveScoreBets(username, bets);

        ArgumentCaptor<String> userBetCaptor = ArgumentCaptor.forClass(String.class);
        Mockito.verify(mockSupabaseService, Mockito.times(1))
               .post(Mockito.eq(TABLE_USER_BETS), userBetCaptor.capture());
        Mockito.verify(mockSupabaseService, Mockito.times(1))
               .post(Mockito.eq(TABLE_SCORE_BETS_SUMMARY), Mockito.anyString());

        verify("User bet posted: " + userBetCaptor.getValue());
    }

    @Test
    void saveScoreBets_withMultipleBets_callsMethodsForEachBet() throws Exception {
        String username = "jane_doe";
        List<String> bets = List.of("0,1", "2,3", "4,5");

        when(mockSupabaseService.get(Mockito.eq(TABLE_SCORE_BETS_SUMMARY), Mockito.anyString()))
               .thenReturn("[]");

        dataService.saveScoreBets(username, bets);

        Mockito.verify(mockSupabaseService, Mockito.times(3))
               .post(Mockito.eq(TABLE_USER_BETS), Mockito.anyString());
        Mockito.verify(mockSupabaseService, Mockito.times(3))
               .post(Mockito.eq(TABLE_SCORE_BETS_SUMMARY), Mockito.anyString());

        verify("Number of bets processed: " + bets.size());
    }

    @Test
    void savePropBets_withEmptyBets_doesNotCallAnyMethods() throws Exception {
        String username = "john_doe";
        Map<String, String> emptyBets = new HashMap<>();

        dataService.savePropBets(username, emptyBets);

        Mockito.verify(mockSupabaseService, Mockito.never()).post(Mockito.anyString(), Mockito.anyString());
        Mockito.verify(mockSupabaseService, Mockito.never()).get(Mockito.anyString(), Mockito.anyString());
        Mockito.verify(mockSupabaseService, Mockito.never()).patch(Mockito.anyString(), Mockito.anyString(), Mockito.anyString());
    }

    @Test
    void savePropBets_withSingleBet_callsCorrectMethods() throws Exception {
        String username = "john_doe";
        Map<String, String> bets = Map.of("Coin Toss", "Chiefs");

        when(mockSupabaseService.get(Mockito.eq(TABLE_PROP_BETS_SUMMARY), Mockito.anyString()))
               .thenReturn("[]");
        when(mockSupabaseService.get(Mockito.eq(TABLE_PROP_BETS), Mockito.anyString()))
               .thenReturn("[{\"bet_type\":\"Coin Toss\",\"question\":\"Who wins the coin toss?\"}]");

        dataService.savePropBets(username, bets);

        ArgumentCaptor<String> userBetCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> propBetsSummaryCaptor = ArgumentCaptor.forClass(String.class);

        Mockito.verify(mockSupabaseService, Mockito.times(1))
               .post(Mockito.eq(TABLE_USER_BETS), userBetCaptor.capture());
        Mockito.verify(mockSupabaseService, Mockito.times(1))
               .post(Mockito.eq(TABLE_PROP_BETS_SUMMARY), propBetsSummaryCaptor.capture());

        verify("User bet posted: " + userBetCaptor.getValue() + "\nProp bets summary posted: " + propBetsSummaryCaptor.getValue());
    }

    @Test
    void savePropBets_withMultipleBets_callsMethodsForEachBet() throws Exception {
        String username = "jane_doe";
        Map<String, String> bets = Map.of(
            "Coin Toss", "Chiefs",
            "MVP", "Mahomes",
            "First Touchdown", "Kelce"
        );

        when(mockSupabaseService.get(Mockito.eq(TABLE_PROP_BETS_SUMMARY), Mockito.anyString()))
               .thenReturn("[]");
        when(mockSupabaseService.get(Mockito.eq(TABLE_PROP_BETS), Mockito.anyString()))
               .thenReturn("[{\"bet_type\":\"Coin Toss\",\"question\":\"Who wins the coin toss?\"}]")
               .thenReturn("[{\"bet_type\":\"MVP\",\"question\":\"Who will be MVP?\"}]")
               .thenReturn("[{\"bet_type\":\"First Touchdown\",\"question\":\"Who scores first?\"}]");

        dataService.savePropBets(username, bets);

        Mockito.verify(mockSupabaseService, Mockito.times(3))
               .post(Mockito.eq(TABLE_USER_BETS), Mockito.anyString());
        Mockito.verify(mockSupabaseService, Mockito.times(3))
               .post(Mockito.eq(TABLE_PROP_BETS_SUMMARY), Mockito.anyString());

        verify("Number of prop bets processed: " + bets.size());
    }

    @Test
    void savePropBets_withExistingPropBetsSummary_updatesExistingRecord() throws Exception {
        String username = "new_user";
        Map<String, String> bets = Map.of("Coin Toss", "Chiefs");

        String existingResponse = "[{\"bet_type\":\"Coin Toss\",\"bet_value\":\"Chiefs\",\"betters\":[\"existing_user\"],\"question\":\"Who wins the coin toss?\"}]";

        when(mockSupabaseService.get(Mockito.eq(TABLE_PROP_BETS_SUMMARY), Mockito.anyString()))
               .thenReturn(existingResponse);
        when(mockSupabaseService.patch(Mockito.eq(TABLE_PROP_BETS_SUMMARY), Mockito.anyString(), Mockito.anyString()))
               .thenReturn(null);

        dataService.savePropBets(username, bets);

        ArgumentCaptor<String> userBetCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> queryCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> bodyCaptor = ArgumentCaptor.forClass(String.class);

        Mockito.verify(mockSupabaseService, Mockito.times(1))
               .post(Mockito.eq(TABLE_USER_BETS), userBetCaptor.capture());
        Mockito.verify(mockSupabaseService, Mockito.times(1))
               .patch(Mockito.eq(TABLE_PROP_BETS_SUMMARY), queryCaptor.capture(), bodyCaptor.capture());

        verify("User bet: " + userBetCaptor.getValue() + "\nQuery: " + queryCaptor.getValue() + "\nUpdate body: " + bodyCaptor.getValue());
    }

    @Test
    void saveResult_withWinningBetters_savesResultAndUpdatesWinners() throws Exception {
        String betType = "Coin Toss";
        String winningBetValue = "Chiefs";
        String propBetResponse = "[{\"bet_type\":\"Coin Toss\",\"question\":\"Who wins the coin toss?\",\"choices\":[\"Chiefs\",\"Eagles\"]}]";
        String winningSummaryResponse = "[{\"bet_type\":\"Coin Toss\",\"bet_value\":\"Chiefs\",\"betters\":[\"user1\",\"user2\"],\"question\":\"Who wins the coin toss?\"}]";
        String losingSummaryResponse = "[{\"bet_type\":\"Coin Toss\",\"bet_value\":\"Eagles\",\"betters\":[\"user3\",\"user4\"],\"question\":\"Who wins the coin toss?\"}]";
        String user1Summary = "[{\"username\":\"user1\",\"amount_owing\":15.0,\"number_of_propbets_won\":0,\"amount_of_propbets_won\":0.0,\"number_of_scoreboard_bets_won\":1,\"amount_of_scoreboard_bets_won\":10.0}]";
        String user2Summary = "[{\"username\":\"user2\",\"amount_owing\":10.0,\"number_of_propbets_won\":1,\"amount_of_propbets_won\":5.0,\"number_of_scoreboard_bets_won\":0,\"amount_of_scoreboard_bets_won\":0.0}]";

        when(mockSupabaseService.post(Mockito.eq(TABLE_RESULTS), Mockito.anyString()))
               .thenReturn(null);
        when(mockSupabaseService.get(Mockito.eq(TABLE_PROP_BETS), Mockito.anyString()))
               .thenReturn(propBetResponse);
        when(mockSupabaseService.get(Mockito.eq(TABLE_PROP_BETS_SUMMARY), Mockito.contains("bet_value=eq.Chiefs")))
               .thenReturn(winningSummaryResponse);
        when(mockSupabaseService.get(Mockito.eq(TABLE_PROP_BETS_SUMMARY), Mockito.contains("bet_value=eq.Eagles")))
               .thenReturn(losingSummaryResponse);
        when(mockSupabaseService.patch(Mockito.eq(TABLE_PROP_BETS_SUMMARY), Mockito.anyString(), Mockito.anyString()))
               .thenReturn(null);
        when(mockSupabaseService.get(Mockito.eq(TABLE_USER_BETS_SUMMARY), Mockito.eq("username=eq.user1")))
               .thenReturn(user1Summary);
        when(mockSupabaseService.get(Mockito.eq(TABLE_USER_BETS_SUMMARY), Mockito.eq("username=eq.user2")))
               .thenReturn(user2Summary);
        when(mockSupabaseService.patch(Mockito.eq(TABLE_USER_BETS_SUMMARY), Mockito.anyString(), Mockito.anyString()))
               .thenReturn(null);

        dataService.saveResult(betType, winningBetValue);

        ArgumentCaptor<String> resultCaptor = ArgumentCaptor.forClass(String.class);

        Mockito.verify(mockSupabaseService, Mockito.times(1))
               .post(Mockito.eq(TABLE_RESULTS), resultCaptor.capture());
        Mockito.verify(mockSupabaseService, Mockito.times(2))
               .patch(Mockito.eq(TABLE_PROP_BETS_SUMMARY), Mockito.anyString(), Mockito.anyString());
        Mockito.verify(mockSupabaseService, Mockito.times(2))
               .patch(Mockito.eq(TABLE_USER_BETS_SUMMARY), Mockito.anyString(), Mockito.anyString());

        verify("Result saved: " + resultCaptor.getValue());
    }

    @Test
    void saveResult_withNoWinningBetters_updatesOnlyPropBetsSummary() throws Exception {
        String betType = "MVP";
        String winningBetValue = "Mahomes";
        String propBetResponse = "[{\"bet_type\":\"MVP\",\"question\":\"Who will be MVP?\",\"choices\":[\"Mahomes\",\"Brady\"]}]";
        String losingSummaryResponse = "[{\"bet_type\":\"MVP\",\"bet_value\":\"Brady\",\"betters\":[\"user1\"],\"question\":\"Who will be MVP?\"}]";

        when(mockSupabaseService.post(Mockito.eq(TABLE_RESULTS), Mockito.anyString()))
               .thenReturn(null);
        when(mockSupabaseService.get(Mockito.eq(TABLE_PROP_BETS), Mockito.anyString()))
               .thenReturn(propBetResponse);
        when(mockSupabaseService.get(Mockito.eq(TABLE_PROP_BETS_SUMMARY), Mockito.contains("bet_value=eq.Mahomes")))
               .thenReturn("[]");
        when(mockSupabaseService.get(Mockito.eq(TABLE_PROP_BETS_SUMMARY), Mockito.contains("bet_value=eq.Brady")))
               .thenReturn(losingSummaryResponse);
        when(mockSupabaseService.patch(Mockito.eq(TABLE_PROP_BETS_SUMMARY), Mockito.anyString(), Mockito.anyString()))
               .thenReturn(null);

        dataService.saveResult(betType, winningBetValue);

        Mockito.verify(mockSupabaseService, Mockito.times(1))
               .post(Mockito.eq(TABLE_RESULTS), Mockito.anyString());
        Mockito.verify(mockSupabaseService, Mockito.times(1))
               .patch(Mockito.eq(TABLE_PROP_BETS_SUMMARY), Mockito.anyString(), Mockito.anyString());
        Mockito.verify(mockSupabaseService, Mockito.never())
               .patch(Mockito.eq(TABLE_USER_BETS_SUMMARY), Mockito.anyString(), Mockito.anyString());
    }

    @Test
    void saveResult_calculatesCorrectAmountWonPerBetter() throws Exception {
        String betType = "First Score";
        String winningBetValue = "Touchdown";
        String propBetResponse = "[{\"bet_type\":\"First Score\",\"question\":\"How will first points be scored?\",\"choices\":[\"Touchdown\",\"Field Goal\",\"Safety\"]}]";
        String winningSummaryResponse = "[{\"bet_type\":\"First Score\",\"bet_value\":\"Touchdown\",\"betters\":[\"winner1\",\"winner2\"]}]";
        String losing1SummaryResponse = "[{\"bet_type\":\"First Score\",\"bet_value\":\"Field Goal\",\"betters\":[\"loser1\",\"loser2\",\"loser3\"]}]";
        String losing2SummaryResponse = "[{\"bet_type\":\"First Score\",\"bet_value\":\"Safety\",\"betters\":[\"loser4\"]}]";
        String winner1Summary = "[{\"username\":\"winner1\",\"amount_owing\":20.0,\"number_of_propbets_won\":0,\"amount_of_propbets_won\":0.0,\"number_of_scoreboard_bets_won\":0,\"amount_of_scoreboard_bets_won\":0.0}]";
        String winner2Summary = "[{\"username\":\"winner2\",\"amount_owing\":15.0,\"number_of_propbets_won\":1,\"amount_of_propbets_won\":10.0,\"number_of_scoreboard_bets_won\":2,\"amount_of_scoreboard_bets_won\":25.0}]";

        when(mockSupabaseService.post(Mockito.eq(TABLE_RESULTS), Mockito.anyString()))
               .thenReturn(null);
        when(mockSupabaseService.get(Mockito.eq(TABLE_PROP_BETS), Mockito.anyString()))
               .thenReturn(propBetResponse);
        when(mockSupabaseService.get(Mockito.eq(TABLE_PROP_BETS_SUMMARY), Mockito.argThat(query -> query.contains("bet_type=eq.First+Score") && query.contains("bet_value=eq.Touchdown"))))
               .thenReturn(winningSummaryResponse);
        when(mockSupabaseService.get(Mockito.eq(TABLE_PROP_BETS_SUMMARY), Mockito.argThat(query -> query.contains("bet_type=eq.First+Score") && query.contains("bet_value=eq.Field+Goal"))))
               .thenReturn(losing1SummaryResponse);
        when(mockSupabaseService.get(Mockito.eq(TABLE_PROP_BETS_SUMMARY), Mockito.argThat(query -> query.contains("bet_type=eq.First+Score") && query.contains("bet_value=eq.Safety"))))
               .thenReturn(losing2SummaryResponse);
        when(mockSupabaseService.patch(Mockito.eq(TABLE_PROP_BETS_SUMMARY), Mockito.anyString(), Mockito.anyString()))
               .thenReturn(null);
        when(mockSupabaseService.get(Mockito.eq(TABLE_USER_BETS_SUMMARY), Mockito.eq("username=eq.winner1")))
               .thenReturn(winner1Summary);
        when(mockSupabaseService.get(Mockito.eq(TABLE_USER_BETS_SUMMARY), Mockito.eq("username=eq.winner2")))
               .thenReturn(winner2Summary);
        when(mockSupabaseService.patch(Mockito.eq(TABLE_USER_BETS_SUMMARY), Mockito.anyString(), Mockito.anyString()))
               .thenReturn(null);

        dataService.saveResult(betType, winningBetValue);

        ArgumentCaptor<String> bodyCaptor = ArgumentCaptor.forClass(String.class);

        Mockito.verify(mockSupabaseService, Mockito.times(2))
               .patch(Mockito.eq(TABLE_USER_BETS_SUMMARY), Mockito.anyString(), bodyCaptor.capture());

        List<String> capturedBodies = bodyCaptor.getAllValues();
        verify("Winner updates:\nFirst winner: " + capturedBodies.get(0) + "\nSecond winner: " + capturedBodies.get(1));
    }

    @Test
    void saveScore_whenScoreBetsSummaryExists_savesResultsAndUpdatesAllTables() throws Exception {
        String team1Name = "Chiefs";
        String team1Score = "21";
        String team2Name = "Eagles";
        String team2Score = "14";
        String scoreBetsSummaryResponse = "[{\"bet_value\":\"1,4\",\"betters\":[\"john_doe\",\"jane_doe\"],\"count\":2}]";
        String scoreboardEventsTrackerResponse = "[{\"id\":1,\"total_amount_of_bets\":100.0,\"number_of_winning_events\":2,\"total_amount_won_per_event\":25.0}]";
        String winningScoreEventsResponse = "[{\"betters\":[\"john_doe\",\"jane_doe\"],\"count\":2}]";
        String johnUserBetsSummaryResponse = "[{\"username\":\"john_doe\",\"amount_owing\":50.0,\"numberOfPropBetsWon\":1,\"amountOfPropBetsWon\":10.0}]";
        String janeUserBetsSummaryResponse = "[{\"username\":\"jane_doe\",\"amount_owing\":40.0,\"numberOfPropBetsWon\":2,\"amountOfPropBetsWon\":15.0}]";

        when(mockSupabaseService.get(
                Mockito.eq(TABLE_SCORE_BETS_SUMMARY),
                Mockito.eq("bet_value=eq.1%2C4")
        )).thenReturn(scoreBetsSummaryResponse);
        when(mockSupabaseService.get(Mockito.eq(TABLE_SCOREBOARD_EVENTS_TRACKER), Mockito.eq("")))
                .thenReturn(scoreboardEventsTrackerResponse);
        when(mockSupabaseService.get(
                Mockito.eq(TABLE_SCORE_BETS_SUMMARY),
                Mockito.eq("count=not.is.null&count=neq.0")
        )).thenReturn(winningScoreEventsResponse);
        when(mockSupabaseService.get(Mockito.eq(TABLE_USER_BETS_SUMMARY), Mockito.eq("username=eq.john_doe")))
                .thenReturn(johnUserBetsSummaryResponse);
        when(mockSupabaseService.get(Mockito.eq(TABLE_USER_BETS_SUMMARY), Mockito.eq("username=eq.jane_doe")))
                .thenReturn(janeUserBetsSummaryResponse);
        when(mockSupabaseService.post(Mockito.anyString(), Mockito.anyString())).thenReturn(null);
        when(mockSupabaseService.patch(Mockito.anyString(), Mockito.anyString(), Mockito.anyString())).thenReturn(null);

        dataService.saveScore(team1Name, team1Score, team2Name, team2Score);

        ArgumentCaptor<String> scoreCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> trackerUpdateCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> propBetsUpdateCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> userBetsUpdateCaptor = ArgumentCaptor.forClass(String.class);

        Mockito.verify(mockSupabaseService, Mockito.times(1))
                .post(Mockito.eq(TABLE_SCORE), scoreCaptor.capture());
        Mockito.verify(mockSupabaseService, Mockito.times(1))
                .patch(Mockito.eq(TABLE_SCOREBOARD_EVENTS_TRACKER), Mockito.eq("id=eq.1"), trackerUpdateCaptor.capture());
        Mockito.verify(mockSupabaseService, Mockito.times(1))
                .patch(Mockito.eq(TABLE_SCORE_BETS_SUMMARY), Mockito.eq("bet_value=eq.1%2C4"), propBetsUpdateCaptor.capture());
        Mockito.verify(mockSupabaseService, Mockito.times(2))
                .patch(Mockito.eq(TABLE_USER_BETS_SUMMARY), Mockito.anyString(), userBetsUpdateCaptor.capture());

        verify("Score saved: " + scoreCaptor.getValue() + "\n" +
               "Tracker update: " + trackerUpdateCaptor.getValue() + "\n" +
               "PropBets update: " + propBetsUpdateCaptor.getValue() + "\n" +
               "UserBets updates: " + String.join(", ", userBetsUpdateCaptor.getAllValues()));
    }

    @Test
    void saveScore_whenNoScoreBetsSummaryExists_onlySavesResultsToTable() throws Exception {
        String team1Name = "Chiefs";
        String team1Score = "28";
        String team2Name = "Eagles";
        String team2Score = "21";

        when(mockSupabaseService.get(
                Mockito.eq(TABLE_SCORE_BETS_SUMMARY),
                Mockito.eq("bet_value=eq.8%2C1")
        )).thenReturn("[]");
        when(mockSupabaseService.post(Mockito.anyString(), Mockito.anyString())).thenReturn(null);

        dataService.saveScore(team1Name, team1Score, team2Name, team2Score);

        ArgumentCaptor<String> scoreCaptor = ArgumentCaptor.forClass(String.class);

        Mockito.verify(mockSupabaseService, Mockito.times(1))
                .post(Mockito.eq(TABLE_SCORE), scoreCaptor.capture());
        Mockito.verify(mockSupabaseService, Mockito.never())
                .patch(Mockito.eq(TABLE_SCOREBOARD_EVENTS_TRACKER), Mockito.anyString(), Mockito.anyString());
        Mockito.verify(mockSupabaseService, Mockito.never())
                .patch(Mockito.eq(TABLE_PROP_BETS_SUMMARY), Mockito.anyString(), Mockito.anyString());
        Mockito.verify(mockSupabaseService, Mockito.never())
                .patch(Mockito.eq(TABLE_USER_BETS_SUMMARY), Mockito.anyString(), Mockito.anyString());

        verify("Score saved: " + scoreCaptor.getValue());
    }

    @Test
    void saveScore_whenScoreboardEventsTrackerDoesNotExist_createsNewScoreboardEventsTrackerAndUpdatesAllTables() throws Exception {
        String team1Name = "Chiefs";
        String team1Score = "17";
        String team2Name = "Eagles";
        String team2Score = "10";
        String scoreBetsSummaryResponse = "[{\"bet_value\":\"7,0\",\"betters\":[\"user1\",\"user2\"],\"count\":1}]";
        String winningScoreEventsResponse = "[{\"betters\":[\"user1\",\"user2\"],\"count\":1}]";
        String user1BetsSummaryResponse = "[{\"username\":\"user1\",\"amount_owing\":25.0,\"numberOfPropBetsWon\":0,\"amountOfPropBetsWon\":0.0}]";
        String user2BetsSummaryResponse = "[{\"username\":\"user2\",\"amount_owing\":30.0,\"numberOfPropBetsWon\":1,\"amountOfPropBetsWon\":5.0}]";

        when(mockSupabaseService.get(
                Mockito.eq(TABLE_SCORE_BETS_SUMMARY),
                Mockito.eq("bet_value=eq.7%2C0")
        )).thenReturn(scoreBetsSummaryResponse);
        when(mockSupabaseService.get(Mockito.eq(TABLE_SCOREBOARD_EVENTS_TRACKER), Mockito.eq("")))
                .thenReturn("[]");
        when(mockSupabaseService.get(
                Mockito.eq(TABLE_SCORE_BETS_SUMMARY),
                Mockito.eq("count=not.is.null&count=neq.0")
        )).thenReturn(winningScoreEventsResponse);
        when(mockSupabaseService.get(Mockito.eq(TABLE_USER_BETS_SUMMARY), Mockito.eq("username=eq.user1")))
                .thenReturn(user1BetsSummaryResponse);
        when(mockSupabaseService.get(Mockito.eq(TABLE_USER_BETS_SUMMARY), Mockito.eq("username=eq.user2")))
                .thenReturn(user2BetsSummaryResponse);
        when(mockSupabaseService.post(Mockito.anyString(), Mockito.anyString())).thenReturn(null);
        when(mockSupabaseService.patch(Mockito.anyString(), Mockito.anyString(), Mockito.anyString())).thenReturn(null);

        dataService.saveScore(team1Name, team1Score, team2Name, team2Score);

        ArgumentCaptor<String> scoreCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> propBetsUpdateCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> userBetsUpdateCaptor = ArgumentCaptor.forClass(String.class);

        Mockito.verify(mockSupabaseService, Mockito.times(1))
                .post(Mockito.eq(TABLE_SCORE), scoreCaptor.capture());
        Mockito.verify(mockSupabaseService, Mockito.times(1))
                .patch(Mockito.eq(TABLE_SCORE_BETS_SUMMARY), Mockito.eq("bet_value=eq.7%2C0"), propBetsUpdateCaptor.capture());
        Mockito.verify(mockSupabaseService, Mockito.times(2))
                .patch(Mockito.eq(TABLE_USER_BETS_SUMMARY), Mockito.anyString(), userBetsUpdateCaptor.capture());
        Mockito.verify(mockSupabaseService, Mockito.never())
                .patch(Mockito.eq(TABLE_SCOREBOARD_EVENTS_TRACKER), Mockito.anyString(), Mockito.anyString());

        verify("Score saved: " + scoreCaptor.getValue() + "\n" +
               "PropBets count update: " + propBetsUpdateCaptor.getValue() + "\n" +
               "User bets updates (with 0.0 amounts due to missing tracker): " + String.join(", ", userBetsUpdateCaptor.getAllValues()));
    }

    @Test
    void saveScore_withSingleDigitScores_extractsCorrectBetValue() throws Exception {
        String team1Name = "Chiefs";
        String team1Score = "3";
        String team2Name = "Eagles";
        String team2Score = "7";
        String scoreBetsSummaryResponse = "[{\"bet_value\":\"3,7\",\"betters\":[\"test_user\"],\"count\":1}]";

        when(mockSupabaseService.get(
                Mockito.eq(TABLE_SCORE_BETS_SUMMARY),
                Mockito.eq("bet_value=eq.3%2C7")
        )).thenReturn(scoreBetsSummaryResponse);
        when(mockSupabaseService.get(Mockito.eq(TABLE_SCOREBOARD_EVENTS_TRACKER), Mockito.eq("")))
                .thenReturn("[]");
        when(mockSupabaseService.get(
                Mockito.eq(TABLE_SCORE_BETS_SUMMARY),
                Mockito.eq("count=not.is.null&count=neq.0")
        )).thenReturn(scoreBetsSummaryResponse);
        when(mockSupabaseService.get(Mockito.eq(TABLE_USER_BETS_SUMMARY), Mockito.anyString()))
                .thenReturn("[{\"username\":\"test_user\",\"amount_owing\":5.0,\"numberOfPropBetsWon\":0,\"amountOfPropBetsWon\":0.0}]");
        when(mockSupabaseService.post(Mockito.anyString(), Mockito.anyString())).thenReturn(null);
        when(mockSupabaseService.patch(Mockito.anyString(), Mockito.anyString(), Mockito.anyString())).thenReturn(null);

        dataService.saveScore(team1Name, team1Score, team2Name, team2Score);

        Mockito.verify(mockSupabaseService, Mockito.times(2))
                .get(Mockito.eq(TABLE_SCORE_BETS_SUMMARY), Mockito.eq("bet_value=eq.3%2C7"));
    }

    @Test
    void saveScore_withMultipleDigitScores_extractsLastDigitCorrectly() throws Exception {
        String team1Name = "Team1";
        String team1Score = "142";
        String team2Name = "Team2";
        String team2Score = "035";

        when(mockSupabaseService.get(Mockito.anyString(), Mockito.anyString())).thenReturn("[]");
        when(mockSupabaseService.post(Mockito.anyString(), Mockito.anyString())).thenReturn(null);

        dataService.saveScore(team1Name, team1Score, team2Name, team2Score);

        ArgumentCaptor<String> scoreCaptor = ArgumentCaptor.forClass(String.class);
        Mockito.verify(mockSupabaseService, Mockito.times(1))
                .post(Mockito.eq(TABLE_SCORE), scoreCaptor.capture());

        verify("Score document: " + scoreCaptor.getValue());
    }

    @Test
    void saveScore_whenSupabaseServiceThrowsException_propagatesRuntimeException() throws Exception {
        String team1Name = "Chiefs";
        String team1Score = "21";
        String team2Name = "Eagles";
        String team2Score = "14";

        when(mockSupabaseService.post(Mockito.eq(TABLE_SCORE), Mockito.anyString()))
                .thenThrow(new RuntimeException("Database connection failed"));

        try {
            dataService.saveScore(team1Name, team1Score, team2Name, team2Score);
            verify("Expected RuntimeException was not thrown");
        } catch (RuntimeException e) {
            verify("Exception message: " + e.getMessage());
        }
    }

    @Test
    void lockPropBets_locksAllBetsAndSummaries() throws Exception {
        when(mockSupabaseService.get(
                Mockito.eq(TABLE_SCOREBOARD_EVENTS_TRACKER),
                Mockito.anyString()
        )).thenReturn("[]");

        when(mockSupabaseService.patch(
                Mockito.anyString(),
                Mockito.anyString(),
                Mockito.anyString()
        )).thenReturn(null);

        when(mockSupabaseService.post(
                Mockito.anyString(),
                Mockito.anyString()
        )).thenReturn(null);

        DSLContext dsl = DSL.using(SQLDialect.POSTGRES);

        var propBetsRecords = dsl.newResult(PROPBETS);

        var propBet1 = dsl.newRecord(PROPBETS);
        propBet1.set(PROPBETS.BET_TYPE, "Coin Toss");
        propBet1.set(PROPBETS.QUESTION, "Who wins the coin toss?");
        propBet1.set(PROPBETS.CHOICES, new String[]{"Chiefs", "Eagles"});
        propBet1.set(PROPBETS.IS_LOCKED, false);

        var propBet2 = dsl.newRecord(PROPBETS);
        propBet2.set(PROPBETS.BET_TYPE, "MVP");
        propBet2.set(PROPBETS.QUESTION, "Who will be MVP?");
        propBet2.set(PROPBETS.CHOICES, new String[]{"Mahomes", "Brady"});
        propBet2.set(PROPBETS.IS_LOCKED, false);

        propBetsRecords.add(propBet1);
        propBetsRecords.add(propBet2);

        var propbetsSummaryRecords = dsl.newResult(PROPBETS_SUMMARY);

        var propbetsSummaryRecord1 = dsl.newRecord(PROPBETS_SUMMARY);
        propbetsSummaryRecord1.set(PROPBETS_SUMMARY.BET_TYPE, "Coin Toss");
        propbetsSummaryRecord1.set(PROPBETS_SUMMARY.BET_VALUE, "Chiefs");
        propbetsSummaryRecord1.set(
                PROPBETS_SUMMARY.BETTERS,
                new String[]{"user1", "user2"}
        );
        propbetsSummaryRecord1.set(PROPBETS_SUMMARY.IS_LOCKED, false);

        var propbetsSummaryRecord2 = dsl.newRecord(PROPBETS_SUMMARY);
        propbetsSummaryRecord2.set(PROPBETS_SUMMARY.BET_TYPE, "MVP");
        propbetsSummaryRecord2.set(PROPBETS_SUMMARY.BET_VALUE, "Mahomes");
        propbetsSummaryRecord2.set(
                PROPBETS_SUMMARY.BETTERS,
                new String[]{"user3"}
        );
        propbetsSummaryRecord2.set(PROPBETS_SUMMARY.IS_LOCKED, false);

        propbetsSummaryRecords.add(propbetsSummaryRecord1);
        propbetsSummaryRecords.add(propbetsSummaryRecord2);

        var scoreBetsSummaryRecords = dsl.newResult(SCOREBETS_SUMMARY);

        var scoreRecord1 = dsl.newRecord(SCOREBETS_SUMMARY);
        scoreRecord1.set(SCOREBETS_SUMMARY.BET_VALUE, "1,2");
        scoreRecord1.set(
                SCOREBETS_SUMMARY.BETTERS,
                new String[]{"user1", "user4"}
        );
        scoreRecord1.set(SCOREBETS_SUMMARY.COUNT, 2);
        scoreRecord1.set(SCOREBETS_SUMMARY.IS_LOCKED, false);

        var scoreRecord2 = dsl.newRecord(SCOREBETS_SUMMARY);
        scoreRecord2.set(SCOREBETS_SUMMARY.BET_VALUE, "3,4");
        scoreRecord2.set(
                SCOREBETS_SUMMARY.BETTERS,
                new String[]{"user2"}
        );
        scoreRecord2.set(SCOREBETS_SUMMARY.COUNT, 1);
        scoreRecord2.set(SCOREBETS_SUMMARY.IS_LOCKED, false);

        scoreBetsSummaryRecords.add(scoreRecord1);
        scoreBetsSummaryRecords.add(scoreRecord2);

        var userBetsRecords = dsl.newResult(USER_BETS);

        var userBet1 = dsl.newRecord(USER_BETS);
        userBet1.set(USER_BETS.USERNAME, "user1");
        userBet1.set(USER_BETS.BET_TYPE, "Coin Toss");
        userBet1.set(USER_BETS.BET_VALUE, "Chiefs");
        userBet1.set(USER_BETS.IS_LOCKED, false);

        var userBet2 = dsl.newRecord(USER_BETS);
        userBet2.set(USER_BETS.USERNAME, "user2");
        userBet2.set(USER_BETS.BET_TYPE, "MVP");
        userBet2.set(USER_BETS.BET_VALUE, "Mahomes");
        userBet2.set(USER_BETS.IS_LOCKED, false);

        var userBet3 = dsl.newRecord(USER_BETS);
        userBet3.set(USER_BETS.USERNAME, "user3");
        userBet3.set(USER_BETS.BET_TYPE, "Score");
        userBet3.set(USER_BETS.BET_VALUE, "1,2");
        userBet3.set(USER_BETS.IS_LOCKED, false);

        userBetsRecords.add(userBet1);
        userBetsRecords.add(userBet2);
        userBetsRecords.add(userBet3);

        var queryPropBets = mockDslContext.select()
                                          .from(PROPBETS)
                                          .where(Mockito.any(Condition.class));

        var queryPropBetsSummary = mockDslContext.select()
                                                 .from(PROPBETS_SUMMARY)
                                                 .where(Mockito.any(Condition.class));

        var queryScoreBetsSummary = mockDslContext.select()
                                                  .from(SCOREBETS_SUMMARY)
                                                  .where(Mockito.any(Condition.class));

        var queryUserBets = mockDslContext.select()
                                          .from(USER_BETS)
                                          .where(Mockito.any(Condition.class));

        doReturn(propBetsRecords)
                .when(queryPropBets)
                .fetch();

        doReturn(propbetsSummaryRecords)
                .when(queryPropBetsSummary)
                .fetch();

        doReturn(scoreBetsSummaryRecords)
                .when(queryScoreBetsSummary)
                .fetch();

        doReturn(userBetsRecords)
                .when(queryUserBets)
                .fetch();

        Mockito.clearInvocations(mockDslContext);

        dataService.lockPropBets();

        Mockito.verify(mockSupabaseService, Mockito.times(1))
               .get(Mockito.eq(TABLE_SCOREBOARD_EVENTS_TRACKER), Mockito.anyString());

        Mockito.verify(mockDslContext, Mockito.times(4)).select();

        ArgumentCaptor<String> tableCaptor =
                ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> queryCaptor =
                ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> bodyCaptor =
                ArgumentCaptor.forClass(String.class);

        Mockito.verify(mockSupabaseService, Mockito.times(9))
               .patch(
                       tableCaptor.capture(),
                       queryCaptor.capture(),
                       bodyCaptor.capture()
               );

        List<String> tables = tableCaptor.getAllValues();
        List<String> queries = queryCaptor.getAllValues();
        List<String> bodies = bodyCaptor.getAllValues();

        ArgumentCaptor<String> trackerTableCaptor =
                ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> trackerBodyCaptor =
                ArgumentCaptor.forClass(String.class);

        Mockito.verify(mockSupabaseService, Mockito.times(1))
               .post(
                       trackerTableCaptor.capture(),
                       trackerBodyCaptor.capture()
               );

        verify("PropBets patches:\n" +
                       "Table: " + tables.get(0) + ", Query: " + queries.get(0) + ", Body: " + bodies.get(0) + "\n" +
                       "Table: " + tables.get(1) + ", Query: " + queries.get(1) + ", Body: " + bodies.get(1) + "\n" +
                       "PropBetsSummary patches:\n" +
                       "Table: " + tables.get(2) + ", Query: " + queries.get(2) + ", Body: " + bodies.get(2) + "\n" +
                       "Table: " + tables.get(3) + ", Query: " + queries.get(3) + ", Body: " + bodies.get(3) + "\n" +
                       "ScoreBetsSummary patches:\n" +
                       "Table: " + tables.get(4) + ", Query: " + queries.get(4) + ", Body: " + bodies.get(4) + "\n" +
                       "Table: " + tables.get(5) + ", Query: " + queries.get(5) + ", Body: " + bodies.get(5) + "\n" +
                       "UserBets patches:\n" +
                       "Table: " + tables.get(6) + ", Query: " + queries.get(6) + ", Body: " + bodies.get(6) + "\n" +
                       "Table: " + tables.get(7) + ", Query: " + queries.get(7) + ", Body: " + bodies.get(7) + "\n" +
                       "Table: " + tables.get(8) + ", Query: " + queries.get(8) + ", Body: " + bodies.get(8) + "\n" +
                       "Scoreboard tracker created:\n" +
                       "Table: " + trackerTableCaptor.getValue() + "\n" +
                       "Body: " + trackerBodyCaptor.getValue());
    }

    @Test
    void lockPropBets_withSpecialCharactersInBetNames_encodesQueriesCorrectly() throws Exception {
        when(mockSupabaseService.get(
                Mockito.eq(TABLE_SCOREBOARD_EVENTS_TRACKER),
                Mockito.anyString()
        )).thenReturn("[]");

        when(mockSupabaseService.patch(
                Mockito.anyString(),
                Mockito.anyString(),
                Mockito.anyString()
        )).thenReturn(null);

        when(mockSupabaseService.post(
                Mockito.anyString(),
                Mockito.anyString()
        )).thenReturn(null);

        DSLContext dsl = DSL.using(SQLDialect.POSTGRES);

        var propBetsRecords = dsl.newResult(PROPBETS);

        var propBet = dsl.newRecord(PROPBETS);
        propBet.set(PROPBETS.BET_TYPE, "Team A vs Team B");
        propBet.set(PROPBETS.QUESTION, "Who wins?");
        propBet.set(PROPBETS.CHOICES, new String[]{"Team A", "Team B"});
        propBet.set(PROPBETS.IS_LOCKED, false);

        propBetsRecords.add(propBet);

        var propbetsSummaryRecords = dsl.newResult(PROPBETS_SUMMARY);

        var propbetsSummaryRecord = dsl.newRecord(PROPBETS_SUMMARY);

        propbetsSummaryRecord.set(
                PROPBETS_SUMMARY.BET_TYPE,
                "Team A vs Team B"
        );
        propbetsSummaryRecord.set(
                PROPBETS_SUMMARY.BET_VALUE,
                "Team A"
        );
        propbetsSummaryRecord.set(
                PROPBETS_SUMMARY.BETTERS,
                new String[]{"user1"}
        );
        propbetsSummaryRecord.set(
                PROPBETS_SUMMARY.IS_LOCKED,
                false
        );

        propbetsSummaryRecords.add(propbetsSummaryRecord);

        var scorebetsSummaryRecords = dsl.newResult(SCOREBETS_SUMMARY);

        var userBetsRecords = dsl.newResult(USER_BETS);

        var userBet = dsl.newRecord(USER_BETS);

        userBet.set(USER_BETS.USERNAME, "user@test.com");
        userBet.set(USER_BETS.BET_TYPE, "Team A vs Team B");
        userBet.set(USER_BETS.BET_VALUE, "Team A");
        userBet.set(USER_BETS.IS_LOCKED, false);

        userBetsRecords.add(userBet);

        var queryPropBets = mockDslContext.select()
                                          .from(PROPBETS)
                                          .where(Mockito.any(Condition.class));

        var queryPropBetsSummary = mockDslContext.select()
                                                 .from(PROPBETS_SUMMARY)
                                                 .where(Mockito.any(Condition.class));

        var queryScoreBetsSummary = mockDslContext.select()
                                                  .from(SCOREBETS_SUMMARY)
                                                  .where(Mockito.any(Condition.class));

        var queryUserBets = mockDslContext.select()
                                          .from(USER_BETS)
                                          .where(Mockito.any(Condition.class));

        doReturn(propBetsRecords)
                .when(queryPropBets)
                .fetch();

        doReturn(propbetsSummaryRecords)
                .when(queryPropBetsSummary)
                .fetch();

        doReturn(scorebetsSummaryRecords)
                .when(queryScoreBetsSummary)
                .fetch();

        doReturn(userBetsRecords)
                .when(queryUserBets)
                .fetch();

        Mockito.clearInvocations(mockDslContext);

        dataService.lockPropBets();

        Mockito.verify(mockDslContext, Mockito.times(4)).select();

        ArgumentCaptor<String> queryCaptor =
                ArgumentCaptor.forClass(String.class);

        Mockito.verify(mockSupabaseService, Mockito.times(3))
               .patch(
                       Mockito.anyString(),
                       queryCaptor.capture(),
                       Mockito.anyString()
               );

        List<String> queries = queryCaptor.getAllValues();

        verify("Encoded queries:\n" +
                       "PropBet query: " + queries.get(0) + "\n" +
                       "PropBetsSummary query: " + queries.get(1) + "\n" +
                       "UserBet query: " + queries.get(2));
    }

    @Test
    void getScoreBoardLockStatus_whenRecordExistsWithLockTrue_returnsTrue() throws Exception {
        String response = "[{\"id\":1,\"total_amount_of_bets\":10.0,\"number_of_winning_events\":1,\"is_locked\":true,\"total_amount_won_per_event\":5.0}]";
        when(mockSupabaseService.get(Mockito.eq(TABLE_SCOREBOARD_EVENTS_TRACKER), Mockito.anyString())).thenReturn(response);

        verify(dataService.getScoreBoardLockStatus());
    }

    @Test
    void getScoreBoardLockStatus_whenRecordExistsWithLockFalse_returnsFalse() throws Exception {
        String response = "[{\"id\":1,\"total_amount_of_bets\":10.0,\"number_of_winning_events\":1,\"is_locked\":false,\"total_amount_won_per_event\":5.0}]";
        when(mockSupabaseService.get(Mockito.eq(TABLE_SCOREBOARD_EVENTS_TRACKER), Mockito.anyString())).thenReturn(response);

        verify(dataService.getScoreBoardLockStatus());
    }

    @Test
    void getScoreBoardLockStatus_whenNoRecordExists_returnsFalse() throws Exception {
        String response = "[]";
        when(mockSupabaseService.get(Mockito.eq(TABLE_SCOREBOARD_EVENTS_TRACKER), Mockito.anyString())).thenReturn(response);

        verify(dataService.getScoreBoardLockStatus());
    }
}
