package com.szystudio.commandblockmanager;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.CommandBlock;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;

import java.util.*;

public final class CommandBlockManager extends JavaPlugin implements Listener {

    private static final String MAIN_MENU_TITLE = "§6命令方块管理器 §8[CBM]";
    private static final String EDIT_MENU_TITLE = "§6编辑命令方块 §8[远程]";
    // 仅存储「正在编辑命令」的玩家（不是打开编辑菜单就算，而是点击了编辑按钮后）
    private final Map<Player, CommandBlock> editingCommandPlayer = new HashMap<>();
    private final Map<Player, Integer> playerPage = new HashMap<>();
    private static final int ITEMS_PER_PAGE = 45;

    @Override
    public void onEnable() {
        getServer().getPluginManager().registerEvents(this, this);
        Objects.requireNonNull(getCommand("cbm")).setExecutor(this);
        getLogger().info("CommandBlockManager 插件已成功启用！");
    }

    @Override
    public void onDisable() {
        getLogger().info("CommandBlockManager 插件已禁用！");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§c仅玩家可使用此指令！");
            return true;
        }

        if (!player.hasPermission("cbm.use")) {
            player.sendMessage("§c你没有使用此指令的权限！");
            return true;
        }

        playerPage.put(player, 1);
        openMainMenu(player);
        return true;
    }

    private void openMainMenu(Player player) {
        List<CommandBlock> allCommandBlocks = getAllCommandBlocks();
        int currentPage = playerPage.getOrDefault(player, 1);
        int totalPages = (int) Math.ceil((double) allCommandBlocks.size() / ITEMS_PER_PAGE);

        if (currentPage < 1) currentPage = 1;
        if (currentPage > totalPages && totalPages > 0) currentPage = totalPages;
        playerPage.put(player, currentPage);

        Inventory menu = Bukkit.createInventory(null, 54, MAIN_MENU_TITLE);

        if (!allCommandBlocks.isEmpty()) {
            int start = (currentPage - 1) * ITEMS_PER_PAGE;
            int end = Math.min(start + ITEMS_PER_PAGE, allCommandBlocks.size());
            List<CommandBlock> pageList = allCommandBlocks.subList(start, end);

            for (CommandBlock cb : pageList) {
                ItemStack item = new ItemStack(Material.COMMAND_BLOCK);
                ItemMeta meta = item.getItemMeta();
                if (meta != null) {
                    String loc = cb.getX() + ", " + cb.getY() + ", " + cb.getZ();
                    meta.setDisplayName("§e命令方块 §8| §7" + cb.getWorld().getName() + " §8- §7" + loc);
                    List<String> lore = new ArrayList<>();
                    lore.add("§7命令: §f" + cb.getCommand());
                    lore.add("");
                    lore.add("§6左键: §7传送");
                    lore.add("§6右键: §7编辑");
                    meta.setLore(lore);
                    item.setItemMeta(meta);
                }
                menu.addItem(item);
            }
        }

        // 删除所有按钮
        ItemStack deleteAll = new ItemStack(Material.BARRIER);
        ItemMeta deleteMeta = deleteAll.getItemMeta();
        if (deleteMeta != null) {
            deleteMeta.setDisplayName("§4删除所有命令方块");
            deleteMeta.setLore(Collections.singletonList("§c警告: 不可恢复！"));
            deleteAll.setItemMeta(deleteMeta);
        }
        menu.setItem(45, deleteAll);

        // 上一页
        ItemStack prevPage = new ItemStack(Material.ARROW);
        ItemMeta prevMeta = prevPage.getItemMeta();
        if (prevMeta != null) {
            prevMeta.setDisplayName(currentPage <= 1 ? "§7上一页" : "§a上一页");
            prevPage.setItemMeta(prevMeta);
        }
        menu.setItem(49, prevPage);

        // 页码提示
        ItemStack pageInfo = new ItemStack(Material.PAPER);
        ItemMeta pageMeta = pageInfo.getItemMeta();
        if (pageMeta != null) {
            pageMeta.setDisplayName("§e第 " + currentPage + " 页 / 共 " + totalPages + " 页");
            pageMeta.setLore(Collections.singletonList("§7总数: §f" + allCommandBlocks.size()));
            pageInfo.setItemMeta(pageMeta);
        }
        menu.setItem(50, pageInfo);

        // 下一页
        ItemStack nextPage = new ItemStack(Material.ARROW);
        ItemMeta nextMeta = nextPage.getItemMeta();
        if (nextMeta != null) {
            nextMeta.setDisplayName(currentPage >= totalPages || totalPages == 0 ? "§7下一页" : "§a下一页");
            nextPage.setItemMeta(nextMeta);
        }
        menu.setItem(51, nextPage);

        // 刷新
        ItemStack refresh = new ItemStack(Material.STRUCTURE_VOID);
        ItemMeta refreshMeta = refresh.getItemMeta();
        if (refreshMeta != null) {
            refreshMeta.setDisplayName("§e刷新列表");
            refresh.setItemMeta(refreshMeta);
        }
        menu.setItem(52, refresh);

        // 关闭
        ItemStack close = new ItemStack(Material.BLACK_STAINED_GLASS_PANE);
        ItemMeta closeMeta = close.getItemMeta();
        if (closeMeta != null) {
            closeMeta.setDisplayName("§7关闭");
            close.setItemMeta(closeMeta);
        }
        menu.setItem(53, close);

        player.openInventory(menu);
    }

    private void openEditMenu(Player player, CommandBlock cb) {
        Inventory menu = Bukkit.createInventory(null, 9, EDIT_MENU_TITLE);

        // 显示当前命令
        ItemStack currentCmd = new ItemStack(Material.PAPER);
        ItemMeta cmdMeta = currentCmd.getItemMeta();
        if (cmdMeta != null) {
            cmdMeta.setDisplayName("§e当前命令:");
            cmdMeta.setLore(Collections.singletonList("§f" + cb.getCommand()));
            currentCmd.setItemMeta(cmdMeta);
        }
        menu.setItem(0, currentCmd);

        // 删除此命令方块
        ItemStack delete = new ItemStack(Material.BARRIER);
        ItemMeta deleteMeta = delete.getItemMeta();
        if (deleteMeta != null) {
            deleteMeta.setDisplayName("§4删除此命令方块");
            deleteMeta.setLore(Collections.singletonList("§c不可恢复"));
            delete.setItemMeta(deleteMeta);
        }
        menu.setItem(1, delete);

        // 传送
        ItemStack tp = new ItemStack(Material.ENDER_PEARL);
        ItemMeta tpMeta = tp.getItemMeta();
        if (tpMeta != null) {
            tpMeta.setDisplayName("§6传送至命令方块");
            tp.setItemMeta(tpMeta);
        }
        menu.setItem(2, tp);

        // 编辑命令（点击后才标记为编辑状态）
        ItemStack edit = new ItemStack(Material.WRITABLE_BOOK);
        ItemMeta editMeta = edit.getItemMeta();
        if (editMeta != null) {
            editMeta.setDisplayName("§d编辑命令内容");
            editMeta.setLore(Collections.singletonList("§7点击后输入新命令，cancel取消"));
            edit.setItemMeta(editMeta);
        }
        menu.setItem(3, edit);

        // 返回
        ItemStack back = new ItemStack(Material.ARROW);
        ItemMeta backMeta = back.getItemMeta();
        if (backMeta != null) {
            backMeta.setDisplayName("§7返回主菜单");
            back.setItemMeta(backMeta);
        }
        menu.setItem(8, back);

        player.openInventory(menu);
    }

    private List<CommandBlock> getAllCommandBlocks() {
        List<CommandBlock> list = new ArrayList<>();
        for (var world : Bukkit.getWorlds()) {
            for (var chunk : world.getLoadedChunks()) {
                for (var te : chunk.getTileEntities()) {
                    if (te instanceof CommandBlock cb) {
                        list.add(cb);
                    }
                }
            }
        }
        return list;
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        try {
            if (!(e.getWhoClicked() instanceof Player player)) return;
            String title = e.getView().getTitle();
            ItemStack clicked = e.getCurrentItem();

            // 取消菜单内的点击事件
            if (title.equals(MAIN_MENU_TITLE) || title.equals(EDIT_MENU_TITLE)) {
                e.setCancelled(true);
                if (clicked == null || clicked.getType() == Material.AIR) return;
            }

            // 处理主菜单
            if (title.equals(MAIN_MENU_TITLE)) {
                handleMainMenuClick(player, clicked, e);
            }

            // 处理编辑菜单
            if (title.equals(EDIT_MENU_TITLE)) {
                handleEditMenuClick(player, clicked);
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    private void handleMainMenuClick(Player player, ItemStack clicked, InventoryClickEvent e) {
        Material type = clicked.getType();
        ItemMeta meta = clicked.getItemMeta();
        String name = meta == null ? "" : meta.getDisplayName();

        // 翻页逻辑
        if (type == Material.ARROW) {
            if (name.equals("§a上一页")) {
                playerPage.put(player, playerPage.get(player) - 1);
                openMainMenu(player);
            }
            if (name.equals("§a下一页")) {
                playerPage.put(player, playerPage.get(player) + 1);
                openMainMenu(player);
            }
            return;
        }

        // 页码提示点击无响应
        if (type == Material.PAPER) return;

        // 删除所有命令方块
        if (type == Material.BARRIER) {
            int count = 0;
            for (CommandBlock cb : getAllCommandBlocks()) {
                cb.getBlock().setType(Material.AIR);
                count++;
            }
            player.sendMessage("§a已删除 " + count + " 个命令方块");
            playerPage.put(player, 1);
            openMainMenu(player);
            return;
        }

        // 刷新列表
        if (type == Material.STRUCTURE_VOID) {
            openMainMenu(player);
            player.sendMessage("§e列表已刷新！");
            return;
        }

        // 关闭菜单
        if (type == Material.BLACK_STAINED_GLASS_PANE) {
            player.closeInventory();
            return;
        }

        // 命令方块点击逻辑
        if (type != Material.COMMAND_BLOCK) return;

        // 解析命令方块坐标
        String[] split1 = name.split(" §8\\| §7");
        if (split1.length < 2) return;
        String[] split2 = split1[1].split(" §8- §7");
        if (split2.length < 2) return;
        String worldName = split2[0];
        String[] coords = split2[1].split(", ");
        if (coords.length < 3) return;

        int x = Integer.parseInt(coords[0].trim());
        int y = Integer.parseInt(coords[1].trim());
        int z = Integer.parseInt(coords[2].trim());

        var world = Bukkit.getWorld(worldName);
        if (world == null) return;
        var block = world.getBlockAt(x, y, z);
        if (!(block.getState() instanceof CommandBlock cb)) return;

        // 左键传送，右键打开编辑菜单
        if (e.isRightClick()) {
            openEditMenu(player, cb);
        } else {
            player.teleport(block.getLocation().add(new Vector(0.5, 0, 0.5)));
            player.sendMessage("§a已传送至命令方块位置！");
        }
    }

    private void handleEditMenuClick(Player player, ItemStack clicked) {
        Material type = clicked.getType();
        // 先从编辑菜单中找到对应的命令方块（临时存储）
        CommandBlock targetCB = null;
        // 遍历所有命令方块匹配（因为编辑菜单没有直接绑定，这里简单匹配）
        for (CommandBlock cb : getAllCommandBlocks()) {
            ItemStack currentCmdItem = ((Inventory) player.getOpenInventory().getTopInventory()).getItem(0);
            if (currentCmdItem != null && currentCmdItem.hasItemMeta()) {
                List<String> lore = currentCmdItem.getItemMeta().getLore();
                if (lore != null && lore.contains("§f" + cb.getCommand())) {
                    targetCB = cb;
                    break;
                }
            }
        }
        if (targetCB == null) {
            player.sendMessage("§c未找到对应的命令方块！");
            player.closeInventory();
            openMainMenu(player);
            return;
        }

        // 删除此命令方块
        if (type == Material.BARRIER) {
            targetCB.getBlock().setType(Material.AIR);
            player.sendMessage("§a已删除该命令方块！");
            player.closeInventory();
            playerPage.put(player, 1);
            openMainMenu(player);
            return;
        }

        // 传送至命令方块
        if (type == Material.ENDER_PEARL) {
            player.teleport(targetCB.getLocation().add(new Vector(0.5, 0, 0.5)));
            player.sendMessage("§a已传送至命令方块位置！");
            return;
        }

        // 点击编辑按钮：标记玩家为「正在编辑状态」，并提示输入
        if (type == Material.WRITABLE_BOOK) {
            editingCommandPlayer.put(player, targetCB); // 仅此时标记为编辑状态
            player.closeInventory();
            player.sendMessage("§d请在聊天框输入新的命令内容（输入 cancel 取消编辑）：");
            return;
        }

        // 返回主菜单
        if (type == Material.ARROW) {
            player.closeInventory();
            openMainMenu(player);
        }
    }

    /**
     * 仅处理「处于编辑命令状态」的玩家的聊天消息
     */
    @EventHandler
    public void onPlayerChat(AsyncPlayerChatEvent e) {
        Player player = e.getPlayer();
        String msg = e.getMessage().trim();

        // 核心修复：先判断玩家是否在编辑命令状态，不是则直接放行聊天
        if (!editingCommandPlayer.containsKey(player)) {
            return; // 非编辑状态，不处理，聊天正常发送
        }

        // 是编辑状态：取消聊天发送（不显示到公屏）
        e.setCancelled(true);

        // 主线程处理方块操作
        Bukkit.getScheduler().runTask(this, () -> {
            CommandBlock cb = editingCommandPlayer.get(player);
            if (cb == null) {
                player.sendMessage("§c编辑的命令方块已不存在！");
                editingCommandPlayer.remove(player);
                openMainMenu(player);
                return;
            }

            // 取消编辑
            if (msg.equalsIgnoreCase("cancel")) {
                player.sendMessage("§e已取消命令编辑！");
                editingCommandPlayer.remove(player);
                openMainMenu(player);
                return;
            }

            // 空命令校验
            if (msg.isEmpty()) {
                player.sendMessage("§c命令内容不能为空！");
                return;
            }

            // 更新命令方块内容
            cb.setCommand(msg);
            cb.update(); // 强制刷新方块状态
            player.sendMessage("§a命令已更新为：§f" + msg);

            // 移除编辑状态，返回主菜单
            editingCommandPlayer.remove(player);
            openMainMenu(player);
        });
    }
}