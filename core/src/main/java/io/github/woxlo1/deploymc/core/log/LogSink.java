package io.github.woxlo1.deploymc.core.log;

/** Host-supplied consumer of captured log records. Implementations must be non-blocking. */
public interface LogSink {

  void accept(CapturedLogRecord record);
}
