package dev.meowmayo.mmdungeons.utils;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;

import java.util.Collection;

public class DungeonUtils {
    public static Character getPlayerClass() {
        Minecraft mc = Minecraft.getInstance();

        if (mc.player == null || mc.getConnection() == null) return null;

        // tab list shenanigans
        String ign = mc.player.getName().getString();
        Collection<PlayerInfo> tabList = mc.getConnection().getListedOnlinePlayers();

        for (PlayerInfo networkPlayerInfo : tabList) {
            if (networkPlayerInfo.getTabListDisplayName() != null) {
                String line = ChatFormatting.stripFormatting(networkPlayerInfo.getTabListDisplayName().getString());
                if (line.contains(ign)) {
                    return line.charAt(line.indexOf('(')+1);
                }
            }
        }
        return null;
    }

    public static Character getPlayerClass(String ign) {
        Minecraft mc = Minecraft.getInstance();

        if (mc.player == null || mc.getConnection() == null) return null;

        Collection<PlayerInfo> tabList = mc.getConnection().getListedOnlinePlayers();

        for (PlayerInfo networkPlayerInfo : tabList) {
            if (networkPlayerInfo.getTabListDisplayName() != null) {
                String line = ChatFormatting.stripFormatting(networkPlayerInfo.getTabListDisplayName().getString());
                if (line.contains(ign)) {
                    return line.charAt(line.indexOf('(')+1);
                }
            }
        }
        return null;
    }

    public static String getDragonStatue(double x, double y, double z) {
        if (y < 14 || y > 19) return null;

        if (x >= 27 && x <= 32) {
            if (z > 55 && z < 64) {
                return "Red";
            }
            if (z > 90 && z < 99) {
                return "Green";
            }
        }

        if (x >= 76 && x <= 90) {
            if (z > 90 && z < 99) {
                return "Blue";
            }
            if (z > 48 && z < 63) {
                return "Orange";
            }
        }

        if (x >= 52 && x <= 60 && z >= 121 && z <= 128) {
            return "Purple";
        }

        return null;
    }

    public static String getDragonPrefix(String color) {
        return switch (color) {
            case "Red" -> "§c";
            case "Green" -> "§a";
            case "Blue" -> "§b";
            case "Orange" -> "§6";
            case "Purple" -> "§d";
            default -> "";
        };
    }
}
