package com.finboxsolutions.easyrec.dashboard.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.finboxsolutions.easyrec.dashboard.TestDatabase;
import com.finboxsolutions.easyrec.dashboard.model.RowStats;

/**
 * Tests the previous run read for the Trend column of the Global Statistics.
 */
class StatisticsTrendServiceTest {

    private static final String REC_A = "REPORTING/A/rec_a.xml";
    private static final String REC_B = "REPORTING/B/rec_b.xml";

    private TestDatabase database;
    private StatisticsTrendService service;

    /**
     * <pre>
     * batch / run   REC_A (1)   REC_A after a key change (3)   REC_B (2)
     * 1 / 1         matched 80
     * 2 / 2         matched 90                                   matched 50
     * 3 / 3                     matched 95
     * </pre>
     */
    @BeforeEach
    void setUp() {
        database = TestDatabase.create()
                .template(1, REC_A)
                .template(2, REC_B)
                .template(3, REC_A)
                .batch(1, "2026-10-01 08:00:00").run(1, 1, 1)
                .batch(2, "2026-10-02 08:00:00").run(2, 2, 1)
                .batch(3, "2026-10-03 08:00:00").run(3, 3, 3)
                .rowStats(1, 1, 0, 100, 100, 80)
                .rowStats(2, 1, 0, 100, 100, 90)
                .rowStats(2, 2, 0, 60, 60, 50)
                .rowStats(3, 3, 0, 100, 100, 95)
                .exec("UPDATE ER_DASHBOARD_STAT_ROWS SET AGGREGATE_MATCHED = 4 WHERE RUN_ID = 3");
        service = new StatisticsTrendService(database.dao());
    }

    @Test
    @DisplayName("The previous run is the latest one of the template, over all its ids")
    void latestRun() {
        Map<String, RowStats> previous = service.previousStats(List.of(REC_A, REC_B, "unknown.xml"), null);
        assertEquals(2, previous.size());
        assertEquals(3, previous.get(REC_A).runId(), "the run under the new id after the key change");
        assertEquals(95, previous.get(REC_A).matched());
        assertEquals(4, previous.get(REC_A).aggregateMatched(), "aggregate matches are read");
        assertEquals(2, previous.get(REC_B).runId());
        assertFalse(previous.containsKey("unknown.xml"));
    }

    @Test
    @DisplayName("When the run on display was exported, it is not its own previous run")
    void exportedRunLeftOut() {
        Map<String, RowStats> previous = service.previousStats(List.of(REC_A, REC_B), 3);
        assertEquals(2, previous.get(REC_A).runId());
        assertEquals(90, previous.get(REC_A).matched());

        previous = service.previousStats(List.of(REC_A, REC_B), 2);
        assertEquals(1, previous.get(REC_A).runId());
        assertFalse(previous.containsKey(REC_B), "REC_B was only reconciled by the exported run");
    }

    @Test
    @DisplayName("No path, no template or no dashboard tables give no previous run")
    void nothing() {
        assertTrue(service.previousStats(List.of(), null).isEmpty());
        assertTrue(service.previousStats(List.of("unknown.xml"), null).isEmpty());
        assertTrue(new StatisticsTrendService(TestDatabase.empty().dao())
                .previousStats(List.of(REC_A), null).isEmpty());
    }
}
