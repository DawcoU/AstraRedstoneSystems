package pl.dawcou.astraRS.system;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import pl.dawcou.astraRS.AstraRS;
import pl.dawcou.astraRS.system.utils.BuildInfo;

public class NoticeManager {

    private final AstraRS plugin;

    public NoticeManager(AstraRS plugin) {
        this.plugin = plugin;
    }

    // --- POMOCNICZE METODY DO PREFIXU I JĘZYKA ---

    private String getLang() {
        return plugin.getLanguageManager().getLang();
    }

    private String getPrefix(CommandSender sender) {
        String rawPrefix = (sender instanceof ConsoleCommandSender) ? AstraRS.PREFIX2 : AstraRS.PREFIX;
        return plugin.getLanguageManager().parseToLegacy(rawPrefix);
    }

    private String getConsolePrefix() {
        return getPrefix(Bukkit.getConsoleSender());
    }

    // --- METODY POWIADOMIEŃ KOMEND I POMOCY ---

    public void sendHelp(CommandSender sender) {
        String p = getPrefix(sender) + " ";
        String lang = getLang().toLowerCase();

        String helpTitle = switch (lang) {
            case "pl" -> "AstraRedstoneSystems System Pomocy";
            case "de" -> "AstraRedstoneSystems Hilfesystem";
            case "es" -> "AstraRedstoneSystems Sistema de Ayuda";
            default -> "AstraRedstoneSystems Help System";
        };
        String versionLabel = switch (lang) {
            case "pl" -> "Wersja:";
            case "de" -> "Version:";
            case "es" -> "Versión:";
            default -> "Version:";
        };
        String authorLabel = switch (lang) {
            case "pl", "de", "es" -> "Autor:";
            default -> "Author:";
        };
        String playerCmds = switch (lang) {
            case "pl" -> "Komendy Gracza:";
            case "de" -> "Spieler-Befehle:";
            case "es" -> "Comandos de Jugador:";
            default -> "Player Commands:";
        };
        String gateSyntax = "<category> <type> [parameter]";
        String adminCmds = switch (lang) {
            case "pl" -> "Komendy Administracji:";
            case "de" -> "Admin-Befehle:";
            case "es" -> "Comandos de Administración:";
            default -> "Admin Commands:";
        };

        sender.sendMessage(p + "§b§l=== " + helpTitle + " ===");
        sender.sendMessage(p + "§7" + versionLabel + " §f" + plugin.getDescription().getVersion() + " §7| Build: §f#" + BuildInfo.getBuildNumber() + " §7| " + authorLabel + " §f" + BuildInfo.getAuthor());
        sender.sendMessage(p + " ");
        sender.sendMessage(p + "§e§l" + playerCmds);
        sender.sendMessage(p + " §f/gate " + gateSyntax);
        sender.sendMessage(p + " §f/ars help | /ars pomoc");
        sender.sendMessage(p + " §f/ars info");

        if (sender.hasPermission("astrars.upload")) {
            sender.sendMessage(p + " §f/ars upload <name.ars>");
        }

        if (sender.hasPermission("astrars.reload")) {
            sender.sendMessage(p + " ");
            sender.sendMessage(p + "§c§l" + adminCmds);
            sender.sendMessage(p + " §f/ars reload");
        }

        sender.sendMessage(p + "§b§l=================================");
    }

    // --- METODY POWIADOMIEŃ PLIKÓW I KONFIGURACJI ---

    public void sendConfigUpdateNotice() {
        String msg = switch (getLang().toLowerCase()) {
            case "pl" -> "§aZaktualizowano plik konfiguracyjny";
            case "de" -> "§aAktualisierte Konfigurationsdatei";
            case "es" -> "§aArchivo de configuración actualizado";
            default -> "§aUpdated configuration file";
        };
        Bukkit.getConsoleSender().sendMessage(getConsolePrefix() + " " + msg);
    }

    public void sendConfigErrorNotice(String error) {
        String msg = switch (getLang().toLowerCase()) {
            case "pl" -> "Błąd podczas zapisu pliku konfiguracyjnego. Błąd:";
            case "de" -> "Fehler beim Speichern der Konfigurationsdatei. Fehler:";
            case "es" -> "Error al guardar el archivo de configuración. Error:";
            default -> "Error while saving config. Error:";
        };
        plugin.getLogger().severe(msg + " " + error);
    }

