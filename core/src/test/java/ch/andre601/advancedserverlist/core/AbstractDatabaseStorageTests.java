package ch.andre601.advancedserverlist.core;

import ch.andre601.advancedserverlist.core.objects.CachedPlayer;
import ch.andre601.advancedserverlist.core.profiles.handlers.players.Queries;
import com.zaxxer.hikari.HikariDataSource;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public abstract class AbstractDatabaseStorageTests{
    
    protected final Logger logger = LoggerFactory.getLogger(getClass());
    protected HikariDataSource dataSource;
    
    protected abstract void setupDatabase() throws SQLException;
    
    protected abstract Queries insertQuery();
    
    protected boolean setupFlyway(){
        logger.info("Setting up Flyway...");
        try{
            Flyway.configure()
                .dataSource(dataSource)
                .locations("db_migrations")
                .loggers("slf4j")
                .validateMigrationNaming(true)
                .failOnMissingLocations(true)
                .load()
                .migrate();
            
            return true;
        }catch(FlywayException ex){
            logger.error("Flyway setup failed!", ex);
            return false;
        }
    }
    
    protected boolean add(CachedPlayer player, Queries query){
        logger.info("Adding player with query '{}' and Player {}...", query.getQuery(), player);
        try(Connection connection = dataSource.getConnection();
            PreparedStatement statement = query.statement(connection)){
            statement.setString(1, player.ip());
            statement.setString(2, player.uuid().toString());
            statement.setString(3, player.name());
            
            return statement.executeUpdate() != 0;
        }catch(SQLException ex){
            logger.error("Query Add action failed!", ex);
            return false;
        }
    }
    
    protected CachedPlayer get(){
        logger.info("Getting players with query '{}'...", Queries.GET_PLAYERS.getQuery());
        try(Connection connection = dataSource.getConnection();
            PreparedStatement statement = Queries.GET_PLAYERS.statement(connection)){
            try(ResultSet set = statement.executeQuery()){
                while(set.next()){
                    UUID uuid;
                    try{
                        uuid = UUID.fromString(set.getString("uuid"));
                    }catch(IllegalArgumentException ex){
                        continue;
                    }
                    
                    CachedPlayer fetched = new CachedPlayer(
                        set.getString("ip"),
                        set.getString("name"),
                        uuid
                    );
                    
                    logger.info("Retrieved Player {}", fetched);
                    return fetched;
                }
                
                logger.info("No player retrieved. Returning null...");
                return null;
            }
        }catch(SQLException ex){
            logger.error("Query Get action failed!", ex);
            return null;
        }
    }
    
    protected boolean remove(CachedPlayer player){
        logger.info("Removing Player {} with Query '{}'...", player, Queries.REMOVE_PLAYER.getQuery());
        try(Connection connection = dataSource.getConnection();
            PreparedStatement statement = Queries.REMOVE_PLAYER.statement(connection)){
            statement.setString(1, player.uuid().toString());
            
            return statement.executeUpdate() != 0;
        }catch(SQLException ex){
            logger.error("Query Remove action failed!", ex);
            return false;
        }
    }
    
    protected CachedPlayer player(){
        return player("127.0.0.1", "Test");
    }
    
    protected CachedPlayer player(String ip, String name){
        return new CachedPlayer(ip, name, UUID.randomUUID());
    }
    
    @BeforeEach
    void prepare() throws SQLException{
        setupDatabase();
    }
    
    @AfterEach
    void finish(){
        logger.info("Cleaning up...");
        if(dataSource != null)
            dataSource.close();
    }
    
    @Test
    void testPlayerAddPersistence(){
        logger.info("==== TEST: Player Add Persistence [Start] ====");
        
        CachedPlayer player = player();
        logger.info("Testing with Player {}", player.toString());
        
        assertTrue(add(player, insertQuery()));
        logger.info("Player added. Testing persistence...");
        
        assertEquals(player, get());
        logger.info("==== TEST: Player Add Persistence [End] ====");
    }
    
    @Test
    void testPlayerRemove(){
        logger.info("==== TEST: Player Remove [Start] ====");
        
        CachedPlayer player = player();
        logger.info("Testing with Player {}", player);
        
        assertTrue(add(player, insertQuery()));
        logger.info("Player added. Ensuring existence in Database...");
        
        assertEquals(player, get());
        logger.info("Player in Database. Testing removal...");
        
        assertTrue(remove(player));
        logger.info("Player removed. Testing Database emptiness...");
        
        assertNull(get());
        logger.info("Database empty!");
        
        logger.info("==== TEST: Player Remove [End] ====");
    }
}
