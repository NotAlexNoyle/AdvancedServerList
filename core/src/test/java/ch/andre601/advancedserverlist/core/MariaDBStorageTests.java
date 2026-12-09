package ch.andre601.advancedserverlist.core;

import ch.andre601.advancedserverlist.core.profiles.handlers.players.Queries;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.flywaydb.core.api.FlywayException;
import org.mariadb.jdbc.MariaDbDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mariadb.MariaDBContainer;

import java.sql.SQLException;

@Testcontainers
public class MariaDBStorageTests extends AbstractDatabaseStorageTests{
    
    @Container
    static MariaDBContainer database = new MariaDBContainer("mariadb:11.4")
        .withDatabaseName("playercache")
        .withUsername("test")
        .withPassword("test");
    
    @Override
    protected void setupDatabase() throws SQLException, FlywayException{
        logger.info("Setting up MariaDB Database...");
        MariaDbDataSource source = new MariaDbDataSource();
        source.setUrl(database.getJdbcUrl());
        source.setUser(database.getUsername());
        source.setPassword(database.getPassword());
        
        HikariConfig config = new HikariConfig();
        config.setDataSource(source);
        
        this.dataSource = new HikariDataSource(config);
        
        setupFlyway();
        
        logger.info("MariaDB Database setup complete!");
    }
    
    @Override
    protected Queries insertQuery(){
        return Queries.INSERT_PLAYER_MYSQL;
    }
}