    public void sendLangUpdateSuccess(String fileName) {
        String msg = switch (getLang().toLowerCase()) {
            case "pl" -> "§aZaktualizowano plik językowy:";
            case "de" -> "§aAktualisierte Sprachdatei:";
            case "es" -> "§aArchivo de idioma actualizado:";
            default -> "§aUpdated language file:";
        };
        Bukkit.getConsoleSender().sendMessage(getConsolePrefix() + " " + msg + " §e" + fileName);
    }

    public void sendLangUpdateError(String fileName, String error) {
        String msg = switch (getLang().toLowerCase()) {
            case "pl" -> "Nie udało się zaktualizować pliku językowego (" + fileName + "). Błąd:";
            case "de" -> "Sprachdatei konnte nicht aktualisiert werden (" + fileName + "). Fehler:";
            case "es" -> "Error al actualizar el archivo de idioma (" + fileName + "). Error:";
            default -> "Failed to update language file (" + fileName + "). Error:";
        };
        plugin.getLogger().severe(msg + " " + error);
    }

    // --- MIGRACJA ---

    public void sendMigrationNotice(String oldName, String newName) {
        String msg = switch (getLang().toLowerCase()) {
            case "pl" -> "§6Migracja: §f" + oldName + " §7-> §f" + newName + "...";
            case "de" -> "§6Migration: §f" + oldName + " §7-> §f" + newName + "...";
            case "es" -> "§6Migración: §f" + oldName + " §7-> §f" + newName + "...";
            default -> "§6Migration: §f" + oldName + " §7-> §f" + newName + "...";
        };
        Bukkit.getConsoleSender().sendMessage(getConsolePrefix() + " " + msg);
    }

    public void sendSuccessMigrationNotice(String name) {
        String msg = switch (getLang().toLowerCase()) {
            case "pl" -> "§aPlik/Sekcja §f" + name + " §azostała pomyślnie przeniesiona!";
            case "de" -> "§aDatei/Abschnitt §f" + name + " §awurde erfolgreich migriert!";
            case "es" -> "§a¡Archivo/Sección §f" + name + " §amigrado con éxito!";
            default -> "§aFile/Section §f" + name + " §ahas been successfully migrated!";
        };
        Bukkit.getConsoleSender().sendMessage(getConsolePrefix() + " " + msg);
    }

    public void sendErrorMigrationNotice(String action) {
        String msg = switch (getLang().toLowerCase()) {
            case "pl" -> "§cBłąd podczas migracji: §f" + action;
            case "de" -> "§cFehler bei der Migration: §f" + action;
            case "es" -> "§cError durante la migración: §f" + action;
            default -> "§cError during migration: §f" + action;
        };
        Bukkit.getConsoleSender().sendMessage(getConsolePrefix() + " " + msg);
    }

    // --- WIADOMOŚCI STARTOWE I KOŃCOWE ---

    public void sendStartupMessage() {
        String v = plugin.getDescription().getVersion();
        int build = BuildInfo.getBuildNumber();
        String lang = getLang().toLowerCase();

        String status;
        String versionLabel;
        String authorLabel;
        String review = switch (lang) {
            case "pl" -> {
                status = "§aWłączono";
                versionLabel = "§6Wersja: ";
                authorLabel = "§6Autor: §e";
                yield "§bElektrony w bramkach logicznych obudzone pomyślnie! >:)";
            }
            case "de" -> {
                status = "§aAktiviert";
                versionLabel = "§6Version: ";
                authorLabel = "§6Autor: §e";
                yield "§bElektronen in den Logikgattern erfolgreich aufgeweckt! >:)";
            }
            case "es" -> {
                status = "§aActivado";
                versionLabel = "§6Versión: ";
                authorLabel = "§6Autor: §e";
                yield "§b¡Electrones en las puertas lógicas despertados correctamente! >:)";
            }
            default -> {
                status = "§aEnabled";
                versionLabel = "§6Version: ";
                authorLabel = "§6Author: §e";
                yield "§bElectrons in logic gates successfully awakened! >:)";
            }
        };

        String prefix = getConsolePrefix();

        Bukkit.getConsoleSender().sendMessage("");
        Bukkit.getConsoleSender().sendMessage("§7------------ " + prefix + " §7------------");
        Bukkit.getConsoleSender().sendMessage(versionLabel + "§ev" + v + " §8(Build #" + build + ")");
        Bukkit.getConsoleSender().sendMessage(status);
        Bukkit.getConsoleSender().sendMessage(authorLabel + BuildInfo.getAuthor());
        Bukkit.getConsoleSender().sendMessage("");
        Bukkit.getConsoleSender().sendMessage(review);
        Bukkit.getConsoleSender().sendMessage("§7-------------------------------------------");
        Bukkit.getConsoleSender().sendMessage("");
    }

