package pl.dawcou.astraRS;

import net.kyori.adventure.platform.bukkit.BukkitAudiences;
import org.bstats.bukkit.Metrics;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.plugin.java.JavaPlugin;

import pl.dawcou.astraRS.commands.AstraRSCommand;
import pl.dawcou.astraRS.commands.GateCommand;
import pl.dawcou.astraRS.gates.gui.GateGUI;
import pl.dawcou.astraRS.gates.listener.GateListeners;
import pl.dawcou.astraRS.file.converters.MigrationManager;
import pl.dawcou.astraRS.file.FilesUpdater;
import pl.dawcou.astraRS.file.GateDataManager;
import pl.dawcou.astraRS.gates.types.basic.BasicGates;
import pl.dawcou.astraRS.gates.types.bool.BooleanGates;
import pl.dawcou.astraRS.gates.types.computer.ComputerGates;
import pl.dawcou.astraRS.gates.types.computer.astraASM.device.DeviceRegistry;
import pl.dawcou.astraRS.gates.types.computer.astraASM.packet.PacketManager;
import pl.dawcou.astraRS.gates.types.computer.components.KeyboardGate;
import pl.dawcou.astraRS.gates.types.data.DataGates;
import pl.dawcou.astraRS.gates.types.memory.MemoryGates;
import pl.dawcou.astraRS.gates.types.number.NumberGates;
import pl.dawcou.astraRS.gates.types.space.SpaceGates;
import pl.dawcou.astraRS.gates.types.string.StringGates;
import pl.dawcou.astraRS.gates.types.time.TimeGates;
import pl.dawcou.astraRS.listeners.GateCleanupListeners;
import pl.dawcou.astraRS.listeners.PlayerListeners;
import pl.dawcou.astraRS.system.*;
import pl.dawcou.astraRS.gates.data.GateValidator;
import pl.dawcou.astraRS.system.updater.AutoUpdater;
import pl.dawcou.astraRS.system.updater.UpdateChecker;
import pl.dawcou.astraRS.worldedit.WorldEditGateIntegration;

import java.util.concurrent.TimeUnit;

public class AstraRS extends JavaPlugin {

    public static final String PREFIX = "<#3277e6>[</#3277e6><gradient:#FFFFFF:#FFC2C2:#FF7272:#FF0000>AstraRS</gradient><#3277e6>]</#3277e6>";
    public static final String PREFIX2 = "§9[§fAstra§4RS§9]";
    public static final String DEBUG_PREFIX = PREFIX2 + " §b[§eDebug§b] ";

    private boolean textDisplaySupported;
    public boolean isTextDisplaySupported() { return textDisplaySupported; }

    private static AstraRS instance;
    private BukkitAudiences adventure;

    private boolean debugEnabled;

    private GateDataManager gateDataManager;

    private GateValidator gateValidator;

    private BasicGates basicGates;
    private MemoryGates memoryGates;
    private TimeGates timeGates;
    private NumberGates numberGates;
    private BooleanGates booleanGates;
    private StringGates stringGates;
    private DataGates dataGates;
    private SpaceGates spaceGates;

    private ComputerGates computerGates;

    private DeviceRegistry deviceRegistry;
    private PacketManager packetManager;

    private GateGUI gateGUI;

    // ----------------------------------------------------------------------------------------------------
    // MANAGEROWIE SYSTEMOWI I DANYCH
    // ----------------------------------------------------------------------------------------------------

    private SchedulerManager schedulerManager;
    private SoundManager soundManager;
    private LanguageManager languageManager;
    private NoticeManager noticeManager;
    private FilesUpdater filesUpdater;
    private UpdateChecker updateChecker;
    private AutoUpdater autoUpdater;

    // ----------------------------------------------------------------------------------------------------
    // GETTERY - SYSTEMOWE I GŁÓWNE
    // ----------------------------------------------------------------------------------------------------

    public static AstraRS getInstance() { return instance; }
    public BukkitAudiences getAdventure() { return adventure; }
    public boolean isDebugEnabled() { return debugEnabled; }

    public SchedulerManager getSchedulerManager() { return schedulerManager; }
    public SoundManager getSoundManager() { return soundManager; }

    public LanguageManager getLanguageManager() {
        return languageManager;
    }
    public NoticeManager getNoticeManager() {
        return noticeManager;
    }

    public UpdateChecker getUpdateChecker() { return updateChecker; }
    public AutoUpdater getAutoUpdater() { return autoUpdater; }

    public GateDataManager getGateDataManager() {
        return gateDataManager;
    }

    // ----------------------------------------------------------------------------------------------------
    // GETTERY - NARZĘDZIOWE
    // ----------------------------------------------------------------------------------------------------

    public DeviceRegistry getDeviceRegistry() { return deviceRegistry; }
    public PacketManager getPacketManager() { return packetManager; }

    public KeyboardGate getKeyboardGate() { return computerGates.getKeyboardGate(); }

    public void reloadCpu(String key) { computerGates.reloadCpu(key); }
    public void removeCpu(String key) { computerGates.removeCpu(key); }

    public ComputerGates getComputerGates() { return computerGates; }

