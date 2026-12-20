/*
 * MIT License
 *
 * Copyright (c) 2022-2023 Andre_601
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 *
 */

package ch.andre601.advancedserverlist.core.file;

import ch.andre601.advancedserverlist.core.AdvancedServerList;
import ch.andre601.advancedserverlist.core.interfaces.PluginLogger;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.transformation.ConfigurationTransformation;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

import static org.spongepowered.configurate.NodePath.path;
import static org.spongepowered.configurate.transformation.TransformAction.rename;

public class ConfigMigrator{
    public static final int LATEST = resolveConfigVersion();
    
    private ConfigMigrator(){}
    
    public static ConfigurationTransformation.Versioned create(){
        return ConfigurationTransformation.versionedBuilder()
            .versionKey("configVersion")
            .addVersion(LATEST, tenToEleven())
            .addVersion(10, nineToTen())
            .addVersion(9, eightToNine())
            .addVersion(8, sevenToEight())
            .addVersion(7, sixToSeven())
            .addVersion(6, fiveToSix())
            .addVersion(5, fourToFive())
            .addVersion(4, threeToFour())
            .addVersion(3, twoToThree())
            .addVersion(2, oneToTwo())
            .build();
    }
    
    public static ConfigurationTransformation tenToEleven(){
        return ConfigurationTransformation.builder()
            .addAction(path(), (path, value) -> {
                ConfigurationNode storage = value.node("storage");
                storage.node("type").set("json");
                storage.node("url").set("localhost");
                storage.node("port").set(3306);
                storage.node("name").set("playercache");
                storage.node("username").set("root");
                storage.node("password").set("");
                storage.node("refreshRate").set(5);
                
                return null;
            })
            .build();
    }
    
    public static ConfigurationTransformation nineToTen(){
        return ConfigurationTransformation.builder()
            .addAction(path("faviconStrategy"), rename("faviconResizeStrategy"))
            .build();
    }
    
    public static ConfigurationTransformation eightToNine(){
        return ConfigurationTransformation.builder()
            .addAction(path(), (path, value) -> {
                value.node("faviconStrategy").set("resize");
                
                return null;
            })
            .build();
    }
    
    public static ConfigurationTransformation sevenToEight(){
        return ConfigurationTransformation.builder()
            .addAction(path("disableDuringMaintenance"), (path, value) -> {
                value.node("hidePlayersHover").set(true);
                
                return null;
            })
            .build();
    }
    
    public static ConfigurationTransformation sixToSeven(){
        return ConfigurationTransformation.builder()
            .addAction(path(), (path, value) -> {
                value.node("printBanner").set(true);
                
                return null;
            })
            .build();
    }
    
    public static ConfigurationTransformation fiveToSix(){
        return ConfigurationTransformation.builder()
            .addAction(path("disableDuringMaintenance"), (path, value) -> {
                value.node("onlinePlayers").set(true);
                
                return null;
            })
            .build();
    }
    
    public static ConfigurationTransformation fourToFive(){
        return ConfigurationTransformation.builder()
            .addAction(path(), (path, value) -> {
                value.node("disableDuringMaintenance", "motd").set(true);
                value.node("disableDuringMaintenance", "favicon").set(true);
                value.node("disableDuringMaintenance", "hidePlayers").set(true);
                value.node("disableDuringMaintenance", "playerCountText").set(true);
                value.node("disableDuringMaintenance", "playerCountHover").set(true);
                value.node("disableDuringMaintenance", "extraPlayers").set(true);
                value.node("disableDuringMaintenance", "maxPlayers").set(true);
                
                return null;
            })
            .build();
    }
    
    public static ConfigurationTransformation threeToFour(){
        return ConfigurationTransformation.builder()
            .addAction(path(), (path, value) -> {
                value.node("faviconCacheTime").set(1);
                
                return null;
            })
            .build();
    }
    
    public static ConfigurationTransformation twoToThree(){
        return ConfigurationTransformation.builder()
            .addAction(path(), (path, value) -> {
                value.node("debug").set(false);
                
                return null;
            })
            .build();
    }
    
    public static ConfigurationTransformation oneToTwo(){
        return ConfigurationTransformation.builder()
            .addAction(path("unknown_player"), (path, value) -> new Object[]{"unknownPlayer", "name"})
            .addAction(path("unknown_player_uuid"), (path, value) -> new Object[]{"unknownPlayer", "uuid"})
            .addAction(path("disable_cache"), rename("disableCache"))
            .addAction(path("check_updates"), rename("checkUpdates"))
            .addAction(path("send_statistics"), rename("sendStatistics"))
            .addAction(path(), (path, value) -> {
                value.node("configVersion").set(LATEST);
                
                return null;
            })
            .build();
    }
    
    public static <N extends ConfigurationNode> N updateNode(final N node, PluginLogger logger) throws ConfigurateException{
        if(!node.virtual()){
            final ConfigurationTransformation.Versioned versioned = create();
            final int startVersion = versioned.version(node);
            versioned.apply(node);
            final int endVersion = versioned.version(node);
            if(startVersion < endVersion)
                logger.success("Successfully migrated config from <white>v%d</white> to <white>v%d</white>", startVersion, endVersion);
        }
        
        return node;
    }
    
    private static int resolveConfigVersion(){
        try(InputStream is = AdvancedServerList.class.getResourceAsStream("/version.properties")){
            Properties properties = new Properties();
            
            properties.load(is);
            
            return Integer.parseInt(properties.getProperty("config"));
        }catch(IOException | NumberFormatException ex){
            return -1;
        }
    }
}
