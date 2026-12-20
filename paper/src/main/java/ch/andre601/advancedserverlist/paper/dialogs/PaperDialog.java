package ch.andre601.advancedserverlist.paper.dialogs;

import ch.andre601.advancedserverlist.api.objects.NullBool;
import ch.andre601.advancedserverlist.api.profiles.ProfileEntry;
import ch.andre601.advancedserverlist.core.AdvancedServerList;
import ch.andre601.advancedserverlist.core.commands.CmdProfiles;
import ch.andre601.advancedserverlist.core.interfaces.dialogs.IDialog;
import ch.andre601.advancedserverlist.core.parsing.ComponentParser;
import ch.andre601.advancedserverlist.core.profiles.ServerListProfile;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.dialog.DialogResponseView;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.TextDialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.event.ClickEvent;

import java.util.ArrayList;
import java.util.List;

public class PaperDialog implements IDialog<Dialog>{
    
    private final AdvancedServerList<?> core;
    private final String title;
    private final ServerListProfile.Holder holder;
    private final int profilesPosition;
    private final List<DialogBody> bodies;
    private final List<DialogInput> inputs;
    
    private PaperDialog(AdvancedServerList<?> core, String title, ServerListProfile.Holder holder, int profilesPosition, List<DialogBody> bodies, List<DialogInput> inputs){
        this.core = core;
        this.title = title;
        this.holder = holder;
        this.profilesPosition = profilesPosition;
        this.bodies = bodies;
        this.inputs = inputs;
    }
    
    @Override
    public Dialog createDialog(){
        return Dialog.create(
            factory -> factory.empty().base(
                DialogBase.builder(ComponentParser.text(title).toComponent())
                    .body(bodies)
                    .inputs(inputs)
                    .afterAction(DialogBase.DialogAfterAction.NONE)
                    .pause(false)
                    .build()
            ).type(DialogType.confirmation(
                ActionButton.builder(ComponentParser.text("<green>Save changes").toComponent())
                    .tooltip(ComponentParser.text("""
                        <grey>Saves your changes made in this Dialog.
                        <grey>Applying changes requires the use of <aqua>/asl reload""").toComponent())
                    .action(
                        DialogAction.customClick(
                            (view, audience) -> handle(audience, view, holder, profilesPosition),
                            ClickCallback.Options.builder().build()
                        )
                    )
                    .build(),
                ActionButton.builder(ComponentParser.text("Back...").toComponent())
                    .tooltip(ComponentParser.text("""
                        <grey>Returns you to the main Dialog Screen.
                        <grey>Any unsaved changes will be <red>lost</red>!
                        
                        <grey>Click the <green>Save changes</green> button to save your changes.""").toComponent())
                    .action(DialogAction.staticAction(ClickEvent.runCommand("/asl profiles edit " + holder.file())))
                    .build()
            ))
        );
    }
    
