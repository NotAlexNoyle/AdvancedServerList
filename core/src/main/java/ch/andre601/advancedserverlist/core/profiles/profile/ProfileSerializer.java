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

package ch.andre601.advancedserverlist.core.profiles.profile;

import ch.andre601.advancedserverlist.api.objects.NullBool;
import ch.andre601.advancedserverlist.api.profiles.ProfileEntry;
import ch.andre601.advancedserverlist.core.profiles.ServerListProfile;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.serialize.SerializationException;
import org.spongepowered.configurate.serialize.TypeSerializer;

import java.lang.reflect.Type;
import java.util.List;

@NullMarked
public class ProfileSerializer{
    public static final ServerLisProfileSerializer SERVER_LIST_PROFILE_SERIALIZER = new ServerLisProfileSerializer();
    public static final ProfileEntrySerializer PROFILE_ENTRY_SERIALIZER = new ProfileEntrySerializer();
    
    private static String value(@Nullable String value){
        return (value == null) ? "0" : value;
    }
    
    private static boolean bool(NullBool nullBool){
        return nullBool.getOrDefault(false);
    }
    
    public static class ServerLisProfileSerializer implements TypeSerializer<ServerListProfile>{
        @Override
        public ServerListProfile deserialize(Type type, ConfigurationNode node) throws SerializationException{
            int priority = node.node("priority").getInt();
            String condition = node.node("condition").getString();
            
            List<ProfileEntry> profiles = node.node("profiles").getList(ProfileEntry.class);
            
            ProfileEntry defaultProfile = node.get(ProfileEntry.class);
            
            return new ServerListProfile(priority, condition, defaultProfile, profiles);
        }
        
        @Override
        public void serialize(Type type, @Nullable ServerListProfile profile, ConfigurationNode node) throws SerializationException{
            if(profile == null){
                node.raw(null);
                return;
            }
            
            node.node("priority").set(profile.priority());
            node.node("condition").set(profile.condition());
            
            node.node("profiles").setList(ProfileEntry.class, profile.profiles());
            node.set(ProfileEntry.class, profile.defaultProfile());
        }
    }
    
    public static class ProfileEntrySerializer implements TypeSerializer<ProfileEntry>{
        
        @Override
        public ProfileEntry deserialize(Type type, ConfigurationNode node) throws SerializationException{
            return ProfileManager.retrieveProfileEntry(node);
        }
        
        @Override
        public void serialize(Type type, @Nullable ProfileEntry profile, ConfigurationNode node) throws SerializationException{
            if(profile == null){
                node.raw(null);
                return;
            }
            
            node.node("motd").set(profile.motd());
            node.node("favicon").set(profile.favicon());
            
            ConfigurationNode playerCount = node.node("playerCount");
            playerCount.node("hover").set(profile.players());
            playerCount.node("text").set(profile.playerCountText());
            playerCount.node("hidePlayers").set(bool(profile.hidePlayersEnabled()));
            playerCount.node("hidePlayersHover").set(bool(profile.hidePlayersHoverEnabled()));
            
            playerCount.node("extraPlayers", "enabled").set(bool(profile.extraPlayersEnabled()));
            playerCount.node("extraPlayers", "amount").set(value(profile.extraPlayersCount()));
            
            playerCount.node("maxPlayers", "enabled").set(bool(profile.maxPlayersEnabled()));
            playerCount.node("maxPlayers", "amount").set(value(profile.maxPlayersCount()));
            
            playerCount.node("onlinePlayers", "enabled").set(bool(profile.onlinePlayersEnabled()));
            playerCount.node("onlinePlayers", "amount").set(value(profile.onlinePlayersCount()));
        }
    }
}
