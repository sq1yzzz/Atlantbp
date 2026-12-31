package world.atlant.quest.db;

import world.atlant.quest.model.PlayerData;
import java.io.File;
import java.sql.*;
import java.util.UUID;
import java.util.concurrent.*;

public final class Database {
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Connection con;

    public Database(File folder) throws Exception {
        folder.mkdirs();
        Class.forName("org.sqlite.JDBC");
        con = DriverManager.getConnection("jdbc:sqlite:" + new File(folder, "data.db").getAbsolutePath());
        try (Statement s = con.createStatement()) {
            s.execute("CREATE TABLE IF NOT EXISTS players(uuid TEXT PRIMARY KEY, data TEXT NOT NULL)");
        }
    }
    public CompletableFuture<PlayerData> load(UUID id) {
        return CompletableFuture.supplyAsync(() -> {
            try (PreparedStatement s = con.prepareStatement("SELECT data FROM players WHERE uuid=?")) {
                s.setString(1, id.toString());
                try (ResultSet r = s.executeQuery()) { return PlayerData.parse(r.next() ? r.getString(1) : null); }
            } catch (SQLException e) { throw new CompletionException(e); }
        }, io);
    }
    public void save(UUID id, PlayerData data) {
        String text = data.serialize();
        io.execute(() -> {
            try (PreparedStatement s = con.prepareStatement("INSERT OR REPLACE INTO players VALUES(?,?)")) {
                s.setString(1, id.toString());
                s.setString(2, text);
                s.executeUpdate();
            } catch (SQLException e) { e.printStackTrace(); }
        });
    }
    public void close() {
        io.shutdown();
        try {
            io.awaitTermination(10, TimeUnit.SECONDS);
            con.close();
        } catch (Exception e) { e.printStackTrace(); }
    }
}
