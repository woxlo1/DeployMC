package io.github.woxlo1.deploymc.core.staging;

/** Test-only fault injection around each staging atomic commit. */
interface StagingCrashPoint {

  StagingCrashPoint NONE =
      new StagingCrashPoint() {
        @Override
        public void beforeCommit(StagingCommit commit) {}

        @Override
        public void afterCommit(StagingCommit commit) {}
      };

  void beforeCommit(StagingCommit commit);

  void afterCommit(StagingCommit commit);
}
