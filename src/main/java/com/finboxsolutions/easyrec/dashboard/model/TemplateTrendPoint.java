package com.finboxsolutions.easyrec.dashboard.model;

/**
 * One exported run of one reconciliation template, for its trend: when it ran and its breaks.
 *
 * @param runId the run
 * @param epochMillis when it ran (SYS_TIME, else SYS_DATE), null when neither is set
 * @param unmatched unmatched rows
 * @param missingSource rows missing in the source
 * @param missingTarget rows missing in the target
 */
public record TemplateTrendPoint(int runId, Long epochMillis, long unmatched, long missingSource, long missingTarget) {

    /** @return the rows to look at: unmatched and missing on either side */
    public long breaks() {
        return unmatched + missingSource + missingTarget;
    }
}
