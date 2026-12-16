package ch.andre601.advancedserverlist.core.parsing;

import ch.andre601.advancedserverlist.core.AdvancedServerList;
import ch.andre601.advancedserverlist.core.interfaces.PluginLogger;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import net.kyori.adventure.text.flattener.ComponentFlattener;
import net.kyori.adventure.text.flattener.FlattenerListener;
import net.kyori.adventure.text.format.Style;
import net.kyori.adventure.text.format.TextDecoration;
import org.jspecify.annotations.NonNull;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class TextCenterUtil{
    private final ComponentFlattener componentFlattener = ComponentFlattener.textOnly();
    
    private final double maxWidth = 270.0; // Max width of the MOTD
    private volatile Map<String, FontInfo> charWidths = new HashMap<>();
    
    private final AdvancedServerList<?> core;
    private final Path fontsDirectory;
    private final PluginLogger logger;
    
    public TextCenterUtil(AdvancedServerList<?> core){
        this.core = core;
        this.fontsDirectory = core.plugin().folderPath().resolve("fonts");
        this.logger = core.plugin().pluginLogger();
    }
    
    public void load(){
        ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "AdvancedServerList-Fontloader");
            t.setDaemon(true);
            return t;
        });
        
        CompletableFuture.runAsync(() -> {
            downloadFonts();
            charWidths = loadFontWidths();
        }, executor).whenComplete((result, exception) -> {
            executor.shutdown();
            
            if(exception != null){
                logger.warn("Failed to initialize Fonts loading! Cause: %s", exception.getMessage());
                if(core.fileHandler().getBoolean("debug"))
                    logger.warn("Stacktrace:", exception);
            }
        });
    }
    
    public String centerText(String text){
        if(!text.toLowerCase(Locale.ROOT).startsWith("<center>"))
            return text;
        
        if(defaultFont() == null)
            return text;
        
        text = text.substring("<center>".length());
        
        TextFlattenerListener listener = new TextFlattenerListener(this);
        componentFlattener.flatten(ComponentParser.text(text).toComponent(), listener);
        
        double width = listener.width();
        
        if(width >= maxWidth)
            return text;
        
        return padding(width) + text;
    }
    
    private double charWidth(int codePoint, boolean isBold, String font){
        FontInfo fontInfo = charWidths.getOrDefault(font.toLowerCase(Locale.ROOT), defaultFont());
        if(fontInfo == null)
            return -1.0;
        
        String character = new String(Character.toChars(codePoint));
        
        FontCharacter info = fontInfo.chars() == null
            ? fontInfo.missing_char()
            : fontInfo.chars().getOrDefault(character, fontInfo.missing_char());
        
        if(info == null)
            return -1.0;
        
        return info.width() + (isBold ? info.bold_offset() : 0.0);
    }
    
    private FontInfo defaultFont(){
        return charWidths.get("minecraft:default");
    }
    
    private String padding(double length){
        double remainder = maxWidth - length;
        int padding = (int)Math.max(0, Math.floor(remainder / 2.0) - 1);
        
        // 4 is space width.
        return " ".repeat(Math.floorDiv(padding, 4));
    }
    
    private void downloadFonts(){
        logger.info("[-] Downloading Font Width files...");
        Path marker = fontsDirectory.resolve(".fonts-downloaded");
        if(Files.exists(marker)){
            logger.info("[-] Font Width files already downloaded. Skipping...");
            return;
        }
        
        try{
            Files.createDirectories(fontsDirectory);
            
            try(HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL)
                .connectTimeout(Duration.ofSeconds(15)).build()){
                HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://codeload.github.com/Owen1212055/mc-fonts/zip/refs/heads/main"))
                    .GET()
                    .build();
                
                HttpResponse<InputStream> response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
                
                if(response.statusCode() != 200){
                    response.body().close();
                    
                    logger.failure(
                        "Received HTTP Status Code %d when downloading font widths.",
                        response.statusCode()
                    );
                    
                    return;
                }
                
                try(ZipInputStream zip = new ZipInputStream(response.body())){
                    ZipEntry entry;
                    
                    while((entry = zip.getNextEntry()) != null){
                        if(entry.isDirectory())
                            continue;
                        
                        String name = entry.getName().replace('\\', '/');
                        if(!name.endsWith(".json"))
                            continue;
                        
                        int fontIndex = name.indexOf("/fonts/");
                        String relativePath;
                        
                        if(fontIndex >= 0){
                            relativePath = name.substring(fontIndex + "/fonts/".length());
                        }else
                        if(name.startsWith("fonts/")){
                            relativePath = name.substring("fonts/".length());
                        }else{
                            continue;
                        }
                        
                        if(relativePath.isBlank())
                            continue;
                        
                        if(relativePath.toLowerCase(Locale.ROOT).startsWith("minecraft_")){
                            // Remove minecraft_ file prefix for vanilla fonts.
                            relativePath = relativePath.substring("minecraft_".length());
                        }
                        
                        Path relative = Path.of(relativePath);
                        if(relative.isAbsolute() || relative.startsWith(".."))
                            continue;
                        
                        if(relative.getNameCount() == 1)
                            relative = Path.of("minecraft").resolve(relative);
                        
                        Path output = fontsDirectory.resolve(relative).normalize();
                        
                        if(!output.startsWith(fontsDirectory.normalize()))
                            continue;
                        
                        if(Files.exists(output))
                            continue;
                        
                        Files.createDirectories(output.getParent());
                        
                        Path tempFile = Files.createTempFile(output.getParent(), "font", ".tmp");
                        
                        try{
                            Files.copy(zip, tempFile, StandardCopyOption.REPLACE_EXISTING);
                            
                            Files.move(tempFile, output);
                            logger.success(
                                "Created file %s.",
                                output.toFile().getName()
                            );
                        }finally{
                            Files.deleteIfExists(tempFile);
                        }
                    }
                }
                
                Files.createFile(marker);
                logger.success("Successfully downloaded Minecraft Fonts");
            }
        }catch(IOException | InterruptedException ex){
            if(ex instanceof InterruptedException)
                Thread.currentThread().interrupt();
            
            logger.failure("Encountered Exception while downloading Fonts. %s", ex.getMessage());
            
            if(core.fileHandler().getBoolean("debug"))
                logger.warn("Stacktrace:", ex);
        }
    }
    
    private Map<String, FontInfo> loadFontWidths(){
        logger.info("[-] Loading Font Widths Files...");
        Map<String, FontInfo> fonts = new HashMap<>();
        if(!Files.isDirectory(fontsDirectory)){
            logger.info("[-] No fonts directory present. Skipping...");
            return fonts;
        }
        
        Gson gson = new Gson();
        
        try(Stream<Path> paths = Files.walk(fontsDirectory)){
            paths.filter(path -> path.toString().endsWith(".json"))
                .forEach(path -> {
                    Path relative = fontsDirectory.relativize(path);
                    if(relative.getNameCount() < 2)
                        return;
                    
                    String namespace = relative.getName(0).toString();
                    String fontName = relative.subpath(1, relative.getNameCount()).toString().replace('\\', '/');
                    
                    // Remove the '.json' file extension.
                    fontName = fontName.substring(0, fontName.length() - 5);
                    try(BufferedReader reader = Files.newBufferedReader(path)){
                        FontInfo font = gson.fromJson(reader, FontInfo.class);
                        
                        String fontKey = namespace + ":" + fontName;
                        if(font != null && font.missing_char() != null)
                            fonts.put(fontKey.toLowerCase(Locale.ROOT), font);
                    }catch(IOException | JsonParseException ex){
                        logger.failure("Encountered Exception while loading font widths. %s", ex.getMessage());
                        
                        if(core.fileHandler().getBoolean("debug"))
                            logger.warn("Stacktrace:", ex);
                    }
                });
        }catch(IOException ex){
            logger.failure("Encountered IOException while loading fonts. %s", ex.getMessage());
            
            if(core.fileHandler().getBoolean("debug"))
                logger.warn("Stacktrace:", ex);
        }
        
        logger.success("Loaded %d Font Width files.", fonts.size());
        
        return fonts;
    }
    
    private static class TextFlattenerListener implements FlattenerListener{
        
        private double width = 0.0;
        private boolean isBold = false;
        private String font = "minecraft:default";
        
        private final TextCenterUtil instance;
        
        public TextFlattenerListener(TextCenterUtil instance){
            this.instance = instance;
        }
        
        @Override
        public void pushStyle(@NonNull Style style){
            if(style.hasDecoration(TextDecoration.BOLD))
                isBold = true;
            
            if(style.font() != null)
                font = style.font().asString();
        }
        
        @Override
        public void component(String text){
            for(int i = 0; i < text.length();){
                int codePoint = text.codePointAt(i);
                
                width += instance.charWidth(codePoint, isBold, font);
                
                i += Character.charCount(codePoint);
            }
        }
        
        @Override
        public void popStyle(@NonNull Style style){
            if(style.hasDecoration(TextDecoration.BOLD))
                isBold = false;
        }
        
        public double width(){
            return width;
        }
    }
    
    private record FontInfo(FontCharacter missing_char, Map<String, FontCharacter> chars){}
    
    private record FontCharacter(double width, double bold_offset, double shadow_offset){}
}
