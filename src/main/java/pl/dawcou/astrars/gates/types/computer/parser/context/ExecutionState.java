package pl.dawcou.astrars.gates.types.computer.parser.context;

public class ExecutionState {

    private boolean waitingForReply;
    private String executionError;

    public boolean isWaitingForReply() {
        return waitingForReply;
    }

    public void setWaitingForReply(boolean waitingForReply) {
        this.waitingForReply = waitingForReply;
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
}
