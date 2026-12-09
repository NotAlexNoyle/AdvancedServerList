package ch.andre601.advancedserverlist.paper.compat;

import com.viaversion.viaversion.api.Via;

import java.util.UUID;

public class ViaVersionUtil{
    public static int protocolVersion(UUID uuid){
        return Via.getAPI().getPlayerVersion(uuid);
    }
}
