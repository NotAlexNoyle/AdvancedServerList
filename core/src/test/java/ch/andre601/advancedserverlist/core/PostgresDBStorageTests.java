package ch.andre601.advancedserverlist.core;

import ch.andre601.advancedserverlist.core.profiles.handlers.players.Queries;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.flywaydb.core.api.FlywayException;
import org.postgresql.ds.PGSimpleDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.sql.SQLException;

@Testcontainers
public class PostgresDBStorageTests extends AbstractDatabaseStorageTests{
    
    @Container
    static final PostgreSQLContainer database = new PostgreSQLContainer("postgres:latest")
        .withDatabaseName("playercache")
        .withUsername("test")
        .withPassword("test");
    
    @Override
    protected void setupDatabase() throws SQLException, FlywayException{
        logger.info("Setting up PostgreSQL Database...");
        PGSimpleDataSource source = new PGSimpleDataSource();
        source.setURL(database.getJdbcUrl());
        source.setUser(database.getUsername());
        source.setPassword(database.getPassword());
        
        HikariConfig config = new HikariConfig();
        config.setDataSource(source);
        
        this.dataSource = new HikariDataSource(config);
        
        setupFlyway();
        
        logger.info("PostgreSQL Database setup complete!");
    }
    
    @Override
    protected Queries insertQuery(){
        return Queries.INSERT_PLAYER_POSTGRES;
    }
}
