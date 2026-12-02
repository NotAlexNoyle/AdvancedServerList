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
        return player("127.0.0.1", "Test", UUID.randomUUID());
    }
    
    protected CachedPlayer player(String ip, String name, UUID uuid){
        logger.info("Created CachedPlayer[ip={}, name={}, uuid={}]", ip, name, uuid.toString());
        return new CachedPlayer(ip, name, uuid);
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
        logger.info("----------------< TEST #1: Player Add >----------------");
        
        CachedPlayer player = player();
        
        logger.info("1.1 Adding Player");
        assertTrue(add(player, insertQuery()));
        
        logger.info("1.2 Retrieving Player");
        assertEquals(player, get());
        
        logger.info("------------------------[ 1/3 ]------------------------");
    }
    
    @Test
    void testPlayerDataUpdate(){
        logger.info("------------< TEST #2: Player Update Data >------------");
        
        CachedPlayer player = player();
        
        logger.info("2.1 Adding Player");
        assertTrue(add(player, insertQuery()));
        
        logger.info("2.2 Testing Player Equality");
        assertEquals(player, get());
        
        logger.info("2.3 Update Player with new Name and UUID");
        String name = "Test2";
        UUID uuid = UUID.randomUUID();
        
        CachedPlayer newPlayer = player("127.0.0.1", name, uuid);
        assertTrue(add(newPlayer, insertQuery()));
        
        logger.info("2.4 Testing new Player Equality");
        CachedPlayer cached = get();
        assertEquals(newPlayer, cached);
        assertNotEquals(player, cached);
        
        logger.info("------------------------[ 2/3 ]------------------------");
    }
    
    @Test
    void testPlayerRemove(){
        logger.info("--------------< TEST #3: Player Remove >---------------");
        
        CachedPlayer player = player();
        
        logger.info("3.1 Adding Player");
        assertTrue(add(player, insertQuery()));
        
        logger.info("3.2 Testing Player Equality");
        assertEquals(player, get());
        
        logger.info("3.3 Remove Player");
        assertTrue(remove(player));
        
        logger.info("3.4 Test Database emptiness");
        assertNull(get());
        
        logger.info("------------------------[ 3/3 ]------------------------");
    }
}
