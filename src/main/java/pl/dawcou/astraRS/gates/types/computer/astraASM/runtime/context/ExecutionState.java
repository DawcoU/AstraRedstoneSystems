package pl.dawcou.astraRS.gates.types.computer.astraASM.runtime.context;

import pl.dawcou.astraRS.system.SchedulerManager;

import java.util.List;

public class ExecutionState {

    private boolean waitingForReply;
    private String executionError;
    private List<String> lastRegexGroups = List.of();

    private SchedulerManager.Task pendingDelayTask;

    public boolean isWaitingForReply() {
        return waitingForReply;
    }

    public void setWaitingForReply(boolean waitingForReply) {
        this.waitingForReply = waitingForReply;
    }

    public List<String> getLastRegexGroups() {
        return lastRegexGroups;
    }

    public void setLastRegexGroups(List<String> groups) {
        this.lastRegexGroups = groups == null ? List.of() : List.copyOf(groups);
    }

    public String getExecutionError() {
        return executionError;
    }

    public boolean hasExecutionError() {
        return executionError != null;
    }

    public void setExecutionError(String executionError) {
        if (this.executionError == null) {
            this.executionError = executionError;
        }
    }

    public void setPendingDelayTask(SchedulerManager.Task task) {
        this.pendingDelayTask = task;
    }

    public void cancelPendingDelayTask() {
        if (pendingDelayTask != null) {
            pendingDelayTask.cancel();
            pendingDelayTask = null;
        }
    }

    public void clearPendingDelayTask() {
        pendingDelayTask = null;
    }
}
