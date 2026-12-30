package com.kishore.findit.dto;

/** Counts shown on the dashboard. */
public record ItemStatsResponse(long total, long lost, long found, long available, long claimed) {
}
