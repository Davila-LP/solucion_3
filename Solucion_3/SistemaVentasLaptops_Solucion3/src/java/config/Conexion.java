package config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class Conexion {
    private Connection con;
    private final String bd = "sistema_laptops";
    private final String url = "jdbc:postgresql://localhost:5432/" + bd;
    private final String user = "postgres";
    private final String pass = "root";

    public Connection getConnection() {
        try {
            Class.forName("org.postgresql.Driver");
            con = DriverManager.getConnection(url, user, pass);
        } catch (ClassNotFoundException | SQLException e) {
            System.err.println("Error de conexión a la base de datos: " + e.getMessage());
        }
        return con;
    }
}
