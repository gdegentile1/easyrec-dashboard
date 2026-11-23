package com.finboxsolutions.easyrec.dashboard.service;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import com.finboxsolutions.easyrec.dashboard.dao.DashboardDao;
import com.finboxsolutions.easyrec.dashboard.dao.JdbcDashboardDao.DashboardSchemaMissingException;
import com.finboxsolutions.easyrec.dashboard.model.RowStats;

/**
 * The previous run of the templates shown in the Global Statistics, for its Trend column.
 *
 * <p>Templates are identified by ER_DASHBOARD_TEMPLATE.FULL_PATH, the path the export
 * writes. A template may have several ids (a key change restarts it under a new one): its
 * previous run is the latest one over all of them.</p>
 *
 * <p>When the run on display has itself been exported, its runs and anything after them
 * are left out, so it is never compared with itself; see
 * {@link CampaignTrendService#firstRunOfBatch}.</p>
 *
 * <p>Reads the database: call it off the EDT.</p>
 */
public class StatisticsTrendService {

    private final DashboardDao dao;

    public StatisticsTrendService(DashboardDao dao) {
        this.dao = dao;
    }

    /**
     * @param templatePaths   the FULL_PATH of the templates on display
     * @param exportedBatchId the BATCH_ID the run on display was exported as, null when it
     *                        was not
     * @return the statistics of the previous run of each template that has one, by path
     */
    public Map<String, RowStats> previousStats(Collection<String> templatePaths, Integer exportedBatchId) {
        Map<String, RowStats> byPath = new LinkedHashMap<>();
        Set<String> paths = new LinkedHashSet<>();
        for (String path : templatePaths) {
            if (path != null && !path.isBlank()) {
                paths.add(path);
            }
        }
        if (paths.isEmpty()) {
            return byPath;
        }
        try {
            Map<Integer, String> pathById = dao.findTemplateIdsByPaths(paths);
            if (pathById.isEmpty()) {
                return byPath;
            }
            Integer beforeRunId = new CampaignTrendService(dao).firstRunOfBatch(exportedBatchId);
            for (RowStats stats : dao.findLatestRowStats(pathById.keySet(), beforeRunId)) {
                String path = pathById.get(stats.templateId());
                RowStats known = byPath.get(path);
                if (path != null && (known == null || stats.runId() > known.runId())) {
                    byPath.put(path, stats);
                }
            }
        } catch (DashboardSchemaMissingException absent) {
            // Dashboard tables not created yet: no history, which is not an error.
            byPath.clear();
        }
        return byPath;
    }
}