    private void handle(Audience audience, DialogResponseView view, ServerListProfile.Holder holder, int profilesPosition){
        Float priority = view.getFloat(CmdProfiles.ProfileOption.PRIORITY.toDialogKey());
        String condition = view.getText(CmdProfiles.ProfileOption.CONDITION.toDialogKey());
        
        String motd = view.getText(CmdProfiles.ProfileOption.MOTD.toDialogKey());
        String favicon = view.getText(CmdProfiles.ProfileOption.FAVICON.toDialogKey());
        
        NullBool hidePlayers = NullBool.resolve(view.getBoolean(CmdProfiles.ProfileOption.PLAYERCOUNT_HIDEPLAYERS.toDialogKey()));
        NullBool hidePlayersHover = NullBool.resolve(view.getBoolean(CmdProfiles.ProfileOption.PLAYERCOUNT_HIDEPLAYERSHOVER.toDialogKey()));
        
        String hover = view.getText(CmdProfiles.ProfileOption.PLAYERCOUNT_HOVER.toDialogKey());
        String playerCountText = view.getText(CmdProfiles.ProfileOption.PLAYERCOUNT_TEXT.toDialogKey());
        
        NullBool extraPlayersEnabled = NullBool.resolve(view.getBoolean(CmdProfiles.ProfileOption.PLAYERCOUNT_EXTRAPLAYERS_ENABLED.toDialogKey()));
        String extraPlayersCount = view.getText(CmdProfiles.ProfileOption.PLAYERCOUNT_EXTRAPLAYERS_AMOUNT.toDialogKey());
        
        NullBool maxPlayersEnabled = NullBool.resolve(view.getBoolean(CmdProfiles.ProfileOption.PLAYERCOUNT_MAXPLAYERS_ENABLED.toDialogKey()));
        String maxPlayersCount = view.getText(CmdProfiles.ProfileOption.PLAYERCOUNT_MAXPLAYERS_AMOUNT.toDialogKey());
        
        NullBool onlinePlayersEnabled = NullBool.resolve(view.getBoolean(CmdProfiles.ProfileOption.PLAYERCOUNT_ONLINEPLAYERS_ENABLED.toDialogKey()));
        String onlinePlayersCount = view.getText(CmdProfiles.ProfileOption.PLAYERCOUNT_ONLINEPLAYERS_AMOUNT.toDialogKey());
        
        ProfileEntry.Builder builder = ProfileEntry.empty().builder();
        if(motd != null && !motd.isEmpty())
            builder.motd(List.of(motd.split("\n")));
        
        if(favicon != null && !favicon.isEmpty())
            builder.favicon(favicon);
        
        builder.hidePlayersEnabled(hidePlayers);
        builder.hidePlayersHoverEnabled(hidePlayersHover);
        
        if(hover != null && !hover.isEmpty())
            builder.players(List.of(hover.split("\n")));
        
        if(playerCountText != null && !playerCountText.isEmpty())
            builder.playerCountText(playerCountText);
        
        builder.extraPlayersEnabled(extraPlayersEnabled);
        if(extraPlayersCount != null && !extraPlayersCount.isEmpty())
            builder.extraPlayersCount(extraPlayersCount);
        
        builder.maxPlayersEnabled(maxPlayersEnabled);
        if(maxPlayersCount != null && !maxPlayersCount.isEmpty())
            builder.maxPlayersCount(maxPlayersCount);
        
        builder.onlinePlayersEnabled(onlinePlayersEnabled);
        if(onlinePlayersCount != null && !onlinePlayersCount.isEmpty())
            builder.onlinePlayersCount(onlinePlayersCount);
        
        ServerListProfile slp = holder.profile();
        
        ProfileEntry entry = slp.defaultProfile();
        List<ProfileEntry> entries = slp.profiles();
        
        if(profilesPosition >= 0){
            if(profilesPosition >= entries.size()){
                entries.add(builder.build());
            }else{
                entries.set(profilesPosition, builder.build());
            }
        }else{
            entry = builder.build();
        }
        
        float newPriority = priority == null ? slp.priority() : priority;
        
        if(core.fileHandler().saveProfile(holder.file(), (int)newPriority, condition, entries, entry)){
            audience.sendMessage(ComponentParser.textFormatted(
                "<grey>[<aqua>ASL</aqua>] <green>Successfully saved changes for <white>%s</white>!",
                holder.file()
            ).toComponent());
        }else{
            audience.sendMessage(ComponentParser.textFormatted(
                "<grey>[<red>ASL</red>] <red>Error while saving changes for <white>%s</white>! See console for details.",
                holder.file()
            ).toComponent());
        }
    }
    
    public static class PaperDialogBuilder implements IDialogBuilder{
        
        public static PaperDialogBuilder create(AdvancedServerList<?> core, String title, ServerListProfile.Holder holder, int profilesPosition){
            return new PaperDialogBuilder(core, title, holder, profilesPosition);
        }
        
        private final AdvancedServerList<?> core;
        private final String title;
        private final ServerListProfile.Holder holder;
        private final int profilesPosition;
        private final List<DialogBody> bodies = new ArrayList<>();
        private final List<DialogInput> inputs = new ArrayList<>();
        
        private PaperDialogBuilder(AdvancedServerList<?> core, String title, ServerListProfile.Holder holder, int profilesPosition){
            this.core = core;
            this.title = title;
            this.holder = holder;
            this.profilesPosition = profilesPosition;
        }
        
        @Override
        public PaperDialogBuilder appendBody(String body){
            this.bodies.add(DialogBody.plainMessage(ComponentParser.text(body).toComponent()));
            return this;
        }
        
        @Override
        public PaperDialogBuilder appendTextInput(CmdProfiles.ProfileOption option, String title, String initValue, int maxLength){
            this.inputs.add(DialogInput.text(option.toDialogKey(), Component.text(title))
                .initial(initValue == null ? "" : initValue)
                .maxLength(maxLength)
                .build()
            );
            return this;
        }
        
        @Override
        public PaperDialogBuilder appendTextbox(CmdProfiles.ProfileOption option, String title, List<String> initValue, int maxLength, int rows){
            this.inputs.add(DialogInput.text(option.toDialogKey(), Component.text(title))
                .initial(initValue == null ? "" : String.join("\n", initValue))
                .maxLength(maxLength)
                .multiline(TextDialogInput.MultilineOptions.create(rows, null))
                .build()
            );
            return this;
        }
        
        @Override
        public PaperDialogBuilder appendNumberRange(CmdProfiles.ProfileOption option, String title, int initValue){
            float minValue = Math.min((float)initValue, -100.0F);
            float maxValue = Math.max((float)initValue, 100.0F);
            
            this.inputs.add(DialogInput.numberRange(option.toDialogKey(), Component.text(title), minValue, maxValue)
                .step(1.0F)
                .initial((float)initValue)
                .build()
            );
            return this;
        }
        
        @Override
        public PaperDialogBuilder appendBoolean(CmdProfiles.ProfileOption option, String title, NullBool initValue){
            this.inputs.add(DialogInput.bool(option.toDialogKey(), Component.text(title))
                .initial(initValue.getOrDefault(false))
                .build()
            );
            return this;
        }
        
        @Override
        public PaperDialog build(){
            return new PaperDialog(core, title, holder, profilesPosition, bodies, inputs);
        }
    }
}
