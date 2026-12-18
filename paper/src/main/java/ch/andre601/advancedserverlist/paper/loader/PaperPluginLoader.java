package ch.andre601.advancedserverlist.paper.loader;

import io.papermc.paper.plugin.loader.PluginClasspathBuilder;
import io.papermc.paper.plugin.loader.PluginLoader;
import io.papermc.paper.plugin.loader.library.impl.MavenLibraryResolver;
import org.eclipse.aether.artifact.DefaultArtifact;
import org.eclipse.aether.graph.Dependency;
import org.eclipse.aether.repository.RemoteRepository;

public class PaperPluginLoader implements PluginLoader{
    @Override
    public void classloader(PluginClasspathBuilder classpathBuilder){
        final MavenLibraryResolver resolver = new MavenLibraryResolver();
        resolver.addRepository(new RemoteRepository.Builder(
            "central",
            "default",
            MavenLibraryResolver.MAVEN_CENTRAL_DEFAULT_MIRROR
        ).build());
        
        // Newer versions of Paper 26.4 use a Geyser fork, breaking ASL's usage of it...
        resolver.addDependency(new Dependency(
            new DefaultArtifact("org.spongepowered:configurate-yaml:4.2.0"),
            null
        ));
        
        classpathBuilder.addLibrary(resolver);
    }
}
