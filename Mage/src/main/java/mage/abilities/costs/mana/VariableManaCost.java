package mage.abilities.costs.mana;

import mage.Mana;
import mage.abilities.Ability;
import mage.abilities.costs.Cost;
import mage.abilities.costs.MinMaxVariableCost;
import mage.abilities.costs.VariableCostType;
import mage.abilities.mana.ManaOptions;
import mage.constants.ColoredManaSymbol;
import mage.filter.FilterMana;
import mage.game.Game;
import mage.players.ManaPool;
import mage.util.CardUtil;

/**
 * @author BetaSteward_at_googlemail.com, JayDi85
 */
public class VariableManaCost extends ManaCostImpl implements MinMaxVariableCost {

    // variable mana cost usage on 2019-06-20:
    // 1. as X value in spell/ability cast (announce X, set VariableManaCost as paid and add generic mana to pay instead)
    // 2. as X value in direct pay (X already announced, cost is unpaid, need direct pay)

    protected VariableCostType costType;
    protected int xInstancesCount; // number of {X} instances in cost like {X} or {X}{X}
    protected int xValue = 0; // final X value after announce and replace events
    protected int xPay = 0; // final/total need pay after announce and replace events (example: {X}{X}, X=3, xPay = 6)
    protected boolean wasAnnounced = false; // X was announced by player or auto-defined by CostAdjuster

    protected FilterMana filter; // mana filter that can be used for that cost
    protected int minX = 0;
    protected int maxX = Integer.MAX_VALUE;
    protected int reducedBy = 0; // generic reduction carried into {X} before X is announced (e.g. "mana cost reduced by {4}")

    public VariableManaCost(VariableCostType costType) {
        this(costType, 1);
    }

    public VariableManaCost(VariableCostType costType, int xInstancesCount) {
        this.costType = costType;
        this.xInstancesCount = xInstancesCount;
        this.cost = new Mana();
        options.add(new Mana());
    }

    protected VariableManaCost(final VariableManaCost manaCost) {
        super(manaCost);
        this.costType = manaCost.costType;
        this.xInstancesCount = manaCost.xInstancesCount;
        this.xValue = manaCost.xValue;
        this.xPay = manaCost.xPay;
        this.wasAnnounced = manaCost.wasAnnounced;
        if (manaCost.filter != null) {
            this.filter = manaCost.filter.copy();
        }
        this.minX = manaCost.minX;
        this.maxX = manaCost.maxX;
        this.reducedBy = manaCost.reducedBy;
    }

    @Override
    public int manaValue() {
        return 0;
    }

    @Override
    public ManaOptions getOptions(boolean canPayLifeCost) {
        ManaOptions res = new ManaOptions();

        // limit mana options for better performance
        CardUtil.distributeValues(10, getMinX(), getMaxX()).forEach(value -> {
            long total = (long) value * xInstancesCount - reducedBy;
            res.add(Mana.GenericMana((int) Math.max(0L, Math.min(Integer.MAX_VALUE, total))));
        });

        return res;
    }

    @Override
    public void assignPayment(Game game, Ability ability, ManaPool pool, Cost costToPay) {
        // X mana cost always pays as generic mana
        this.assignGeneric(ability, game, pool, xPay, filter, costToPay);
    }

    @Override
    public String getText() {
        if (xInstancesCount > 1) {
            StringBuilder symbol = new StringBuilder(xInstancesCount);
            for (int i = 0; i < xInstancesCount; i++) {
                symbol.append("{X}");
            }
            return symbol.toString();
        } else {
            return "{X}";
        }
    }

    @Override
    public boolean isPaid() {
        if (!wasAnnounced) return false;
        if (paid) return true;

        return this.isColorlessPaid(xPay);
    }

    public boolean wasAnnounced() {
        return this.wasAnnounced;
    }

    @Override
    public VariableManaCost getUnpaid() {
        return this;
    }

    @Override
    public int getAmount() {
        // must return X value
        return this.xValue;
    }

    @Override
    public void setAmount(int xValue, int xPay, boolean isPayed) {
        // xPay is total pay value (X * instances)
        this.xValue = xValue;
        this.xPay = xPay;
        if (isPayed) {
            payment.setGeneric(xPay);
        }
        this.wasAnnounced = true;
    }

    @Override
    public boolean testPay(Mana testMana) {
        return true; // TODO: need rework to generic mana style?
    }

    @Override
    public VariableManaCost copy() {
        return new VariableManaCost(this);
    }

    public int getXInstancesCount() {
        return this.xInstancesCount;
    }

    public int getReducedBy() {
        return this.reducedBy;
    }

    public void addReducedBy(int amount) {
        if (amount > 0) {
            this.reducedBy += amount;
        }
    }

    @Override
    public int getMinX() {
        return minX;
    }

    @Override
    public void setMinX(int minX) {
        this.minX = minX;
    }

    @Override
    public int getMaxX() {
        return maxX;
    }

    @Override
    public void setMaxX(int maxX) {
        this.maxX = maxX;
    }

    @Override
    public boolean containsColor(ColoredManaSymbol coloredManaSymbol) {
        return false;
    }

    @Override
    public int announceXValue(Ability source, Game game) {
        throw new UnsupportedOperationException("Not supported.");
    }

    @Override
    public Cost getFixedCostsFromAnnouncedValue(int xValue) {
        throw new UnsupportedOperationException("Not supported.");
    }

    @Override
    public String getActionText() {
        throw new UnsupportedOperationException("Not supported.");
    }

    @Override
    public int getMinValue(Ability source, Game game) {
        throw new UnsupportedOperationException("Not supported.");
    }

    @Override
    public int getMaxValue(Ability source, Game game) {
        throw new UnsupportedOperationException("Not supported.");
    }

    @Override
    public FilterMana getColorFilter() {
        return filter;
    }

    @Override
    public void setColorFilter(FilterMana filter) {
        this.filter = GenericManaCost.copyValidatedColorFilter(filter);
    }

    @Override
    public VariableCostType getCostType() {
        return this.costType;
    }

    @Override
    public void setCostType(VariableCostType costType) {
        this.costType = costType;
    }
}
