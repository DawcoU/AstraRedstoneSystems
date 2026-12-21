package pl.dawcou.astrars.commands;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import pl.dawcou.astrars.AstraRS;
import pl.dawcou.astrars.gates.types.computer.components.ROMGate;
import pl.dawcou.astrars.system.SoundManager;
import pl.dawcou.astrars.system.utils.BuildInfo;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

public class AstraRSCommand implements CommandExecutor, TabCompleter {

    private final AstraRS plugin;
    private final ROMGate romGate;

    public AstraRSCommand(AstraRS plugin) {
        this.plugin = plugin;
        this.romGate = new ROMGate(plugin);
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        Player player = sender instanceof Player p ? p : null;

        if (args.length == 0 || (args.length == 1 &&
                (args[0].equalsIgnoreCase("help") || args[0].equalsIgnoreCase("pomoc")))) {

            plugin.getNoticeManager().sendHelp(sender);

            plugin.getSoundManager().playSound(player, SoundManager.SoundType.SUCCESS);
            return true;
        }

        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            if (player != null && !player.hasPermission("astrars.reload")) {
                player.sendMessage(plugin.getLanguageManager().getWithPrefix("general.no-permission"));
                plugin.getSoundManager().playSound(player, SoundManager.SoundType.FAIL);
                return true;
            }

            plugin.reload();
            sender.sendMessage(plugin.getLanguageManager().getWithPrefix("general.reload-success"));

            plugin.getSoundManager().playSound(player, SoundManager.SoundType.SUCCESS);
            return true;
        }

        if (args.length == 1 && args[0].equalsIgnoreCase("info")) {
            String prefix = sender instanceof org.bukkit.command.ConsoleCommandSender
                    ? AstraRS.PREFIX2 : AstraRS.PREFIX;
            int build = BuildInfo.getBuildNumber();

            sender.sendMessage("§7------------ " + plugin.getLanguageManager().parseToLegacy(prefix) + " §7----------");
            sender.sendMessage("§aPlugin created by: §e" + BuildInfo.getAuthor());
            sender.sendMessage("§aPlugin version: §ev" + plugin.getDescription().getVersion());
            sender.sendMessage("§aPlugin build: §e#" + build);
            sender.sendMessage("");
            sender.sendMessage("§6Copyright © 2026-2027 " + BuildInfo.getAuthor());
            sender.sendMessage("§7Licensed under the GNU General Public License v3.0");
            sender.sendMessage("§7-----------------------");


            plugin.getSoundManager().playSound(player, SoundManager.SoundType.SUCCESS);
            return true;
        }

        if (args.length == 1 && args[0].equalsIgnoreCase("update")) {
            if (player != null && !player.hasPermission("astrars.update")) {
                player.sendMessage(plugin.getLanguageManager().getWithPrefix("general.no-permission"));
                plugin.getSoundManager().playSound(player, SoundManager.SoundType.FAIL);
                return true;
            }

            plugin.getAutoUpdater().checkAndDownload(sender);

            plugin.getSoundManager().playSound(player, SoundManager.SoundType.SUCCESS);
            return true;
        }

        if (args[0].equalsIgnoreCase("upload")) {
            if (player == null) {
                sender.sendMessage(plugin.getLanguageManager().getWithPrefix("general.only-players"));
                return true;
            }

            if (!player.hasPermission("astrars.upload")) {
                player.sendMessage(plugin.getLanguageManager().getWithPrefix("general.no-permission"));
                plugin.getSoundManager().playSound(player, SoundManager.SoundType.FAIL);
                return true;
            }

            if (args.length != 2) {
                player.sendMessage(plugin.getLanguageManager().getWithPrefix("computer.upload.usage"));
                plugin.getSoundManager().playSound(player, SoundManager.SoundType.FAIL);
                return true;
            }

            boolean success = romGate.uploadProgram(player, args[1]);

            plugin.getSoundManager().playSound(player,
                    success ? SoundManager.SoundType.SUCCESS : SoundManager.SoundType.FAIL);
            return true;
        }

        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        List<String> hints = new ArrayList<>();

        if (!command.getName().equalsIgnoreCase("astraredstonesystems")
                && !command.getName().equalsIgnoreCase("ars")) {
            return hints;
        }

        if (sender instanceof Player player) {
            boolean hasReload = player.hasPermission("astrars.reload");
            boolean hasUpdate = player.hasPermission("astrars.update");
            boolean hasUpload = player.hasPermission("astrars.upload");

            if (!hasReload && !hasUpdate && !hasUpload) {
                return hints;
            }

            if (args.length == 1) {
                List<String> available = new ArrayList<>();

                available.add("help");
                available.add("info");

                if (hasReload) available.add("reload");
                if (hasUpdate) available.add("update");
                if (hasUpload) available.add("upload");

                available.stream()
                        .filter(value -> value.toLowerCase(Locale.ROOT).startsWith(args[0].toLowerCase(Locale.ROOT)))
                        .forEach(hints::add);
            }

            if (args.length == 2 && args[0].equalsIgnoreCase("upload") && hasUpload) {
                Path scriptsFolder = romGate.getScriptsFolder();

                try (Stream<Path> files = Files.list(scriptsFolder)) {
                    files.filter(Files::isRegularFile)
                            .map(path -> path.getFileName().toString())
                            .filter(name -> name.toLowerCase(Locale.ROOT).endsWith(".ars"))
                            .filter(name -> name.toLowerCase(Locale.ROOT)
                                    .startsWith(args[1].toLowerCase(Locale.ROOT)))
                            .forEach(hints::add);
                } catch (IOException ignored) {
                    // Brak podpowiedzi, jeśli folderu nie można odczytać.
                }
            }
        }

        return hints;
    }
}