    public void sendShutdownMessage() {
        String v = plugin.getDescription().getVersion();
        int build = BuildInfo.getBuildNumber();
        String lang = getLang().toLowerCase();

        String status;
        String versionLabel;
        String farewell = switch (lang) {
            case "pl" -> {
                status = "§cWyłączono";
                versionLabel = "§6Wersja: ";
                yield "§eElektrony w bramkach logicznych uśpione...";
            }
            case "de" -> {
                status = "§cDeaktiviert";
                versionLabel = "§6Version: ";
                yield "§eElektronen in den Logikgattern schlafen...";
            }
            case "es" -> {
                status = "§cDesactivado";
                versionLabel = "§6Versión: ";
                yield "§eElectrones en las puertas lógicas dormidos...";
            }
            default -> {
                status = "§cDisabled";
                versionLabel = "§6Version: ";
                yield "§eElectrons in logic gates asleep...";
            }
        };

        String prefix = getConsolePrefix();

        Bukkit.getConsoleSender().sendMessage("");
        Bukkit.getConsoleSender().sendMessage("§7------------ " + prefix + " §7------------");
        Bukkit.getConsoleSender().sendMessage(versionLabel + "§ev" + v + " §8(Build #" + build + ")");
        Bukkit.getConsoleSender().sendMessage(status);
        Bukkit.getConsoleSender().sendMessage(farewell);
        Bukkit.getConsoleSender().sendMessage("§7-------------------------------------------");
        Bukkit.getConsoleSender().sendMessage("");
    }

    // --- METODY POWIADOMIEŃ WERSJI I AKTUALIZACJI ---

    public void sendLatestVersionNotice(CommandSender target) {
        String prefix = getPrefix(target);
        String msg = switch (getLang().toLowerCase()) {
            case "pl" ->
                    "§aAstraRedstoneSystems jest w najnowszej wersji §f(§ev" + plugin.getDescription().getVersion() + "§f)";
            case "de" ->
                    "§aAstraRedstoneSystems ist in der neuesten Version enthalten §f(§ev" + plugin.getDescription().getVersion() + "§f)";
            case "es" ->
                    "§aAstraRedstoneSystems está en la última versión §f(§ev" + plugin.getDescription().getVersion() + "§f)";
            default ->
                    "§aAstraRedstoneSystems is in the latest version §f(§ev" + plugin.getDescription().getVersion() + "§f)";
        };

        target.sendMessage(prefix + " " + msg);
    }

    public void sendExperimentalNotice(CommandSender target, String latestStable) {
        String lang = getLang().toLowerCase();
        String devTitle = switch (lang) {
            case "pl" -> "§bUżywasz eksperymentalnej wersji: §fv";
            case "de" -> "§bDu verwendest eine experimentelle Version: §fv";
            case "es" -> "§bEstás usando una versión experimental: §fv";
            default -> "§bYou are using an experimental version: §fv";
        };
        String warning = switch (lang) {
            case "pl" -> "§cUżywaj tylko dla testów! Kod jest w fazie rozwoju!";
            case "de" -> "§cNur für Testzwecke verwenden! Der Code befindet sich in der Entwicklung!";
            case "es" -> "§c¡Usa solo para pruebas! ¡El código está en desarrollo!";
            default -> "§cUse only for testing! The code is in development!";
        };
        String stableInfo = switch (lang) {
            case "pl" -> "§eNajnowsza stabilna wersja AstraRedstoneSystems: §fv";
            case "de" -> "§eNeueste stabile AstraRedstoneSystems-Version: §fv";
            case "es" -> "§eÚltima versión estable de AstraRedstoneSystems: §fv";
            default -> "§eLatest stable AstraRedstoneSystems version: §fv";
        };
        String download = switch (lang) {
            case "pl" -> "§aPobierz: ";
            case "de" -> "§aHerunterladen: ";
            case "es" -> "§aDescargar: ";
            default -> "§aDownload: ";
        };

        String prefix = getPrefix(target);

        target.sendMessage("");
        target.sendMessage("§7------------ " + prefix + " §7------------");
        target.sendMessage(devTitle + plugin.getDescription().getVersion());
        target.sendMessage(warning);
        target.sendMessage(stableInfo + latestStable);
        target.sendMessage(download + "§f§nhttps://modrinth.com/plugin/astraredstonesystems/version/" + latestStable);
        target.sendMessage("§7-------------------------------------------");
        target.sendMessage("");
    }

