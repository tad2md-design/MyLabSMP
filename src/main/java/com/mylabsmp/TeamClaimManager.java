package com.mylabsmp;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.*;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.inventory.InventoryPickupItemEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;

import java.util.*;

public class TeamClaimManager implements Listener {
    private final MyLabSMP plugin;
    private final Map<UUID, Claim> claims=new HashMap<>();
    private static final int[][] SIZES={{30,30,30},{60,60,60}};
    private static final int[] PRICES={0,100};
    private static class Claim {
        UUID owner; String world; int x,y,z,dx,dz,stage;
        Claim(UUID o,String w,int x,int y,int z,int dx,int dz,int s){owner=o;world=w;this.x=x;this.y=y;this.z=z;this.dx=dx;this.dz=dz;stage=s;}
    }
    public TeamClaimManager(MyLabSMP plugin){
        this.plugin=plugin;
        // Clear legacy claims once after this protection reset, then preserve all new claims.
        if(!plugin.getConfig().getBoolean("team-claims-reset-v2",false)){
            claims.clear();
            plugin.getConfig().set("team-claims",null);
            plugin.getConfig().set("team-claims-reset-v2",true);
            plugin.saveConfig();
            plugin.getLogger().info("Legacy team claims cleared once; players can create fresh claims.");
        }else{
            load();
        }
    }
    private void load(){
        var sec=plugin.getConfig().getConfigurationSection("team-claims");if(sec==null)return;
        for(String k:sec.getKeys(false))try{
            UUID id=UUID.fromString(k);String p="team-claims."+k;
            claims.put(id,new Claim(id,plugin.getConfig().getString(p+".world"),plugin.getConfig().getInt(p+".x"),plugin.getConfig().getInt(p+".y"),plugin.getConfig().getInt(p+".z"),plugin.getConfig().getInt(p+".dx"),plugin.getConfig().getInt(p+".dz"),Math.min(1,Math.max(0,plugin.getConfig().getInt(p+".stage")))));
        }catch(Exception ex){plugin.getLogger().warning("Invalid team claim "+k);}
    }
    private void save(){plugin.getConfig().set("team-claims",null);for(Claim c:claims.values()){String p="team-claims."+c.owner;plugin.getConfig().set(p+".world",c.world);plugin.getConfig().set(p+".x",c.x);plugin.getConfig().set(p+".y",c.y);plugin.getConfig().set(p+".z",c.z);plugin.getConfig().set(p+".dx",c.dx);plugin.getConfig().set(p+".dz",c.dz);plugin.getConfig().set(p+".stage",c.stage);}plugin.saveConfig();}
    public boolean handleCommand(Player p,String[] a){
        UUID team=plugin.getTeamManager().getTeamId(p.getUniqueId());
        if(team==null||!team.equals(p.getUniqueId())){p.sendMessage(ChatColor.RED+"Claim může založit nebo upravit pouze vlastník týmu.");return true;}
        if(a.length==0){if(claims.containsKey(team)){p.sendMessage(ChatColor.YELLOW+"Claim už existuje. Upgrade: /upgrade save");return true;}
            Location l=p.getLocation();int yaw=Math.floorMod((int)Math.round(l.getYaw()/90.0),4);
            int[][] dirs={{0,1},{-1,0},{0,-1},{1,0}};int dx=dirs[yaw][0],dz=dirs[yaw][1];
            Claim c=new Claim(team,l.getWorld().getName(),l.getBlockX(),l.getBlockY(),l.getBlockZ(),dx,dz,0);
            if(overlaps(c,0,team)){p.sendMessage(ChatColor.RED+"Tady už zasahuje jiný claim.");return true;}
            claims.put(team,c);save();p.sendMessage(ChatColor.GREEN+"Claim vytvořen: 30 × 30 × 30. Výška nahoru, délka před tebou, tloušťka vlevo.");return true;}
        if(a.length==1&&a[0].equalsIgnoreCase("save")){Claim c=claims.get(team);if(c==null){p.sendMessage(ChatColor.RED+"Nejdřív použij /claim.");return true;}if(c.stage>=SIZES.length-1){p.sendMessage(ChatColor.YELLOW+"Máš největší velikost claimu.");return true;}int next=c.stage+1;if(!plugin.getCookieManager().removeCookies(team,PRICES[next])){p.sendMessage(ChatColor.RED+"Potřebuješ "+PRICES[next]+" Cookies týmu (majitele).");return true;}if(overlaps(c,next,team)){plugin.getCookieManager().addCookies(team,PRICES[next]);p.sendMessage(ChatColor.RED+"Větší claim by zasahoval do jiného claimu. Cookies vráceny.");return true;}c.stage=next;save();p.sendMessage(ChatColor.GREEN+"Claim vylepšen na "+SIZES[next][0]+" × "+SIZES[next][1]+" × "+SIZES[next][2]+".");return true;}
        p.sendMessage(ChatColor.YELLOW+"Použití: /claim nebo /upgrade save");return true;
    }
    private int[] bounds(Claim c,int stage){int[] s=SIZES[stage];int leftX=c.dz,leftZ=-c.dx;int ex=c.x+c.dx*(s[1]-1),ez=c.z+c.dz*(s[1]-1);int tx=c.x+leftX*(s[2]-1),tz=c.z+leftZ*(s[2]-1);int minX=Math.min(Math.min(c.x,ex),Math.min(tx,ex+tx-c.x));int maxX=Math.max(Math.max(c.x,ex),Math.max(tx,ex+tx-c.x));int minZ=Math.min(Math.min(c.z,ez),Math.min(tz,ez+tz-c.z));int maxZ=Math.max(Math.max(c.z,ez),Math.max(tz,ez+tz-c.z));return new int[]{minX,c.y,maxX,c.y+s[0]-1,minZ,maxZ};}
    private boolean overlaps(Claim c,int stage,UUID ignore){int[] b=bounds(c,stage);for(Claim o:claims.values()){if(o.owner.equals(ignore)||!o.world.equals(c.world))continue;int[] q=bounds(o,o.stage);if(b[0]<=q[2]&&b[2]>=q[0]&&b[4]<=q[5]&&b[5]>=q[4]&&b[1]<=q[3]&&b[3]>=q[1])return true;}return false;}
    private Claim at(Location l){if(l==null||l.getWorld()==null)return null;for(Claim c:claims.values()){if(!c.world.equals(l.getWorld().getName()))continue;int[] b=bounds(c,c.stage);int x=l.getBlockX(),y=l.getBlockY(),z=l.getBlockZ();if(x>=b[0]&&x<=b[2]&&y>=b[1]&&y<=b[3]&&z>=b[4]&&z<=b[5])return c;}return null;}
    private boolean allowed(Player p,Location l){Claim c=at(l);return c==null||plugin.getTeamManager().canBuild(p.getUniqueId())&&c.owner.equals(plugin.getTeamManager().getTeamId(p.getUniqueId()));}
    private void deny(Player p){p.sendMessage(ChatColor.RED+"Tato základna je chráněná!");}
    @EventHandler public void breakBlock(BlockBreakEvent e){if(!allowed(e.getPlayer(),e.getBlock().getLocation())){e.setCancelled(true);deny(e.getPlayer());}}
    @EventHandler public void place(BlockPlaceEvent e){if(!allowed(e.getPlayer(),e.getBlock().getLocation())){e.setCancelled(true);deny(e.getPlayer());}}
    @EventHandler public void interact(PlayerInteractEvent e){if(e.getHand()!=EquipmentSlot.HAND)return;Block b=e.getClickedBlock();if(b!=null&&!allowed(e.getPlayer(),b.getLocation())){e.setCancelled(true);deny(e.getPlayer());}}
    @EventHandler public void bucketEmpty(PlayerBucketEmptyEvent e){if(!allowed(e.getPlayer(),e.getBlock().getRelative(e.getBlockFace()).getLocation())){e.setCancelled(true);deny(e.getPlayer());}}
    @EventHandler public void bucketFill(PlayerBucketFillEvent e){if(!allowed(e.getPlayer(),e.getBlock().getLocation())){e.setCancelled(true);deny(e.getPlayer());}}
    @EventHandler public void interactEntity(PlayerInteractEntityEvent e){if(!allowed(e.getPlayer(),e.getRightClicked().getLocation())){e.setCancelled(true);deny(e.getPlayer());}}
    @EventHandler public void inventoryOpen(InventoryOpenEvent e){
        if(!(e.getPlayer() instanceof Player p))return;
        Location location=e.getInventory().getLocation();
        if(location!=null&&!allowed(p,location)){e.setCancelled(true);deny(p);}
    }
    @EventHandler public void inventoryMove(InventoryMoveItemEvent e){
        Location source=e.getSource().getLocation();
        Location destination=e.getDestination().getLocation();
        if((source!=null&&at(source)!=null)||(destination!=null&&at(destination)!=null))e.setCancelled(true);
    }
    @EventHandler public void inventoryPickup(InventoryPickupItemEvent e){
        Location location=e.getInventory().getLocation();
        if(location!=null&&at(location)!=null)e.setCancelled(true);
    }
    @EventHandler public void entityExplode(EntityExplodeEvent e){e.blockList().removeIf(b->at(b.getLocation())!=null);}
    @EventHandler public void blockExplode(BlockExplodeEvent e){e.blockList().removeIf(b->at(b.getLocation())!=null);}
}
