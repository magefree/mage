package mage.components.table;

import java.util.regex.Pattern;

/**
 * @author JayDi85
 */
public class ColumnInfo {

    private static final Pattern VALID_ID_PATTERN = Pattern.compile("[a-z0-9_]+");

    private final Integer index;
    private final String id;
    private final Integer width;
    private final String headerName;
    private final String headerHint;
    private final Class colClass;

    public ColumnInfo(Integer index, String id, Integer width, Class colClass, String headerName, String headerHint) {
        if (id == null || !VALID_ID_PATTERN.matcher(id).matches()) {
            throw new IllegalArgumentException("Column id must match [a-z0-9_]+, got: " + id);
        }
        this.index = index;
        this.id = id;
        this.width = width;
        this.colClass = colClass;
        this.headerName = headerName;
        this.headerHint = headerHint;
    }

    public static boolean isValidId(String id) {
        return id != null && VALID_ID_PATTERN.matcher(id).matches();
    }

    public Integer getIndex() {
        return index;
    }

    public String getId() {
        return id;
    }

    public Integer getWidth() {
        return width;
    }

    public String getHeaderName() {
        return headerName;
    }

    public String getHeaderHint() {
        return headerHint;
    }

    public Class getColClass() {
        return colClass;
    }
}
