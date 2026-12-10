package com.mylabsmp;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

public class TeamManager implements Listener {
    private final MyLabSMP plugin;
    private final Map<UUID, Team> teams = new HashMap<>();
    private final Map<UUID, UUID> invitations = new HashMap<>();
    private static class Team {
        final UUID owner;
        final Set<UUID> members = new HashSet<>();
        boolean membersCanBuild = false;
        Team(UUID owner) { this.owner = owner; members.add(owner); }
    }
    private static class TeamHolder implements InventoryHolder {
        Inventory inventory;
        public Inventory getInventory() { return inventory; }
    }
    public TeamManager(MyLabSMP plugin) {
        this.plugin=plugin;
        // One-time reset for legacy UUID-based teams after the server switched to offline-mode.
        // This does not touch worlds, inventories, player data, or Cookie balances.
        if(!plugin.getConfig().getBoolean("teams-reset-offline-uuid-v1",false)){
            plugin.getConfig().set("teams",null);
            plugin.getConfig().set("teams-reset-offline-uuid-v1",true);
            plugin.saveConfig();
            plugin.getLogger().info("Legacy teams cleared once; players can create fresh teams.");
        } else {
            loadTeams();
        }
    }
    private void loadTeams() {
        ConfigurationSection section=plugin.getConfig().getConfigurationSection("teams");
        if(section==null)return;
        for(String key:section.getKeys(false))try {
            UUID owner=UUID.fromString(key); Team t=new Team(owner);
            for(String s:plugin.getConfig().getStringList("teams."+key+".members")) t.members.add(UUID.fromString(s));
            t.members.add(owner); t.membersCanBuild=plugin.getConfig().getBoolean("teams."+key+".members-can-build",false);
            if(t.members.size()<=4)teams.put(owner,t);
        } catch(Exception e){plugin.getLogger().warning("Could not load team "+key);}
    }
    private void saveTeams() {
        plugin.getConfig().set("teams",null);
        for(Team t:teams.values()) {
            String p="teams."+t.owner;
            plugin.getConfig().set(p+".members",t.members.stream().map(UUID::toString).toList());
            plugin.getConfig().set(p+".members-can-build",t.membersCanBuild);
        }
        plugin.saveConfig();
    }
    public UUID getTeamId(UUID id) {
        for(Team t:teams.values())if(t.members.contains(id))return t.owner;
        return null;
    }
    public boolean areTeammates(UUID a,UUID b){UUID x=getTeamId(a);return x!=null&&x.equals(getTeamId(b));}
    public boolean canBuild(UUID player) {
        UUID id=getTeamId(player); if(id==null)return false;
        Team t=teams.get(id); return t!=null&&(id.equals(player)||t.membersCanBuild);
    }
    public boolean isTeamOwner(UUID id){return id.equals(getTeamId(id));}
    public Set<UUID> getTeamMembers(UUID id){UUID tid=getTeamId(id);Team t=tid==null?null:teams.get(tid);return t==null?Collections.emptySet():Collections.unmodifiableSet(t.members);}
    private String name(UUID id){String n=Bukkit.getOfflinePlayer(id).getName();return n==null?id.toString():n;}
    public boolean handleCommand(Player p,String[] a) {
        if(a.length==0){open(p);return true;}
        switch(a[0].toLowerCase()) {
            case "create" -> {
                if(getTeamId(p.getUniqueId())!=null){p.sendMessage(ChatColor.RED+"Už jsi v týmu.");return true;}
                teams.put(p.getUniqueId(),new Team(p.getUniqueId()));saveTeams();p.sendMessage(ChatColor.GREEN+"Tým vytvořen.");open(p);return true;
            }
            case "invite" -> {
                if(a.length<2){p.sendMessage(ChatColor.YELLOW+"/team invite HRAC");return true;}
                UUID id=getTeamId(p.getUniqueId());if(id==null||!id.equals(p.getUniqueId())){p.sendMessage(ChatColor.RED+"Pozvat může pouze vlastník týmu.");return true;}
                Team t=teams.get(id);if(t.members.size()>=4){p.sendMessage(ChatColor.RED+"Tým je plný (4/4).");return true;}
                Player target=Bukkit.getPlayerExact(a[1]);if(target==null){p.sendMessage(ChatColor.RED+"Hráč není online.");return true;}
                if(getTeamId(target.getUniqueId())!=null){p.sendMessage(ChatColor.RED+"Hráč už je v týmu.");return true;}
                invitations.put(target.getUniqueId(),id);p.sendMessage(ChatColor.GREEN+"Pozvánka odeslána.");target.sendMessage(ChatColor.GOLD+p.getName()+" tě pozval do týmu. Napiš /team accept.");return true;
            }
            case "accept" -> {
                UUID id=invitations.remove(p.getUniqueId());Team t=id==null?null:teams.get(id);
                if(t==null||t.members.size()>=4||getTeamId(p.getUniqueId())!=null){p.sendMessage(ChatColor.RED+"Nemáš platnou pozvánku nebo je tým plný.");return true;}
                t.members.add(p.getUniqueId());saveTeams();p.sendMessage(ChatColor.GREEN+"Připojil ses k týmu.");open(p);return true;
            }
            case "leave" -> {
                UUID id=getTeamId(p.getUniqueId());if(id==null){p.sendMessage(ChatColor.RED+"Nejsi v týmu.");return true;}
                Team t=teams.get(id);if(id.equals(p.getUniqueId())&&t.members.size()>1){p.sendMessage(ChatColor.RED+"Nejdřív odeber členy.");return true;}
                if(id.equals(p.getUniqueId()))teams.remove(id);else t.members.remove(p.getUniqueId());
                saveTeams();p.sendMessage(ChatColor.GREEN+"Opustil jsi tým.");return true;
            }
            case "kick" -> {
                UUID id=getTeamId(p.getUniqueId());if(id==null||!id.equals(p.getUniqueId())||a.length<2){p.sendMessage(ChatColor.RED+"Použití: /team kick HRAC (pouze vlastník).");return true;}
                Player target=Bukkit.getPlayerExact(a[1]);if(target==null||!teams.get(id).members.remove(target.getUniqueId())){p.sendMessage(ChatColor.RED+"Hráč není členem týmu nebo není online.");return true;}
                saveTeams();target.sendMessage(ChatColor.RED+"Byl jsi odebrán z týmu.");p.sendMessage(ChatColor.GREEN+"Hráč odebrán.");return true;
            }
            case "build" -> {
                UUID id=getTeamId(p.getUniqueId());if(id==null||!id.equals(p.getUniqueId())){p.sendMessage(ChatColor.RED+"Pouze vlastník týmu může měnit stavění.");return true;}
                Team t=teams.get(id);t.membersCanBuild=!t.membersCanBuild;saveTeams();p.sendMessage(ChatColor.GREEN+"Stavění členů: "+(t.membersCanBuild?"POVOLENO":"ZAKÁZÁNO"));open(p);return true;
            }
            default -> {p.sendMessage(ChatColor.YELLOW+"/team, /team create, /team invite HRAC, /team accept, /team leave, /team kick HRAC");return true;}
        }
    }
    public void open(Player p) {
        TeamHolder h=new TeamHolder();Inventory inv=Bukkit.createInventory(h,27,ChatColor.DARK_AQUA+"Team");h.inventory=inv;
        UUID id=getTeamId(p.getUniqueId());
        if(id==null){inv.setItem(13,item(Material.LIME_BANNER,ChatColor.GREEN+"Create Team","Klikni nebo napiš /team create."));}
        else {
            Team t=teams.get(id);
            inv.setItem(4,item(Material.PLAYER_HEAD,ChatColor.GOLD+"Owner: "+name(id),"Členové: "+t.members.size()+"/4"));
            List<String> lore=new ArrayList<>();for(UUID m:t.members)lore.add((m.equals(id)?"★ ":"• ")+name(m));
            inv.setItem(11,item(Material.WRITABLE_BOOK,ChatColor.YELLOW+"Team Members",lore.toArray(String[]::new)));
            inv.setItem(13,item(t.membersCanBuild?Material.LIME_CONCRETE:Material.RED_CONCRETE,ChatColor.GOLD+"Member Building: "+(t.membersCanBuild?"ON":"OFF"),"Pouze vlastník může změnit.","Klikni pro přepnutí."));
            inv.setItem(15,item(Material.NAME_TAG,ChatColor.AQUA+"Invite Player","Použij /team invite HRAC"));
            inv.setItem(22,item(Material.BARRIER,ChatColor.RED+"Leave Team","Použij /team leave"));
        }
        p.openInventory(inv);
    }
    private ItemStack item(Material mat,String title,String... lines){ItemStack i=new ItemStack(mat);ItemMeta m=i.getItemMeta();m.setDisplayName(title);m.setLore(Arrays.asList(lines));i.setItemMeta(m);return i;}
    @EventHandler public void click(InventoryClickEvent e){
        if(!(e.getView().getTopInventory().getHolder() instanceof TeamHolder))return;
        e.setCancelled(true);if(e.getClickedInventory()!=e.getView().getTopInventory()||!(e.getWhoClicked() instanceof Player p))return;
        if(e.getRawSlot()==13&&getTeamId(p.getUniqueId())!=null&&isTeamOwner(p.getUniqueId()))handleCommand(p,new String[]{"build"});
        else if(e.getRawSlot()==13&&getTeamId(p.getUniqueId())==null)handleCommand(p,new String[]{"create"});
        else if(e.getRawSlot()==22)handleCommand(p,new String[]{"leave"});
    }
    @EventHandler public void drag(InventoryDragEvent e){if(e.getView().getTopInventory().getHolder() instanceof TeamHolder)e.setCancelled(true);}
}
