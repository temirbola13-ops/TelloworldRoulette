package ru.temirbola.telloworldroulette;

import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import java.util.*;

public final class TelloworldRoulette extends JavaPlugin implements Listener {
    private final Map<UUID,Integer> points = new HashMap<>();
    private final Map<UUID,Set<Integer>> opened = new HashMap<>();
    private final Map<UUID,Integer> minesPoints = new HashMap<>();
    private final Random random = new Random();
    private static final String MENU="§8Telloworld • Мини-игры";
    private static final String SLOT="§8Рулетка";
    private static final String MINE="§8Сапёр";

    @Override public void onEnable(){ Bukkit.getPluginManager().registerEvents(this,this); Objects.requireNonNull(getCommand("roulette")).setExecutor(this::command); }
    private boolean command(CommandSender s, Command c, String l, String[] a){
        if(!(s instanceof Player p)){s.sendMessage("Только для игроков.");return true;} openMain(p); return true;
    }
    private ItemStack item(Material m,String name,String... lore){
        ItemStack it=new ItemStack(m); ItemMeta meta=it.getItemMeta(); meta.setDisplayName(name);
        meta.setLore(Arrays.asList(lore)); it.setItemMeta(meta); return it;
    }
    private void openMain(Player p){
        Inventory inv=Bukkit.createInventory(null,27,MENU);
        inv.setItem(11,item(Material.SUNFLOWER,"§eРулетка","§7Бесплатная прокрутка предметов","§7Получай игровые очки"));
        inv.setItem(15,item(Material.TNT,"§cСапёр","§7Открывай безопасные клетки","§7Собирай очки и ставь рекорды"));
        inv.setItem(22,item(Material.PAPER,"§bТвои очки","§f"+points.getOrDefault(p.getUniqueId(),0)));
        p.openInventory(inv);
    }
    private void openRoulette(Player p){
        Inventory inv=Bukkit.createInventory(null,27,SLOT);
        for(int i=0;i<27;i++) inv.setItem(i,item(Material.GRAY_STAINED_GLASS_PANE,"§7 "));
        p.openInventory(inv); spin(p,inv,0);
    }
    private void spin(Player p,Inventory inv,int tick){
        Material[] pool={Material.BRICK,Material.IRON_INGOT,Material.COPPER_INGOT,Material.GOLD_INGOT,Material.DIAMOND};
        new BukkitRunnable(){int t=tick; public void run(){
            if(!p.isOnline()||!p.getOpenInventory().getTopInventory().equals(inv)){cancel();return;}
            for(int i=9;i<18;i++) inv.setItem(i,item(pool[random.nextInt(pool.length)],"§f"+pretty(pool[random.nextInt(0,1)])));
            t++; if(t>=18){cancel(); Material result=pool[random.nextInt(pool.length)]; int earned=switch(result){case BRICK->0;case IRON_INGOT->1;case COPPER_INGOT->2;case GOLD_INGOT->3;default->5;};
                points.merge(p.getUniqueId(),earned,Integer::sum);
                inv.setItem(13,item(result,"§aРезультат: "+result.name(),"§7Получено очков: §e"+earned,"§7Закрой меню и используй /roulette снова"));
                p.playSound(p.getLocation(),Sound.ENTITY_PLAYER_LEVELUP,1,1);
            }
        }}.runTaskTimer(this,0,2);
    }
    private String pretty(int ignored){return "§7Крутим...";}
    private void openMines(Player p){
        UUID id=p.getUniqueId(); opened.put(id,new HashSet<>()); minesPoints.put(id,0);
        Inventory inv=Bukkit.createInventory(null,27,MINE);
        for(int i=0;i<9;i++) inv.setItem(9+i,item(Material.GRAY_STAINED_GLASS_PANE,"§7Закрытая клетка","§eНажми, чтобы открыть"));
        inv.setItem(22,item(Material.PAPER,"§bОчки раунда: §e0"));
        p.openInventory(inv);
    }
    @EventHandler public void click(InventoryClickEvent e){
        if(!(e.getWhoClicked() instanceof Player p)||e.getView().getTopInventory()==null)return;
        String title=e.getView().getTitle(); if(!title.equals(MENU)&&!title.equals(SLOT)&&!title.equals(MINE))return;
        e.setCancelled(true); int slot=e.getRawSlot(); if(slot<0||slot>=e.getView().getTopInventory().getSize())return;
        if(title.equals(MENU)){if(slot==11)openRoulette(p); else if(slot==15)openMines(p);return;}
        if(title.equals(MINE)&&slot>=9&&slot<=17){
            UUID id=p.getUniqueId(); Set<Integer> seen=opened.computeIfAbsent(id,k->new HashSet<>()); if(!seen.add(slot))return;
            Inventory inv=e.getView().getTopInventory();
            if(random.nextInt(5)==0){inv.setItem(slot,item(Material.TNT,"§cБум!","§7Раунд завершён. Очки сохранены."));p.playSound(p.getLocation(),Sound.ENTITY_GENERIC_EXPLODE,0.5f,1);
                for(int i=9;i<=17;i++)if(i!=slot&&!seen.contains(i))inv.setItem(i,item(Material.GRAY_STAINED_GLASS_PANE,"§7Закрыто"));
            }else{int score=minesPoints.merge(id,1,Integer::sum);inv.setItem(slot,item(Material.EMERALD,"§aБезопасно!","§7+1 очко"));inv.setItem(22,item(Material.PAPER,"§bОчки раунда: §e"+score));p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_PLING,1,1);}
        }
    }
    @EventHandler public void close(org.bukkit.event.inventory.InventoryCloseEvent e){if(e.getPlayer() instanceof Player p){opened.remove(p.getUniqueId());minesPoints.remove(p.getUniqueId());}}
}