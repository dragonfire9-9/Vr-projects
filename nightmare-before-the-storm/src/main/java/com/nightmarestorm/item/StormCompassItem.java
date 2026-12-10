package com.nightmarestorm.item;

/**
 * Mara's compass, changed by the crossing: its needle points to the current campaign objective.
 * The needle angle is computed client-side from the synced objective (see client.ClientState).
 */
public class StormCompassItem extends LoreItem {
    public StormCompassItem(Properties props) { super(props); }
}
