package com.meetech.hrms.common.util;

import java.time.ZoneId;

/** Application-wide constants. Business settings HR may change belong in the database, not here. */
public final class AppConstants {

    /** Business time zone. Timestamps are stored in UTC and displayed in IST. */
    public static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    public static final String API_BASE_PATH = "/api/v1";

    /** Display format for dates, e.g. 15-Apr-2026. */
    public static final String DISPLAY_DATE_PATTERN = "dd-MMM-yyyy";

    public static final String TRACE_ID_MDC_KEY = "traceId";
    public static final String TRACE_ID_HEADER = "X-Trace-Id";

    private AppConstants() {
    }
}
