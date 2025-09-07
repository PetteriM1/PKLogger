package pklogger;

import cn.nukkit.Player;
import cn.nukkit.command.Command;
import cn.nukkit.command.CommandSender;
import cn.nukkit.event.EventHandler;
import cn.nukkit.event.EventPriority;
import cn.nukkit.event.Listener;
import cn.nukkit.event.player.PlayerLoginEvent;
import cn.nukkit.event.player.PlayerQuitEvent;
import cn.nukkit.event.server.DataPacketReceiveEvent;
import cn.nukkit.event.server.DataPacketSendEvent;
import cn.nukkit.plugin.PluginBase;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;

import java.util.*;

public class Main extends PluginBase implements Listener {

    private final Long2ObjectOpenHashMap<Logger> loggers = new Long2ObjectOpenHashMap<>();
    private final Set<String> loggedPlayers = new HashSet<>();

    @Override
    public void onEnable() {
        //noinspection ResultOfMethodCallIgnored
        getDataFolder().mkdir();
        getServer().getPluginManager().registerEvents(this, this);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 2) {
            String name = args[1].toLowerCase(Locale.ROOT);

            Player p = sender.getServer().getPlayerExact(name.replace("@s", sender.getName()));
            if (p == null) {
                sender.sendMessage("§7[PKLogger] §ePlayer is offline: " + name);
            } else {
                name = p.getName().toLowerCase(Locale.ROOT);
            }

            if (args[0].equals("on")) {
                if (loggedPlayers.add(name)) {
                    if (p != null) {
                        createLogger(p);
                    }
                    sender.sendMessage("§7[PKLogger] §aPacket logging enabled for " + name);
                } else {
                    sender.sendMessage("§7[PKLogger] §cPacket logging is already enabled for " + name);
                }
                return true;
            } else if (args[0].equals("off")) {
                if (loggedPlayers.remove(name)) {
                    if (p != null) {
                        removeLogger(p);
                    }
                    sender.sendMessage("§7[PKLogger] §aPacket logging disabled for " + name);
                } else {
                    sender.sendMessage("§7[PKLogger] §cPacket logging is already disabled for " + name);
                }
                return true;
            }
        }

        return false;
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void join(PlayerLoginEvent e) {
        if (loggedPlayers.contains(e.getPlayer().getName().toLowerCase(Locale.ROOT))) {
            createLogger(e.getPlayer());
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void quit(PlayerQuitEvent e) {
        removeLogger(e.getPlayer());
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void send(DataPacketSendEvent e) {
        Logger logger = loggers.get(e.getPlayer().getId());
        if (logger != null) {
            logger.print(true, e.getPacket());
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void receive(DataPacketReceiveEvent e) {
        Logger logger = loggers.get(e.getPlayer().getId());
        if (logger != null) {
            logger.print(false, e.getPacket());
        }
    }

    private void createLogger(Player p) {
        if (!loggers.containsKey(p.getId())) {
            getLogger().info("Starting packet logger for " + p.getName());
            loggers.put(p.getId(), new Logger(getDataFolder() + "/" + p.getName() + "-" + System.currentTimeMillis() + ".txt"));
        }
    }

    private void removeLogger(Player p) {
        Logger logger = loggers.remove(p.getId());
        if (logger != null) {
            getLogger().info("Stopping packet logger for " + p.getName());
            logger.shutdown();
        }
    }
}
