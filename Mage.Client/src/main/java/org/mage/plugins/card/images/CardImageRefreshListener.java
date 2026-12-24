package org.mage.plugins.card.images;

import java.util.Set;

/**
 * Images: listener notified when card images, mana/set symbols, or card rendering settings change
 * <p>
 * Delivery contract:
 * - always invoked on the Swing Event Dispatch Thread (EDT)
 * - updatedCardKeys == null or empty signals a global refresh (all cards, render mode, and symbols)
 * - non-empty updatedCardKeys signals targeted updates for the matching canonical card keys
 *
 * @author JayDi85
 */
@FunctionalInterface
public interface CardImageRefreshListener {

    void onCardImagesUpdated(Set<String> updatedCardKeys);
}
