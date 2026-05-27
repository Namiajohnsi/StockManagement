package com.stock.util;

import java.io.File;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.Statement;

public class DbUpdater {
    public static void main(String[] args) {
        try {
            File sqlFile = new File("d:/OOSE/schema_updates.sql");
            String sqlContent = new String(Files.readAllBytes(sqlFile.toPath()));
            String[] commands = sqlContent.split(";");

            try (Connection conn = DBConnection.getConnection();
                    Statement stmt = conn.createStatement()) {

                for (String command : commands) {
                    if (command.trim().length() > 0) {
                        System.out.println("Executing: " + command.trim());
                        stmt.execute(command);
                    }
                }
                System.out.println("Database update completed successfully.");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
