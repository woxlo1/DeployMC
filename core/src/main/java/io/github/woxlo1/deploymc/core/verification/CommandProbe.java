package io.github.woxlo1.deploymc.core.verification;

/** Host command + output boundary; raw ConsoleBridge dispatch alone cannot prove output. */
@FunctionalInterface
public interface CommandProbe {
  CommandOutput run(CommandInvocation invocation) throws Exception;
}
