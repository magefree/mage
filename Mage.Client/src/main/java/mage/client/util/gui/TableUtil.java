package mage.client.util.gui;

import mage.client.dialog.PreferencesDialog;
import mage.client.util.GUISizeHelper;
import mage.components.table.ColumnInfo;
import mage.components.table.TableInfo;
import org.apache.log4j.Logger;

import javax.swing.JTable;
import javax.swing.JToggleButton;
import javax.swing.table.TableColumn;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 *
 * @author LevelX2, JayDi85
 */
public final class TableUtil {

    private static final Logger LOGGER = Logger.getLogger(TableUtil.class);
    private static final int MAX_SAVED_COLUMN_WIDTH = 10000;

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

    /**
     * Restores saved ID-based column widths and order ("id=width,id2=width2,...") with scaled TableInfo defaults.
     * Unknown saved column IDs are skipped; newly added columns stay at the end with their scaled default widths.
     */
    public static void setColumnLayout(JTable table, TableInfo tableInfo, String layoutPrefKey) {
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        float scale = GUISizeHelper.dialogGuiScale > 0f ? GUISizeHelper.dialogGuiScale : 1.0f;
        for (int viewIndex = 0; viewIndex < table.getColumnModel().getColumnCount(); viewIndex++) {
            TableColumn column = table.getColumnModel().getColumn(viewIndex);
            ColumnInfo colInfo = tableInfo.getColumnByIndex(column.getModelIndex());
            if (colInfo != null && colInfo.getWidth() != null && colInfo.getWidth() > 0) {
                int defaultWidth = GUISizeHelper.guiSizeScale(colInfo.getWidth(), scale);
                column.setWidth(defaultWidth);
                column.setPreferredWidth(defaultWidth);
            }
        }

        Map<String, Integer> savedLayout = parseColumnLayout(PreferencesDialog.getCachedValue(layoutPrefKey, null));
        if (savedLayout == null) {
            return;
        }

        int columnCount = table.getColumnCount();
        int targetViewIndex = 0;
        for (Map.Entry<String, Integer> entry : savedLayout.entrySet()) {
            ColumnInfo colInfo = tableInfo.getColumnById(entry.getKey());
            if (colInfo == null) {
                continue;
            }
            int modelIndex = colInfo.getIndex();
            if (modelIndex < 0 || modelIndex >= columnCount) {
                continue;
            }
            int currentViewIndex = table.convertColumnIndexToView(modelIndex);
            if (currentViewIndex < 0) {
                continue;
            }
            TableColumn column = table.getColumnModel().getColumn(currentViewIndex);
            int width = entry.getValue();
            column.setWidth(width);
            column.setPreferredWidth(width);
            table.moveColumn(currentViewIndex, targetViewIndex++);
        }
    }

    /**
     * Saves current column order (left-to-right view order) and widths using stable TableInfo column IDs.
     */
    public static void saveColumnLayoutToPrefs(JTable table, TableInfo tableInfo, String layoutPrefKey) {
        StringBuilder layoutSettings = new StringBuilder();
        for (int viewIndex = 0; viewIndex < table.getColumnModel().getColumnCount(); viewIndex++) {
            TableColumn column = table.getColumnModel().getColumn(viewIndex);
            ColumnInfo colInfo = tableInfo.getColumnByIndex(column.getModelIndex());
            if (colInfo == null || !ColumnInfo.isValidId(colInfo.getId())) {
                continue;
            }
            int width = column.getWidth() > 0 ? column.getWidth() : column.getPreferredWidth();
            if (width <= 0) {
                continue;
            }
            if (layoutSettings.length() > 0) {
                layoutSettings.append(',');
            }
            layoutSettings.append(colInfo.getId()).append('=').append(width);
        }

        PreferencesDialog.saveValue(layoutPrefKey, layoutSettings.toString());
    }

    private static Map<String, Integer> parseColumnLayout(String stringData) {
        if (stringData == null) {
            return null;
        }
        String trimmed = stringData.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        String[] items = trimmed.split(",");
        Map<String, Integer> result = new LinkedHashMap<>(items.length);
        for (String rawItem : items) {
            String item = rawItem.trim();
            int eq = item.indexOf('=');
            if (eq <= 0 || eq >= item.length() - 1 || item.indexOf('=', eq + 1) != -1) {
                return null;
            }
            String id = item.substring(0, eq).trim();
            String widthStr = item.substring(eq + 1).trim();
            if (!ColumnInfo.isValidId(id) || result.containsKey(id)) {
                return null;
            }
            int width;
            try {
                width = Integer.parseInt(widthStr);
            } catch (NumberFormatException nfe) {
                return null;
            }
            if (width <= 0 || width > MAX_SAVED_COLUMN_WIDTH) {
                return null;
            }
            result.put(id, width);
        }
        return result.isEmpty() ? null : result;
    }
}
