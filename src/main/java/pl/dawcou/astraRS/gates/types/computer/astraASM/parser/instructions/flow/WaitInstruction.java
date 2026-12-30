package pl.dawcou.astraRS.gates.types.computer.astraASM.parser.instructions.flow;

import org.bukkit.scheduler.BukkitRunnable;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.AssemblyInstruction;
import pl.dawcou.astraRS.gates.types.computer.astraASM.runtime.ExecutionContext;
import pl.dawcou.astraRS.system.SchedulerManager;

public class WaitInstruction implements AssemblyInstruction {

    private final long ticks;

    private boolean started;
    private boolean finished;

    private SchedulerManager.Task task;

    public WaitInstruction(long ticks) {
        this.ticks = ticks;
    }

    @Override
    public void execute(ExecutionContext context) {
        if (finished) return;

        if (started) {
            context.setWaitingForReply(true);
            return;
        }

        started = true;
        context.setWaitingForReply(true);

        task = context.getPlugin().getSchedulerManager().runSyncLater(
                new BukkitRunnable() {
                    @Override
                    public void run() {
                        finished = true;
                        context.setWaitingForReply(false);
                        context.clearPendingDelayTask();
                    }
                },
                ticks
        );

        context.setPendingDelayTask(task);
    }
}