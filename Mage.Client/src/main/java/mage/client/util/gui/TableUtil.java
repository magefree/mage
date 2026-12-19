package mage.client.util.gui;

import mage.client.dialog.PreferencesDialog;
import mage.client.util.GUISizeHelper;
import org.apache.log4j.Logger;

import javax.swing.JTable;
import javax.swing.JToggleButton;
import javax.swing.table.TableColumn;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 *
 * @author LevelX2, JayDi85
 */
public final class TableUtil {

    /**
     *
     * @param table
     * @param defaultColumnsWidth
     * @param widthPrefKey
     * @param orderPrefKey
     */

    private static final Logger LOGGER = Logger.getLogger(TableUtil.class);

    public static int[] scaleColumnWidths(int[] baseWidths) {
        float scale = GUISizeHelper.dialogGuiScale > 0f ? GUISizeHelper.dialogGuiScale : 1.0f;
        int[] scaled = new int[baseWidths.length];
        for (int i = 0; i < baseWidths.length; i++) {
            scaled[i] = GUISizeHelper.guiSizeScale(baseWidths[i], scale);
        }
        return scaled;
    }

    public static void rescaleColumns(JTable table, float scaleRatio) {
        if (scaleRatio <= 0f || Float.compare(scaleRatio, 1.0f) == 0) {
            return;
        }
        for (int i = 0; i < table.getColumnModel().getColumnCount(); i++) {
            TableColumn column = table.getColumnModel().getColumn(i);
            int scaledWidth = Math.max(column.getMinWidth(), Math.round(column.getPreferredWidth() * scaleRatio));
            column.setPreferredWidth(scaledWidth);
            column.setWidth(scaledWidth);
        }
    }

    public static void saveActiveFiltersToPrefs(String filterPrefKey, JToggleButton[] buttons) {
      StringBuilder currentFilters = new StringBuilder();
      for (JToggleButton component : buttons) {
          currentFilters.append(component.isSelected() ? "x" : "-");
      }

      PreferencesDialog.saveValue(filterPrefKey, currentFilters.toString());
    }

    public static void setActiveFilters(String filterPrefKey, JToggleButton[] buttons, JToggleButton... defaultOffButtons) {
        String formatSettings = PreferencesDialog.getCachedValue(filterPrefKey, "");
        Set<JToggleButton> defaultOff = new HashSet<>(Arrays.asList(defaultOffButtons));
        int i = 0;
        for (JToggleButton component : buttons) {
            if (formatSettings.length() > i) {
                component.setSelected(formatSettings.substring(i, i + 1).equals("x"));
            } else {
                component.setSelected(!defaultOff.contains(component));
            }
            i++;
        }
    }

    public static void setColumnWidthAndOrder(JTable table, int[] defaultColumnsWidth, String widthPrefKey, String orderPrefKey) {
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        // set the column width from saved value or defaults
        int[] widths = getIntArrayFromString(PreferencesDialog.getCachedValue(widthPrefKey, null));
        int i = 0;
        for (int width : defaultColumnsWidth) {
            if (widths != null && widths.length > i && widths[i] > 0) {
                width = widths[i];
            }
            if (table.getColumnModel().getColumnCount() > i) {
                TableColumn column = table.getColumnModel().getColumn(i++);
                column.setWidth(width);
                column.setPreferredWidth(width);
            } else {
                break;
            }
        }

        // set the column order (preserves arrangement when columns are added to or removed from the end)
        int[] order = getIntArrayFromString(PreferencesDialog.getCachedValue(orderPrefKey, null));
        if (isValidColumnOrder(order)) {
            int columnCount = table.getColumnCount();
            int targetViewIndex = 0;
            for (int modelIndex : order) {
                if (modelIndex < columnCount) {
                    table.moveColumn(table.convertColumnIndexToView(modelIndex), targetViewIndex++);
                }
            }
        }

    }

    private static boolean isValidColumnOrder(int[] order) {
        if (order == null || order.length == 0) {
            return false;
        }
        Set<Integer> seen = new HashSet<>(order.length);
        for (int modelIndex : order) {
            if (modelIndex < 0 || !seen.add(modelIndex)) {
                return false;
            }
        }
        return true;
    }

    public static void saveColumnWidthAndOrderToPrefs(JTable table, String widthPrefKey, String orderPrefKey) {
        StringBuilder columnWidthSettings = new StringBuilder();
        StringBuilder columnOrderSettings = new StringBuilder();
        boolean firstValue = true;

        for (int i = 0; i < table.getColumnModel().getColumnCount(); i++) {
            TableColumn column = table.getColumnModel().getColumn(table.convertColumnIndexToView(i));
            if (!firstValue) {
                columnWidthSettings.append(',');
                columnOrderSettings.append(',');
            } else {
                firstValue = false;
            }
            columnWidthSettings.append(column.getWidth());
            columnOrderSettings.append(table.convertColumnIndexToModel(i));
        }

        PreferencesDialog.saveValue(widthPrefKey, columnWidthSettings.toString());
        PreferencesDialog.saveValue(orderPrefKey, columnOrderSettings.toString());
    }

    private static int[] getIntArrayFromString(String stringData) {
        int[] intArray = null;
        if (stringData != null && !stringData.isEmpty()) {
            String[] items = stringData.split(",");
            int lengthW = items.length;
            intArray = new int[lengthW];
            for (int i = 0; i < lengthW; i++) {
                try {
                    intArray[i] = Integer.parseInt(items[i].trim());
                } catch (NumberFormatException nfe) {
                    intArray[i] = -1;
                }
            }
        }
        return intArray;
    }
}
