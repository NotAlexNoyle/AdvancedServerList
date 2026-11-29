package ch.andre601.advancedserverlist.core.profiles.handlers.players.storage;

import ch.andre601.advancedserverlist.core.AdvancedServerList;
import ch.andre601.advancedserverlist.core.profiles.handlers.players.DatabasePlayerHandler;

public class MySQLDBPlayerHandler extends DatabasePlayerHandler{
    public MySQLDBPlayerHandler(AdvancedServerList<?> core){
        super(core, "jdbc:mysql://%s:%d/%s");
    }
    
    @Override
    public void dependencies(){
        super.dependencies();
        
        dependencies.add(new Dependency("org.mariadb.jdbc", "mariadb-java-client", core().versions().get("mariadb")));
        dependencies.add(new Dependency("org.flywaydb", "flyway-mysql", core().versions().get("flyway")));
    }
}
