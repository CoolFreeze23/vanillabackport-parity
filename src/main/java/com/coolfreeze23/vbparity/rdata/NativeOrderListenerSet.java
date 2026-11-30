package com.coolfreeze23.vbparity.rdata;

import java.util.AbstractSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.CriterionTrigger;

/**
 * DATA-A03: a player's listeners for one trigger, kept in a {@code HashMap} keyed by (advancement, criterion) exactly
 * like native {@code PlayerAdvancements.activeTriggers} ({@code record TriggerInstanceKey(AdvancementHolder, String)}).
 * Iteration therefore follows the same deterministic bucket order as native, instead of the identity-hash order of the
 * 1.21.1 {@code HashSet<Listener>} (the listener's trigger instance holds predicates without {@code hashCode}).
 */
public final class NativeOrderListenerSet<T extends net.minecraft.advancements.CriterionTriggerInstance> extends AbstractSet<CriterionTrigger.Listener<T>> {
    /** Same components, so the same record hash, as native {@code PlayerAdvancements.TriggerInstanceKey}. */
    private record Key(AdvancementHolder advancement, String criterion) {
    }

    private final Map<Key, CriterionTrigger.Listener<T>> map = new HashMap<>();

    private static Key key(Object o) {
        return o instanceof CriterionTrigger.Listener<?> l ? new Key(l.advancement(), l.criterion()) : null;
    }

    @Override
    public boolean add(CriterionTrigger.Listener<T> listener) {
        Key key = key(listener);
        if (this.map.containsKey(key)) {
            // native put replaces the instance for the same key; the 1.21.1 set kept an equal listener: keep the stored one
            // unless it is a different instance (a reload), as native would hold the new instance
            CriterionTrigger.Listener<T> old = this.map.get(key);
            if (old.equals(listener)) {
                return false;
            }
        }
        this.map.put(key, listener);
        return true;
    }

    @Override
    public boolean remove(Object o) {
        Key key = key(o);
        if (key == null) {
            return false;
        }
        CriterionTrigger.Listener<T> old = this.map.get(key);
        if (old != null && old.equals(o)) {
            this.map.remove(key);
            return true;
        }
        return false;
    }

    @Override
    public boolean contains(Object o) {
        Key key = key(o);
        return key != null && o.equals(this.map.get(key));
    }

    @Override
    public Iterator<CriterionTrigger.Listener<T>> iterator() {
        return this.map.values().iterator();
    }

    @Override
    public int size() {
        return this.map.size();
    }

    @Override
    public void clear() {
        this.map.clear();
    }
}
