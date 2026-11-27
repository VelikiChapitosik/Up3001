package airport;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {

    private static final String HOST = "localhost:3306";
    private static final String DATABASE = "airport";
    private static final String USER = "root";
    private static final String PASSWORD = "";

    public static Connection getConnection() throws SQLException {

        String url;
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            url = "jdbc:mysql://" + HOST + "/" + DATABASE
                    + "?useUnicode=true&characterEncoding=UTF-8&serverTimezone=UTC&connectTimeout=3000&socketTimeout=5000";
        } catch (ClassNotFoundException e) {
            try {
                Class.forName("org.mariadb.jdbc.Driver");
                url = "jdbc:mariadb://" + HOST + "/" + DATABASE
                        + "?connectTimeout=3000&socketTimeout=5000";
            } catch (ClassNotFoundException ex) {
                throw new SQLException("Базу подключи");
            }
        }
        return DriverManager.getConnection(url, USER, PASSWORD);
    }
}
