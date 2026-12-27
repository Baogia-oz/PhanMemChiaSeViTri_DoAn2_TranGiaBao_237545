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
import com.google.gson.*;

final class ApiClient {
    static final Gson gson = new Gson();
    static String get(String url)throws Exception {
        var r=HttpClient.newHttpClient().send(HttpRequest.newBuilder(URI.create(url)).timeout(java.time.Duration.ofSeconds(30)).GET().build(),HttpResponse.BodyHandlers.ofString());
        if(r.statusCode()/100!=2)throw new Exception("HERE API HTTP "+r.statusCode());
        return r.body();
    }
    static String enc(String v) {
        return URLEncoder.encode(v,java.nio.charset.StandardCharsets.UTF_8);
    }
    static String post(String url,JsonObject body,Map<String,String> headers)throws Exception {
        var builder=HttpRequest.newBuilder(URI.create(url)).timeout(java.time.Duration.ofSeconds(40)).header("Content-Type","application/json");
        headers.forEach(builder::header);
        var r=HttpClient.newHttpClient().send(builder.POST(HttpRequest.BodyPublishers.ofString(gson.toJson(body))).build(),HttpResponse.BodyHandlers.ofString());
        if(r.statusCode()/100!=2)throw new Exception("API HTTP "+r.statusCode());
        return r.body();
    }
}