    public void sendVersionPreReleaseNotice(CommandSender target, String version) {
        String lang = getLang().toLowerCase();
        String title = switch (lang) {
            case "pl" -> "§6[Pre-Release] §eDostępna jest wersja testowa: §b" + version;
            case "de" -> "§6[Pre-Release] §eTestversion verfügbar: §b" + version;
            case "es" -> "§6[Pre-Release] §eVersión de prueba disponible: §b" + version;
            default -> "§6[Pre-Release] §eTest version available: §b" + version;
        };
        String info = switch (lang) {
            case "pl" -> "§cUwaga: Wersja wyłącznie do celów testowych! Może zawierać błędy.";
            case "de" -> "§cHinweis: Nur für Testzwecke! Kann Fehler enthalten.";
            case "es" -> "§cAviso: ¡Solo para fines de prueba! Puede contener errores.";
            default -> "§cNotice: For testing purposes only! May contain bugs.";
        };
        String download = switch (lang) {
            case "pl" -> "§aPobierz: ";
            case "de" -> "§aHerunterladen: ";
            case "es" -> "§aDescargar: ";
            default -> "§aDownload: ";
        };

        String prefix = getPrefix(target);

        target.sendMessage("");
        target.sendMessage("§7------------ " + prefix + " §7------------");
        target.sendMessage(title);
        target.sendMessage(info);
        target.sendMessage(download + "§f§nhttps://modrinth.com/plugin/astraredstonesystems/version/" + version);
        target.sendMessage("§7-------------------------------------------");
        target.sendMessage("");
    }

    public void sendVersionDevNotice(CommandSender target, String latestPublicVersion) {
        String lang = getLang().toLowerCase();
        String devTitle = switch (lang) {
            case "pl" -> "§bUżywasz nowszej wersji: §fv";
            case "de" -> "§bSie verwenden eine neuere Version: §fv";
            case "es" -> "§bEstás utilizando una versión más reciente: §fv";
            default -> "§bYou are using a newer version: §fv";
        };
        String publicInfo = switch (lang) {
            case "pl" -> "§eNajnowsza publiczna wersja AstraRedstoneSystems to: §fv";
            case "de" -> "§eDie neueste öffentliche Version von AstraRedstoneSystems ist: §fv";
            case "es" -> "§eLa última versión pública de AstraRedstoneSystems es: §fv";
            default -> "§eThe latest public version of AstraRedstoneSystems is: §fv";
        };
        String download = switch (lang) {
            case "pl" -> "§aPobierz: ";
            case "de" -> "§aHerunterladen: ";
            case "es" -> "§aDescargar: ";
            default -> "§aDownload: ";
        };

        String prefix = getPrefix(target);

        target.sendMessage("");
        target.sendMessage("§7------------ " + prefix + " §7------------");
        target.sendMessage(devTitle + plugin.getDescription().getVersion());
        target.sendMessage(publicInfo + latestPublicVersion);
        target.sendMessage(download + "§f§nhttps://modrinth.com/plugin/astraredstonesystems/version/" + latestPublicVersion);
        target.sendMessage("§7-------------------------------------------");
        target.sendMessage("");
    }

    public void sendStableReleaseNotice(CommandSender target, String version) {
        String lang = getLang().toLowerCase();
        String title = switch (lang) {
            case "pl" -> "§aDostępna jest stabilna wersja AstraRedstoneSystems: §f";
            case "de" -> "§aEine stabile AstraRedstoneSystems-Version ist verfügbar: §f";
            case "es" -> "§aYa está disponible una versión estable de AstraRedstoneSystems: §f";
            default -> "§aA stable AstraRedstoneSystems release is available: §f";
        };
        String info = switch (lang) {
            case "pl" -> "§7Zalecana aktualizacja z wersji testowej.";
            case "de" -> "§7Ein Update von der Testversion wird empfohlen.";
            case "es" -> "§7Se recomienda actualizar desde la versión de prueba.";
            default -> "§7Updating from the test version is recommended.";
        };
        String download = switch (lang) {
            case "pl" -> "§aPobierz: ";
            case "de" -> "§aHerunterladen: ";
            case "es" -> "§aDescargar: ";
            default -> "§aDownload: ";
        };

        String prefix = getPrefix(target);

        target.sendMessage("");
        target.sendMessage("§7------------ " + prefix + " §7------------");
        target.sendMessage(title + version);
        target.sendMessage(info);
        target.sendMessage(download + "§f§nhttps://modrinth.com/plugin/astraredstonesystems/version/" + version);
        target.sendMessage("§7-------------------------------------------");
        target.sendMessage("");
    }

