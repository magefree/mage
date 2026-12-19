package mage.components.table;

import java.util.ArrayList;
import java.util.List;

/**
 * @author JayDi85
 */
public class TableInfo {

    private final List<ColumnInfo> columns = new ArrayList<>();


    public TableInfo addColumn(Integer index, String id, Integer width, Class colClass, String headerName, String headerHint) {
        if (getColumnByIndex(index) != null) {
            throw new IllegalArgumentException("Duplicate column index: " + index);
        }
        if (getColumnById(id) != null) {
            throw new IllegalArgumentException("Duplicate column id: " + id);
        }
        this.columns.add(new ColumnInfo(index, id, width, colClass, headerName, headerHint));
        return this;
    }

    public int[] getColumnsWidth() {
        return this.columns.stream().mapToInt(ColumnInfo::getWidth).toArray();
    }

    public List<ColumnInfo> getColumns() {
        return this.columns;
    }

    public ColumnInfo getColumnByIndex(int index) {
        for (ColumnInfo col : this.columns) {
            if (col.getIndex().equals(index)) {
                return col;
            }
        }
        return null;
    }

    public ColumnInfo getColumnById(String id) {
        if (id == null) {
            return null;
        }
        for (ColumnInfo col : this.columns) {
            if (col.getId().equals(id)) {
                return col;
            }
        }
        return null;
    }

    public ColumnInfo getColumnByName(String name) {
        for (ColumnInfo col : this.columns) {
            if (col.getHeaderName().equals(name)) {
                return col;
            }
        }
        return null;
    }
}
