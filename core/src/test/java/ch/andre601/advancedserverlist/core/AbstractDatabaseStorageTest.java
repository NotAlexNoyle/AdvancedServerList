package ch.andre601.advancedserverlist.core;

import ch.andre601.advancedserverlist.core.objects.CachedPlayer;
import ch.andre601.advancedserverlist.core.profiles.handlers.players.Queries;
import com.zaxxer.hikari.HikariDataSource;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.junit.jupiter.api.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public abstract class AbstractDatabaseStorageTest{
    
    protected final Logger logger = LoggerFactory.getLogger(getClass());
    protected HikariDataSource dataSource;
    
    protected abstract void setupDatabase() throws SQLException;
    
    protected abstract Queries insertQuery();
    
    protected void setupFlyway() throws FlywayException{
        logger.info("Setting up Flyway...");
        Flyway.configure()
            .dataSource(dataSource)
            .locations("db_migrations")
            .loggers("slf4j")
            .validateMigrationNaming(true)
            .failOnMissingLocations(true)
            .load()
            .migrate();
    }
    
    protected boolean add(CachedPlayer player, Queries query) throws SQLException{
        logger.info("Adding player with query '{}' and Player {}...", query.getQuery(), player);
        try(Connection connection = dataSource.getConnection();
            PreparedStatement statement = query.statement(connection)){
            statement.setString(1, player.ip());
            statement.setString(2, player.uuid().toString());
            statement.setString(3, player.name());
            
            return statement.executeUpdate() != 0;
        }
    }
    
    protected List<CachedPlayer> get() throws SQLException{
        logger.info("Getting players with query '{}'...", Queries.GET_PLAYERS.getQuery());
        
        List<CachedPlayer> players = new ArrayList<>();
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
                    
                    players.add(new CachedPlayer(
                        set.getString("ip"),
                        set.getString("name"),
                        uuid
                    ));
                }
            }
        }
        
        if(players.isEmpty())
            logger.info("No players retrieved.");
        
        logger.info("Retrieved {} player(s) from Database:", players.size());
        players.forEach(player -> logger.info(player.toString()));
        return players;
    }
    
    protected boolean remove(CachedPlayer player) throws SQLException{
        logger.info("Removing Player {} with Query '{}'...", player, Queries.REMOVE_PLAYER.getQuery());
        try(Connection connection = dataSource.getConnection();
            PreparedStatement statement = Queries.REMOVE_PLAYER.statement(connection)){
            statement.setString(1, player.uuid().toString());
            
            return statement.executeUpdate() != 0;
        }
    }
    
    protected void cleanup() throws SQLException{
        logger.info("Cleanup Database...");
        
        try(Connection connection = dataSource.getConnection();
            PreparedStatement statement = connection.prepareStatement("DELETE FROM player_cache")){
            statement.executeUpdate();
        }
    }
    
    protected CachedPlayer player(){
        return player("127.0.0.1", "Test", UUID.randomUUID());
    }
    
    protected CachedPlayer player(String ip){
        return player(ip, "Test", UUID.randomUUID());
    }
    
    protected CachedPlayer player(String ip, String name, UUID uuid){
        logger.info("Created CachedPlayer[ip={}, name={}, uuid={}]", ip, name, uuid.toString());
        return new CachedPlayer(ip, name, uuid);
    }
    
    protected CachedPlayer getFirst() throws SQLException{
        return get().stream().findFirst().orElse(null);
    }
    
    @BeforeAll
    void prepare() throws SQLException{
        setupDatabase();
    }
    
    @BeforeEach
    void cleanupDatabase() throws SQLException{
        cleanup();
    }
    
    @AfterAll
    void finish(){
        logger.info("Finishing...");
        if(dataSource != null)
            dataSource.close();
    }
    
    @Test
    @Order(1)
    void testPlayerAddPersistence() throws SQLException{
        logger.info("----------------< TEST #1: Player Add >----------------");
        
        CachedPlayer player = player();
        
        logger.info("1.1 Adding Player");
        assertTrue(add(player, insertQuery()));
        
        logger.info("1.2 Retrieving Player");
        assertEquals(player, getFirst());
        
        logger.info("------------------------[ 1/4 ]------------------------");
    }
    
    @Test
    @Order(2)
    void testPlayerDataUpdate() throws SQLException{
        logger.info("------------< TEST #2: Player Update Data >------------");
        
        CachedPlayer player = player();
        
        logger.info("2.1 Adding Player");
        assertTrue(add(player, insertQuery()));
        
        logger.info("2.2 Testing Player Equality");
        assertEquals(player, getFirst());
        
        logger.info("2.3 Update Player with new Name and UUID");
        String name = "Test2";
        UUID uuid = UUID.randomUUID();
        
        CachedPlayer newPlayer = player("127.0.0.1", name, uuid);
        assertTrue(add(newPlayer, insertQuery()));
        
        logger.info("2.4 Testing new Player Equality");
        CachedPlayer cached = getFirst();
        assertEquals(newPlayer, cached);
        assertNotEquals(player, cached);
        
        logger.info("------------------------[ 2/4 ]------------------------");
    }
    
    @Test
    @Order(3)
    void testPlayerRemove() throws SQLException{
        logger.info("--------------< TEST #3: Player Remove >---------------");
        
        CachedPlayer player = player();
        
        logger.info("3.1 Adding Player");
        assertTrue(add(player, insertQuery()));
        
        logger.info("3.2 Testing Player Equality");
        assertEquals(player, getFirst());
        
        logger.info("3.3 Remove Player");
        assertTrue(remove(player));
        
        logger.info("3.4 Test Database emptiness");
        assertTrue(get().isEmpty());
        
        logger.info("------------------------[ 3/4 ]------------------------");
    }
    
    @Test
    @Order(4)
    void testMultiplePlayerAddPersistence() throws SQLException{
        logger.info("-----------< TEST #4: Player Add Multiple >------------");
        
        CachedPlayer player1 = player("192.0.2.0");
        CachedPlayer player2 = player("192.0.2.1");
        CachedPlayer player3 = player("192.0.2.2");
        
        logger.info("4.1 Adding Players");
        assertTrue(add(player1, insertQuery()));
        assertTrue(add(player2, insertQuery()));
        assertTrue(add(player3, insertQuery()));
        
        logger.info("4.2 Testing Set equality");
        assertEquals(
            Set.of(player1, player2, player3),
            new HashSet<>(get())
        );
        logger.info("------------------------[ 4/4 ]------------------------");
        
    }
}
