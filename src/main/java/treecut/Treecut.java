package treecut;

import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

public class Treecut extends JavaPlugin implements Listener, CommandExecutor {

    private final String BOOK_NAME = "§e§l[벌목 인챈트북]";
    private final String LORE_PREFIX = "§b벌목 레벨 : ";

    @Override
    public void onEnable() {
        // 이벤트와 명령어 등록
        getServer().getPluginManager().registerEvents(this, this);
        if (getCommand("treecut") != null) {
            getCommand("treecut").setExecutor(this);
        }
        getLogger().info("Treecut 플러그인이 활성화되었습니다. (OP 전용)");
    }

    // [명령어 로직] /treecut <레벨> - OP만 가능
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("콘솔에서는 사용할 수 없는 명령어입니다.");
            return true;
        }

        // OP 권한 체크
        if (!player.hasPermission("treecut.admin")) {
            player.sendMessage("§c[!] 관리자만 이 명령어를 사용할 수 있습니다.");
            return true;
        }

        if (args.length < 1) {
            player.sendMessage("§c[!] 사용법: /" + label + " <1~3>");
            return true;
        }

        try {
            int level = Integer.parseInt(args[0]);
            if (level < 1 || level > 3) {
                player.sendMessage("§c[!] 레벨은 1~3 사이여야 합니다.");
                return true;
            }
            player.getInventory().addItem(createEnchantBook(level));
            player.sendMessage("§a[!] 벌목 인챈트북 " + level + "레벨을 지급했습니다.");
        } catch (NumberFormatException e) {
            player.sendMessage("§c[!] 숫자를 입력해주세요.");
        }
        return true;
    }

    private ItemStack createEnchantBook(int level) {
        ItemStack book = new ItemStack(Material.ENCHANTED_BOOK);
        ItemMeta meta = book.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(BOOK_NAME);
            List<String> lore = new ArrayList<>();
            lore.add("§f도끼 위에 올리고 우클릭하여 적용하세요.");
            lore.add(LORE_PREFIX + level);
            meta.setLore(lore);
            book.setItemMeta(meta);
        }
        return book;
    }

    // [적용 로직] 인벤토리에서 책 우클릭 적용
    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (event.getAction() != InventoryAction.SWAP_WITH_CURSOR) return;

        ItemStack book = event.getCursor();
        ItemStack tool = event.getCurrentItem();

        if (book == null || tool == null || book.getType() == Material.AIR) return;
        if (!book.hasItemMeta() || !book.getItemMeta().getDisplayName().equals(BOOK_NAME)) return;

        if (!tool.getType().name().contains("_AXE")) {
            event.getWhoClicked().sendMessage("§c[!] 벌목북은 도끼에만 적용할 수 있습니다.");
            return;
        }

        int level = 0;
        List<String> bookLore = book.getItemMeta().getLore();
        if (bookLore != null) {
            for (String line : bookLore) {
                if (line.contains(LORE_PREFIX)) {
                    level = Integer.parseInt(line.replace(LORE_PREFIX, ""));
                    break;
                }
            }
        }

        if (level == 0) return;

        ItemMeta toolMeta = tool.getItemMeta();
        if (toolMeta != null) {
            List<String> toolLore = toolMeta.hasLore() ? toolMeta.getLore() : new ArrayList<>();
            toolLore.removeIf(line -> line.contains(LORE_PREFIX));
            toolLore.add(LORE_PREFIX + level);
            toolMeta.setLore(toolLore);
            tool.setItemMeta(toolMeta);

            event.setCancelled(true);
            event.setCursor(null);
            Player player = (Player) event.getWhoClicked();
            player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_USE, 1.0f, 1.0f);
            player.sendMessage("§a[!] 도끼에 벌목 " + level + "레벨이 적용되었습니다!");
        }
    }

    // [벌목 로직] 15, 20, 25% 확률
    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        ItemStack item = event.getPlayer().getInventory().getItemInMainHand();
        if (!item.hasItemMeta() || item.getItemMeta().getLore() == null) return;

        int level = 0;
        for (String line : item.getItemMeta().getLore()) {
            if (line.contains(LORE_PREFIX)) {
                level = Integer.parseInt(line.replace(LORE_PREFIX, ""));
                break;
            }
        }

        if (level > 0 && isLog(event.getBlock().getType())) {
            double chance = (15 + (level - 1) * 5) / 100.0;
            if (Math.random() <= chance) {
                breakTree(event.getBlock(), 0);
            }
        }
    }

    private void breakTree(Block block, int depth) {
        if (depth > 80 || !isLog(block.getType())) return;
        block.breakNaturally();
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                for (int z = -1; z <= 1; z++) {
                    if (x == 0 && y == 0 && z == 0) continue;
                    breakTree(block.getRelative(x, y, z), depth + 1);
                }
            }
        }
    }

    private boolean isLog(Material material) {
        String name = material.name();
        return name.contains("LOG") || name.contains("WOOD") || name.contains("STEM") || name.contains("HYPHAE");
    }
}