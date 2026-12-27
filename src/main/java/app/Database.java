package app;
import javax.swing.*;
import java.awt.*;
import java.sql.*;
import java.util.*;
import java.io.*;
import java.net.*;
import java.net.http.*;
import java.security.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

final class Database {
    static Connection db() throws SQLException {
        return DriverManager.getConnection(Main.cfg.getProperty("db.url"),Main.cfg.getProperty("db.user"),Main.cfg.getProperty("db.password"));
    }
    static PreparedStatement q(Connection c,String sql,Object... args)throws SQLException {
        var p=c.prepareStatement(sql);
        for (int i=0;
        i<args.length;
        i++)p.setObject(i+1,args[i]);
        return p;
    }
    static void update(String sql,Object...args)throws SQLException {
        try(var c=db();
        var p=q(c,sql,args)) {
            p.executeUpdate();
        }
    }
}