    public void sendMajorUpdateNotice(CommandSender target, String version) {
        String lang = getLang().toLowerCase();
        String title;
        String download = switch (lang) {
            case "pl" -> {
                title = "§cDostępna jest WIELKA aktualizacja AstraRedstoneSystems: §fv";
                yield "§aPobierz: ";
            }
            case "de" -> {
                title = "§cEin GROSSES AstraRedstoneSystems-Update ist verfügbar: §fv";
                yield "§aHerunterladen: ";
            }
            case "es" -> {
                title = "§cUna actualización MAYOR de AstraRedstoneSystems está disponible: §fv";
                yield "§aDescargar: ";
            }
            default -> {
                title = "§cA MAJOR AstraRedstoneSystems update is available: §fv";
                yield "§aDownload: ";
            }
        };

        String prefix = getPrefix(target);

        target.sendMessage("");
        target.sendMessage("§7------------ " + prefix + " §7------------");
        target.sendMessage(title + version);
        target.sendMessage(download + "§f§nhttps://modrinth.com/plugin/astraredstonesystems/version/" + version);
        target.sendMessage("§7-------------------------------------------");
        target.sendMessage("");
    }

    public void sendMinorUpdateNotice(CommandSender target, String version) {
        String lang = getLang().toLowerCase();
        String title;
        String download = switch (lang) {
            case "pl" -> {
                title = "§eDostępna jest nowa aktualizacja AstraRedstoneSystems: §fv";
                yield "§aPobierz: ";
            }
            case "de" -> {
                title = "§eEin neues AstraRedstoneSystems-Update ist verfügbar: §fv";
                yield "§aHerunterladen: ";
            }
            case "es" -> {
                title = "§eUna nueva actualización de AstraRedstoneSystems está disponible: §fv";
                yield "§aDescargar: ";
            }
            default -> {
                title = "§eA new AstraRedstoneSystems update is available: §fv";
                yield "§aDownload: ";
            }
        };

        String prefix = getPrefix(target);

        target.sendMessage("");
        target.sendMessage("§7------------ " + prefix + " §7------------");
        target.sendMessage(title + version);
        target.sendMessage(download + "§f§nhttps://modrinth.com/plugin/astraredstonesystems/version/" + version);
        target.sendMessage("§7-------------------------------------------");
        target.sendMessage("");
    }

    public void sendPatchUpdateNotice(CommandSender target, String version) {
        String lang = getLang().toLowerCase();
        String title;
        String download = switch (lang) {
            case "pl" -> {
                title = "§bDostępna jest mała aktualizacja AstraRedstoneSystems: §fv";
                yield "§aPobierz: ";
            }
            case "de" -> {
                title = "§bEin kleineres AstraRedstoneSystems-Update ist verfügbar: §fv";
                yield "§aHerunterladen: ";
            }
            case "es" -> {
                title = "§bUna pequeña actualización de AstraRedstoneSystems está disponible: §fv";
                yield "§aDescargar: ";
            }
            default -> {
                title = "§bA minor AstraRedstoneSystems update is available: §fv";
                yield "§aDownload: ";
            }
        };

        String prefix = getPrefix(target);

        target.sendMessage("");
        target.sendMessage("§7------------ " + prefix + " §7------------");
        target.sendMessage(title + version);
        target.sendMessage(download + "§f§nhttps://modrinth.com/plugin/astraredstonesystems/version/" + version);
        target.sendMessage("§7-------------------------------------------");
        target.sendMessage("");
    }

    public void sendUpdateCheckError() {
        String msg = switch (getLang().toLowerCase()) {
            case "pl" -> "Nie udało się sprawdzić aktualizacji";
            case "de" -> "Fehler beim Überprüfen auf Updates";
            case "es" -> "Error al buscar actualizaciones";
            default -> "Failed to check for updates";
        };
        plugin.getLogger().warning(msg);
    }
}
