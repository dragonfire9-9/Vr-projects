package com.nightmarestorm.client.lobby;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

/** A lobby as the service describes it. */
public record LobbyInfo(String code, String name, String host, String visibility, boolean inviteOnly, boolean locked,
                        int maxPlayers, int players, String chapter, String state, List<Member> members) {
    public record Member(String name, String role, String state) {
        public boolean host() { return role.equals("HOST"); }
        public boolean cohost() { return role.equals("COHOST"); }
    }

    public static LobbyInfo of(JsonObject o) {
        List<Member> ms = new ArrayList<>();
        if (o.has("members")) for (JsonElement e : o.getAsJsonArray("members")) {
            JsonObject m = e.getAsJsonObject();
            ms.add(new Member(m.get("name").getAsString(), m.get("role").getAsString(), m.get("state").getAsString()));
        }
        return new LobbyInfo(o.get("code").getAsString(), o.get("name").getAsString(), o.get("host").getAsString(),
                o.get("visibility").getAsString(), o.get("inviteOnly").getAsBoolean(), o.get("locked").getAsBoolean(),
                o.get("maxPlayers").getAsInt(), o.get("players").getAsInt(), o.get("chapter").getAsString(), o.get("state").getAsString(), ms);
    }

    public boolean isPublic() { return visibility.equals("PUBLIC"); }
    public Member member(String name) { for (Member m : members) if (m.name.equals(name)) return m; return null; }
}
