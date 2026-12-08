package com.nightmarestorm.entity;

/**
 * Entities driven by the skeletal animation system. {@code actionData} packs a one-shot action:
 * (sequence << 8) | actionIndex. The client fires the clip whenever the sequence changes.
 */
public interface AnimatedEntity {
    int actionData();
}
