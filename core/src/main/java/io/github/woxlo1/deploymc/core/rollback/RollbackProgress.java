package io.github.woxlo1.deploymc.core.rollback;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.TreeSet;

/** Persisted immutable rollback progress. No unknown or partial-success marker exists. */
public final class RollbackProgress {

  public static final int MAX_LIST_SIZE = 1000;
  public static final int MAX_SNAPSHOT_ID_LENGTH = 128;

  private final List<Integer> completedOperationIndices;
  private final List<String> restoredSnapshotIds;

  private RollbackProgress(
      List<Integer> completedOperationIndices, List<String> restoredSnapshotIds) {
    this.completedOperationIndices = immutableIndices(completedOperationIndices);
    this.restoredSnapshotIds = immutableSnapshotIds(restoredSnapshotIds);
  }

  public static RollbackProgress empty() {
    return new RollbackProgress(Collections.<Integer>emptyList(), Collections.<String>emptyList());
  }

  public List<Integer> completedOperationIndices() {
    return completedOperationIndices;
  }

  public List<String> restoredSnapshotIds() {
    return restoredSnapshotIds;
  }

  public boolean completed(int operationIndex) {
    return completedOperationIndices.contains(Integer.valueOf(operationIndex));
  }

  public RollbackProgress withCompleted(int operationIndex, String restoredSnapshotId) {
    if (operationIndex < 0) {
      throw new IllegalArgumentException("operationIndex");
    }
    TreeSet<Integer> indices = new TreeSet<Integer>(completedOperationIndices);
    if (!indices.add(Integer.valueOf(operationIndex))) {
      throw new IllegalArgumentException("operationIndex");
    }
    List<String> snapshots = new ArrayList<String>(restoredSnapshotIds);
    snapshots.add(requireSnapshotId(restoredSnapshotId));
    return new RollbackProgress(new ArrayList<Integer>(indices), snapshots);
  }

  private static List<Integer> immutableIndices(List<Integer> values) {
    List<Integer> result = new ArrayList<Integer>();
    if (values != null) {
      if (values.size() > MAX_LIST_SIZE) {
        throw new IllegalArgumentException("completedOperationIndices");
      }
      TreeSet<Integer> sorted = new TreeSet<Integer>();
      for (Integer value : values) {
        if (value == null || value.intValue() < 0) {
          throw new IllegalArgumentException("completedOperationIndices");
        }
        if (!sorted.add(value)) {
          throw new IllegalArgumentException("completedOperationIndices");
        }
      }
      result.addAll(sorted);
    }
    return Collections.unmodifiableList(result);
  }

  private static List<String> immutableSnapshotIds(List<String> values) {
    List<String> result = new ArrayList<String>();
    if (values != null) {
      if (values.size() > MAX_LIST_SIZE) {
        throw new IllegalArgumentException("restoredSnapshotIds");
      }
      for (String value : values) {
        result.add(requireSnapshotId(value));
      }
    }
    return Collections.unmodifiableList(result);
  }

  private static String requireSnapshotId(String value) {
    if (value == null || value.isEmpty() || value.length() > MAX_SNAPSHOT_ID_LENGTH) {
      throw new IllegalArgumentException("restoredSnapshotId");
    }
    return value;
  }
}