    public GateGUI getGateGUI() { return gateGUI; }

    private boolean checkTextDisplaySupport() {
        try {
            Class.forName("org.bukkit.entity.TextDisplay", false, Bukkit.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    @Override
    public void onEnable() {
        textDisplaySupported = checkTextDisplaySupport();

        if (!textDisplaySupported) {
            getLogger().warning("TextDisplay is not available on this Minecraft version.");
            getLogger().warning("DISPLAY gates will be unavailable.");
        }

        instance = this;

        // 1. Podstawowe narzędzia
        adventure = BukkitAudiences.create(this);
        saveDefaultConfig();

        int pluginId = 31505;
        Metrics metrics = new Metrics(this, pluginId);

        schedulerManager = new SchedulerManager(this);
        soundManager = new SoundManager(this);

        // 2. Menedżer języka i jego natychmiastowy BOOTSTRAP
        languageManager = new LanguageManager(this);
        languageManager.bootstrap();

        // 3. NoticeManager
        noticeManager = new NoticeManager(this);

        // 4. Migracje i aktualizacje plików
        new MigrationManager(this).migrate();

        updateChecker = new UpdateChecker(this, "6PT3nWjN");
        autoUpdater = new AutoUpdater(this, "6PT3nWjN");

        filesUpdater = new FilesUpdater(this);
        filesUpdater.check();

        // 5. Pełne przeładowanie języka
        languageManager.reload();

        // 6. Menedżery danych i logiki bramek
        gateValidator = new GateValidator();
        gateDataManager = new GateDataManager(this);
        gateDataManager.load();

        deviceRegistry = new DeviceRegistry(gateDataManager);
        packetManager = new PacketManager(deviceRegistry);

        WorldEditGateIntegration worldEditIntegration = new WorldEditGateIntegration(this, gateDataManager);

        getServer().getPluginManager().registerEvents(worldEditIntegration, this);

        basicGates = new BasicGates(this, gateValidator);
        memoryGates = new MemoryGates(this, gateValidator);
        timeGates = new TimeGates(this, gateValidator);
        numberGates = new NumberGates(this, gateValidator);
        booleanGates = new BooleanGates(this, gateValidator);
        stringGates = new StringGates(this, gateValidator);
        dataGates = new DataGates(this, gateValidator);
        spaceGates = new SpaceGates(this, gateValidator);

        computerGates = new ComputerGates(this, gateValidator);

        gateGUI = new GateGUI(this);

        // 7. Komendy i selekcje
        AstraRSCommand astraRSCommand = new AstraRSCommand(this);
        GateCommand gateCommand = new GateCommand(this);

        debugEnabled = getConfig().getBoolean("settings.debug-mode", false);

        // Rejestrujemy eventy
        org.bukkit.plugin.PluginManager pm = getServer().getPluginManager();

        pm.registerEvents(new GateListeners(this), this);
        pm.registerEvents(new GateCleanupListeners(this), this);
        pm.registerEvents(new PlayerListeners(this), this);
        pm.registerEvents(new GateGUI(this), this);
        pm.registerEvents(computerGates.getKeyboardGate(), this);

        registerCommand("bramka", gateCommand, gateCommand);
        registerCommand("astraredstonesystems", astraRSCommand, astraRSCommand);

        // Pętla bramek - synchronicznie co 1 tick
        schedulerManager.runSyncRepeating(() -> {
            basicGates.runBasicGates();
            memoryGates.runMemoryGates();
            timeGates.runTimeGates();
            spaceGates.runSpaceGates();

            numberGates.runNumberGates();
            stringGates.runStringGates();
            booleanGates.runBooleanGates();

            dataGates.runDataGates();

            computerGates.runComputerGates();
        }, 1L, 1L);

        // Zapis bramek — asynchronicznie co 5 minut
        schedulerManager.runAsyncRepeating(this::saveGates, 5, 5, TimeUnit.MINUTES);

        // LOGO STARTOWE
        noticeManager.sendStartupMessage();

        // Sprawdzanie aktualizacji
        if (getConfig().getBoolean("settings.update.check-updates", true)) {
            updateChecker.checkForUpdates(Bukkit.getConsoleSender());
        }
    }

    @Override
    public void onDisable() {
        if (packetManager != null) packetManager.clearAll();

        saveGates();

        if (languageManager != null) {
            languageManager.printMissingKeys();
        }

        if (noticeManager != null) {
            noticeManager.sendShutdownMessage();
        }
    }

    public void reload() {
        reloadConfig();

        debugEnabled = getConfig().getBoolean("settings.debug.enabled", false);

        languageManager.reload();

        gateDataManager.load();
    }

    public void saveGates() {
        if (gateDataManager != null) {
            gateDataManager.save();
        }
    }

    private void registerCommand(String name, CommandExecutor executor) {
        PluginCommand cmd = getCommand(name);
        if (cmd != null) {
            cmd.setExecutor(executor);
        }
    }

    private void registerCommand(String name, CommandExecutor executor, TabCompleter completer) {
        PluginCommand cmd = getCommand(name);
        if (cmd != null) {
            cmd.setExecutor(executor);
            cmd.setTabCompleter(completer);
        }
    }
}
