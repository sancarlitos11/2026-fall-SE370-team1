package com.autodetailflow.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;

import javax.sql.DataSource;

import java.sql.Connection;
import java.sql.Statement;
import java.sql.ResultSet;
import java.sql.SQLException;

import java.util.HashSet;
import java.util.Set;

@Configuration
public class SQLitePaymentMigration {

    private static final Logger logger =
            LoggerFactory.getLogger(SQLitePaymentMigration.class);

    // Run the migration before Hibernate initializes
    @Bean
    public static BeanFactoryPostProcessor paymentMigrationDependency() {

        return beanFactory -> {

            if (beanFactory.containsBeanDefinition(
                    "entityManagerFactory")) {

                var definition = beanFactory.getBeanDefinition(
                        "entityManagerFactory");

                Set<String> dependencies = new HashSet<>();

                if (definition.getDependsOn() != null) {

                    for (String dependency : definition.getDependsOn()) {
                        dependencies.add(dependency);
                    }
                }

                dependencies.add("paymentSchemaInitializer");

                definition.setDependsOn(
                        dependencies.toArray(new String[0]));
            }
        };
    }

    @Bean
    public InitializingBean paymentSchemaInitializer(
            DataSource dataSource) {

        return () -> migrateDatabase(dataSource);
    }

    // Update existing SQLite databases
    private void migrateDatabase(
            DataSource dataSource) throws SQLException {

        try (Connection connection = dataSource.getConnection()) {

            String databaseUrl =
                    connection.getMetaData().getURL();

            // Skip H2 and other databases
            if (databaseUrl == null ||
                    !databaseUrl.startsWith("jdbc:sqlite:")) {

                return;
            }

            // Hibernate creates the table for new databases
            if (!appointmentsTableExists(connection)) {

                logger.info(
                        "New SQLite database detected. " +
                        "Hibernate will create the appointment table.");

                return;
            }

            connection.setAutoCommit(false);

            try {

                Set<String> columns = getAppointmentColumns(connection);

                try (Statement statement = connection.createStatement()) {

                    if (!columns.contains("checkout_reference")) {

                        statement.executeUpdate(
                                "ALTER TABLE appointments " +
                                "ADD COLUMN checkout_reference VARCHAR(36)");
                    }

                    if (!columns.contains("stripe_session_id")) {

                        statement.executeUpdate(
                                "ALTER TABLE appointments " +
                                "ADD COLUMN stripe_session_id VARCHAR(255)");
                    }

                    if (!columns.contains("stripe_payment_intent_id")) {

                        statement.executeUpdate(
                                "ALTER TABLE appointments " +
                                "ADD COLUMN stripe_payment_intent_id VARCHAR(255)");
                    }

                    // Enforce unique checkout references
                    statement.executeUpdate(
                            "CREATE UNIQUE INDEX IF NOT EXISTS " +
                            "ux_checkout_reference " +
                            "ON appointments(checkout_reference)");

                    // Enforce unique Stripe Checkout sessions
                    statement.executeUpdate(
                            "CREATE UNIQUE INDEX IF NOT EXISTS " +
                            "ux_stripe_session_id " +
                            "ON appointments(stripe_session_id)");

                    // Prevent duplicate payment transactions
                    statement.executeUpdate(
                            "CREATE UNIQUE INDEX IF NOT EXISTS " +
                            "ux_stripe_payment_intent_id " +
                            "ON appointments(stripe_payment_intent_id)");
                }

                connection.commit();

                logger.info(
                        "SQLite payment schema migration completed successfully.");

            } catch (SQLException exception) {

                connection.rollback();

                throw exception;

            } finally {

                connection.setAutoCommit(true);
            }
        }
    }

    // Check whether the appointment table already exists
    private boolean appointmentsTableExists(
            Connection connection) throws SQLException {

        try (Statement statement = connection.createStatement();

             ResultSet result = statement.executeQuery(
                     "SELECT name FROM sqlite_master " +
                     "WHERE type = 'table' " +
                     "AND name = 'appointments'")) {

            return result.next();
        }
    }

    // Retrieve existing appointment columns
    private Set<String> getAppointmentColumns(
            Connection connection) throws SQLException {

        Set<String> columns = new HashSet<>();

        try (Statement statement = connection.createStatement();

             ResultSet result = statement.executeQuery(
                     "PRAGMA table_info(appointments)")) {

            while (result.next()) {

                columns.add(result.getString("name"));
            }
        }

        return columns;
    }
}