package mage.abilities.costs.mana;

import mage.Mana;
import mage.abilities.Ability;
import mage.abilities.costs.Cost;
import mage.constants.ColoredManaSymbol;
import mage.filter.FilterMana;
import mage.game.Game;
import mage.players.ManaPool;

public class GenericManaCost extends ManaCostImpl {

    protected int mana;
    protected FilterMana filter; // mana filter that can be used for that cost

    /**
     * warning, use ManaUtil.createManaCost to create generic cost
     */
    public GenericManaCost(int mana) {
        this(mana, null);
    }

    public GenericManaCost(int mana, FilterMana filter) {
        this.mana = mana;
        this.filter = copyValidatedColorFilter(filter);
        this.cost = Mana.GenericMana(mana);
        this.options.addMana(Mana.GenericMana(mana));
    }

    protected GenericManaCost(GenericManaCost manaCost) {
        super(manaCost);
        this.mana = manaCost.mana;
        if (manaCost.filter != null) {
            this.filter = manaCost.filter.copy();
        }
    }

    public void setMana(int mana) {
        this.mana = mana;
    }

    @Override
    public FilterMana getColorFilter() {
        return filter;
    }

    @Override
    public void setColorFilter(FilterMana filter) {
        this.filter = copyValidatedColorFilter(filter);
    }

    static FilterMana copyValidatedColorFilter(FilterMana filter) {
        if (filter == null || filter.isGeneric()) {
            return null;
        }
        getColorFilterManaSymbol(filter);
        return filter.copy();
    }

    private static String getColorFilterManaSymbol(FilterMana filter) {
        // Only single-color symbols and {B/R} are supported (all printed "Spend only ... mana on X" cards).
        // See CR 107.4 for valid mana symbols.
        int colorCount = filter.getColorCount();
        if (!filter.isColorless() && colorCount == 1) {
            if (filter.isBlack()) {
                return "B";
            } else if (filter.isRed()) {
                return "R";
            } else if (filter.isBlue()) {
                return "U";
            } else if (filter.isGreen()) {
                return "G";
            } else if (filter.isWhite()) {
                return "W";
            }
        } else if (!filter.isColorless() && colorCount == 2 && filter.isBlack() && filter.isRed()) {
            return "B/R";
        }
        throw new IllegalArgumentException("Wrong code usage: unsupported mana color filter combination '" + filter + "' (see CR 107.4)");
    }

    @Override
    public int manaValue() {
        return mana;
    }

    @Override
    public boolean isPaid() {
        if (paid) {
            return true;
        }
        return this.isColorlessPaid(mana);
    }

    @Override
    public void assignPayment(Game game, Ability ability, ManaPool pool, Cost costsToPay) {
        this.assignGeneric(ability, game, pool, mana, filter, costsToPay);
    }

    @Override
    public String getText() {
        if (filter == null) {
            return '{' + Integer.toString(mana) + '}';
        }
        String manaSymbol = getColorFilterManaSymbol(filter);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < mana; i++) {
            sb.append('{').append(manaSymbol).append('}');
        }
        return sb.toString();
    }

    @Override
    public GenericManaCost getUnpaid() {
        GenericManaCost unpaid = new GenericManaCost(mana - this.payment.count(), filter);
        if (sourceFilter != null) {
            unpaid.setSourceFilter(sourceFilter);
        }
        return unpaid;
    }

    @Override
    public boolean testPay(Mana testMana) {
        if (filter == null) {
            return testMana.count() > 0;
        }
        if (testMana.getAny() > 0) {
            return true;
        }
        return testMana.count(filter) > 0 || testMana.getGeneric() > 0;
    }

    @Override
    public GenericManaCost copy() {
        return new GenericManaCost(this);
    }

    @Override
    public boolean containsColor(ColoredManaSymbol coloredManaSymbol) {
        if (filter == null || mana <= 0) {
            return false;
        }
        switch (coloredManaSymbol) {
            case W:
                return filter.isWhite();
            case U:
                return filter.isBlue();
            case B:
                return filter.isBlack();
            case R:
                return filter.isRed();
            case G:
                return filter.isGreen();
        }
        return false;
    }
}
