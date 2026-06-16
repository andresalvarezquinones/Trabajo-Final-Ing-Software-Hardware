package com.iot.services;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import lombok.Getter;

/**
 * Top-level response wrapper for the access frequency endpoint.
 *
 * <p>Contains a chronological list of time buckets produced by the rolling average algorithm. The
 * internal list is defensively copied to prevent external mutation.
 */
@Getter
public class AccessFrequencyResponse {

  /** The sequence of time intervals, ordered from oldest to newest. */
  private final List<IntervalData> intervals;

  public AccessFrequencyResponse(List<IntervalData> intervals) {
    this.intervals = Collections.unmodifiableList(new ArrayList<>(intervals));
  }
}
