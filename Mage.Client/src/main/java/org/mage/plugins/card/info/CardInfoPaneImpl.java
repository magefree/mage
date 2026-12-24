package org.mage.plugins.card.info;

import java.awt.Component;
import java.lang.ref.WeakReference;
import java.util.Set;
import javax.swing.JEditorPane;
import javax.swing.SwingUtilities;
import mage.client.util.GUISizeHelper;
import mage.client.util.gui.GuiDisplayUtil;
import mage.client.util.gui.GuiDisplayUtil.TextLines;
import mage.components.CardInfoPane;
import mage.view.CardView;
import org.mage.card.arcane.UI;
import org.mage.plugins.card.images.CardImageRefreshListener;
import org.mage.plugins.card.images.ImageRefreshManager;

/**
 * GUI: card info pane for displaying card rules (example: text mode for popup card). Supports drawing mana symbols.
 *
 * @author nantuko, JayDi85
 */
public class CardInfoPaneImpl extends JEditorPane implements CardInfoPane, CardImageRefreshListener {

    public static final int TOOLTIP_WIDTH_MIN = 160;

    public static final int TOOLTIP_HEIGHT_MIN = 120;
    public static final int TOOLTIP_HEIGHT_MAX = 300;

    public static final int TOOLTIP_BORDER_WIDTH = 80;

    private int type;

    private int addWidth;
    private int addHeight;
    private boolean setSize = false;
    private CardView lastCard;
    private WeakReference<Component> lastContainerRef;

    public CardInfoPaneImpl() {
        UI.setHTMLEditorKit(this);
        setEditable(false);
        setGUISize();
        ImageRefreshManager.register(this);
    }

    public void changeGUISize() {
        setGUISize();
        this.revalidate();
        this.repaint();
    }

    private void setGUISize() {
        addWidth = GUISizeHelper.cardTooltipLargeTextWidth;
        addHeight = GUISizeHelper.cardTooltipLargeTextHeight;
        setSize = true;
    }

    @Override
    public void setCard(final CardView card, final Component container) {
        this.lastCard = card;
        this.lastContainerRef = container != null ? new WeakReference<>(container) : null;
        try {
            SwingUtilities.invokeLater(() -> renderCard(card, container));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public void onCardImagesUpdated(Set<String> updatedCardKeys) {
        if (lastCard == null) {
            return;
        }
        boolean globalRefresh = updatedCardKeys == null || updatedCardKeys.isEmpty();
        if (!globalRefresh && !ImageRefreshManager.matchesCard(lastCard, updatedCardKeys)) {
            return;
        }
        Component container = lastContainerRef != null ? lastContainerRef.get() : null;
        renderCard(lastCard, container);
    }

    private void renderCard(CardView card, Component container) {
        if (card == null) {
            return;
        }
        TextLines textLines = GuiDisplayUtil.getTextLinesfromCardView(card);
        StringBuilder buffer = GuiDisplayUtil.getRulesFromCardView(card, textLines);
        resizeTooltipIfNeeded(container, textLines.getBasicTextLength(), textLines.getLines().size());
        setText(buffer.toString());
        setCaretPosition(0);
        revalidate();
        repaint();
    }

    private void resizeTooltipIfNeeded(Component container, int ruleLength, int rules) {
        // TODO: fix bug with long image path here?
        if (container == null) {
            return;
        }
        boolean makeBig = (rules > 5 || ruleLength > 350);
        if (setSize) {
            if (makeBig) {
                type = 0;
            } else {
                type = 1;
            }
        }
        if (makeBig && type == 0) {
            type = 1;
            container.setSize(
                    addWidth + TOOLTIP_WIDTH_MIN + TOOLTIP_BORDER_WIDTH,
                    addHeight + TOOLTIP_HEIGHT_MAX + TOOLTIP_BORDER_WIDTH
            );
            this.setSize(addWidth + TOOLTIP_WIDTH_MIN,
                    addHeight + TOOLTIP_HEIGHT_MAX);
        } else if (!makeBig && type == 1) {
            type = 0;
            container.setSize(
                    addWidth + TOOLTIP_WIDTH_MIN + TOOLTIP_BORDER_WIDTH,
                    addHeight + TOOLTIP_HEIGHT_MIN + TOOLTIP_BORDER_WIDTH
            );
            this.setSize(addWidth + TOOLTIP_WIDTH_MIN,
                    addHeight + TOOLTIP_HEIGHT_MIN);
        }
    }
}
