package com.finboxsolutions.easyrec.dashboard.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.finboxsolutions.easyrec.dashboard.TestDatabase;
import com.finboxsolutions.easyrec.dashboard.model.TemplateTrendPoint;

/** The trend of one template over the exported runs of the same test, on the real DDL (H2). */
class JdbcDashboardDaoTrendTest {

    private TestDatabase database;
    private JdbcDashboardDao dao;

    /**
     * Template 1 is the project, 10 the reconciliation. Runs 1, 2, 4 and 5 are the same test
     * (aliases in another case for run 2); run 3 has another target alias, run 6 another project.
     */
    @BeforeEach
    void setUp() {
        database = TestDatabase.create()
                .template(1, "projects/demo.xml")
                .template(10, "EasyRec/samples/CSV")
                .batch(1, "2026-11-20 08:00:00", 1, "ops")
                .run(1, 1, 1, "projects/demo.xml", "SRC", "TGT", "2026-11-20 08:00:00")
                .run(2, 1, 1, "projects/demo.xml", "src", "tgt", "2026-11-21 08:00:00")
                .run(3, 1, 1, "projects/demo.xml", "SRC", "OTHER", "2026-11-22 08:00:00")
                .run(4, 1, 1, "projects/demo.xml", "SRC", "TGT", "2026-11-23 08:00:00")
                .run(5, 1, 1, "projects/demo.xml", "SRC", "TGT", "2026-11-24 08:00:00")
                .run(6, 1, 1, "projects/other.xml", "SRC", "TGT", "2026-11-25 08:00:00")
                .rowStats(1, 10, 1, 100, 100, 1, 2, 30, 67)
                .rowStats(2, 10, 1, 100, 100, 1, 2, 20, 77)
                .rowStats(3, 10, 1, 100, 100, 0, 0, 99, 1)
                .rowStats(4, 10, 1, 100, 100, 0, 1, 10, 89)
                .rowStats(5, 10, 1, 100, 100, 0, 0, 5, 95)
                .rowStats(6, 10, 1, 100, 100, 0, 0, 77, 23);
        dao = database.dao();
    }

    @Test
    @DisplayName("Only the runs of the same project, template and aliases (case ignored), oldest first")
    void sameTest() {
        List<TemplateTrendPoint> trend = dao.findTemplateTrend("projects/demo.xml", "EasyRec/samples/CSV", "SRC", "TGT", 12);
        assertEquals(List.of(1, 2, 4, 5), trend.stream().map(TemplateTrendPoint::runId).toList());
        assertEquals(33, trend.get(0).breaks());
        assertEquals(5, trend.get(3).breaks());
        assertNotNull(trend.get(0).epochMillis());
    }

    @Test
    @DisplayName("At most the last runs; nothing for an unknown template, project or alias")
    void limitsAndMisses() {
        assertEquals(List.of(4, 5), dao.findTemplateTrend("projects/demo.xml", "EasyRec/samples/CSV", "SRC", "TGT", 2)
                .stream().map(TemplateTrendPoint::runId).toList());
        assertTrue(dao.findTemplateTrend("projects/demo.xml", "EasyRec/other", "SRC", "TGT", 12).isEmpty());
        assertTrue(dao.findTemplateTrend("projects/none.xml", "EasyRec/samples/CSV", "SRC", "TGT", 12).isEmpty());
        assertTrue(dao.findTemplateTrend("projects/demo.xml", "EasyRec/samples/CSV", null, "TGT", 12).isEmpty());
    }
}
