package pl.marketingshop.web;

import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.SessionScope;

import java.io.Serializable;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Koszyk w sesji: tylko id produktów i ilości – ceny zawsze pobierane z bazy. */
@Component
@SessionScope
public class Cart implements Serializable {

    private final Map<Long, Integer> items = new LinkedHashMap<>();

    public void add(Long productId, int quantity) {
        items.merge(productId, quantity, Integer::sum);
    }

    public void set(Long productId, int quantity) {
        if (quantity <= 0) {
            items.remove(productId);
        } else {
            items.put(productId, quantity);
        }
    }

    public void remove(Long productId) {
        items.remove(productId);
    }

    public void clear() {
        items.clear();
    }

    public Map<Long, Integer> getItems() {
        return Collections.unmodifiableMap(items);
    }

    public int getCount() {
        return items.values().stream().mapToInt(Integer::intValue).sum();
    }
}
