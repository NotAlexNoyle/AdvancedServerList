package ch.andre601.advancedserverlist.core.profiles.handlers.players;

import ch.andre601.advancedserverlist.core.AdvancedServerList;
import ch.andre601.advancedserverlist.core.interfaces.PluginLogger;
import ch.andre601.advancedserverlist.core.objects.CachedPlayer;

import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

public abstract class PlayerHandler{
    
    private final AdvancedServerList<?> core;
    private final PluginLogger logger;
    
    protected final UUID defaultUUID = UUID.fromString("606e2ff0-ed77-4842-9d6c-e1d3321c7838");
    protected volatile List<CachedPlayer> players = new CopyOnWriteArrayList<>();
    
    private CachedPlayer defaultPlayer = null;
    
    public PlayerHandler(AdvancedServerList<?> core){
        this.core = core;
        this.logger = core.plugin().pluginLogger();
    }
    
    public abstract void load();
    
    public abstract void save();
    
    public CachedPlayer player(String ip){
        if(core.fileHandler().getBoolean("disableCache"))
            return defaultPlayer();
        
        for(CachedPlayer player : players){
            if(player.ip().equalsIgnoreCase(ip))
                return player;
        }
        
        return defaultPlayer();
    }
    
    public CachedPlayer player(UUID uuid){
        for(CachedPlayer player : players){
            if(player.uuid().equals(uuid))
                return player;
        }
        
        return defaultPlayer();
    }
    
    public List<CachedPlayer> players(){
        return Collections.unmodifiableList(players);
    }
    
    public void add(CachedPlayer player){
        if(core().fileHandler().getBoolean("disableCache"))
            return;
        
        for(int i = 0; i < players.size(); i++){
            if(players.get(i).ip().equalsIgnoreCase(player.ip())){
                players.set(i, player);
                return;
            }
        }
        
        this.players.add(player);
    }
    
    public boolean remove(CachedPlayer player){
        return this.players.remove(player);
    }
    
    public void clear(){
        this.players.clear();
        this.defaultPlayer = null;
    }
    
    public AdvancedServerList<?> core(){
        return this.core;
    }
    
    public PluginLogger logger(){
        return logger;
    }
    
    public CachedPlayer defaultPlayer(){
        if(defaultPlayer != null)
            return defaultPlayer;
        
        return (defaultPlayer = new CachedPlayer(
            "0.0.0.0",
            core.fileHandler().getString("Anonymous", "unknownPlayer", "name"),
            defaultUUID()
        ));
    }
    
    private UUID defaultUUID(){
        try{
            return UUID.fromString(core.fileHandler().getString(defaultUUID.toString(), "unknownPlayer", "uuid"));
        }catch(IllegalArgumentException ex){
            return defaultUUID;
        }
    }
}
