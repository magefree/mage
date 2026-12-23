package org.mage.plugins.card.images.wizard.actions;

import org.mage.plugins.card.images.ImageFormatPolicy;
import org.mage.plugins.card.images.storage.ImageStorageType;
import org.mage.plugins.card.images.wizard.diag.ImageDiagnosticsReport;
import org.mage.plugins.card.images.wizard.diag.ImageHealthIssue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Images: optional user input collected on Step 2 before an ImageWizardAction builds its ImagePlan
 * <p>
 * Carries:
 * - target/source folder selections, move vs copy toggle, overwrite toggle, and source cleanup flag
 * - optional Diagnostics report and user-selected fix rows
 * - optional explicit storage type / format policy overrides
 *
 * @author JayDi85
 */
public final class ImageWizardActionInput {

    public static final ImageWizardActionInput EMPTY = builder().build();

    private final Path selectedFolder;
    private final boolean moveMode;
    private final boolean switchActiveToTarget;
    private final boolean overwriteExisting;
    private final boolean removeSourceAfterVerify;
    private final ImageStorageType storageTypeOverride;
    private final ImageFormatPolicy formatPolicyOverride;
    private final ImageDiagnosticsReport diagnosticsReport;
    private final List<ImageHealthIssue> selectedIssues;

    private ImageWizardActionInput(Builder builder) {
        this.selectedFolder = builder.selectedFolder != null
                ? builder.selectedFolder.toAbsolutePath().normalize()
                : null;
        this.moveMode = builder.moveMode;
        this.switchActiveToTarget = builder.switchActiveToTarget;
        this.overwriteExisting = builder.overwriteExisting;
        this.removeSourceAfterVerify = builder.removeSourceAfterVerify;
        this.storageTypeOverride = builder.storageTypeOverride;
        this.formatPolicyOverride = builder.formatPolicyOverride;
        this.diagnosticsReport = builder.diagnosticsReport;
        this.selectedIssues = builder.selectedIssues == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(builder.selectedIssues));
    }

    public Path getSelectedFolder() {
        return selectedFolder;
    }

    public boolean isMoveMode() {
        return moveMode;
    }

    public boolean isSwitchActiveToTarget() {
        return switchActiveToTarget;
    }

    public boolean isOverwriteExisting() {
        return overwriteExisting;
    }

    public boolean isRemoveSourceAfterVerify() {
        return removeSourceAfterVerify;
    }

    public ImageStorageType getStorageTypeOverride() {
        return storageTypeOverride;
    }

    public ImageFormatPolicy getFormatPolicyOverride() {
        return formatPolicyOverride;
    }

    public ImageDiagnosticsReport getDiagnosticsReport() {
        return diagnosticsReport;
    }

    public List<ImageHealthIssue> getSelectedIssues() {
        return selectedIssues;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private Path selectedFolder;
        private boolean moveMode = true;
        private boolean switchActiveToTarget = true;
        private boolean overwriteExisting = false;
        private boolean removeSourceAfterVerify = true;
        private ImageStorageType storageTypeOverride;
        private ImageFormatPolicy formatPolicyOverride;
        private ImageDiagnosticsReport diagnosticsReport;
        private List<ImageHealthIssue> selectedIssues;

        public Builder selectedFolder(Path selectedFolder) {
            this.selectedFolder = selectedFolder;
            return this;
        }

        public Builder moveMode(boolean moveMode) {
            this.moveMode = moveMode;
            return this;
        }

        public Builder switchActiveToTarget(boolean switchActiveToTarget) {
            this.switchActiveToTarget = switchActiveToTarget;
            return this;
        }

        public Builder overwriteExisting(boolean overwriteExisting) {
            this.overwriteExisting = overwriteExisting;
            return this;
        }

        public Builder removeSourceAfterVerify(boolean removeSourceAfterVerify) {
            this.removeSourceAfterVerify = removeSourceAfterVerify;
            return this;
        }

        public Builder storageTypeOverride(ImageStorageType storageTypeOverride) {
            this.storageTypeOverride = storageTypeOverride;
            return this;
        }

        public Builder formatPolicyOverride(ImageFormatPolicy formatPolicyOverride) {
            this.formatPolicyOverride = formatPolicyOverride;
            return this;
        }

        public Builder diagnosticsSelection(ImageDiagnosticsReport report, List<ImageHealthIssue> selectedIssues) {
            this.diagnosticsReport = report;
            this.selectedIssues = selectedIssues;
            return this;
        }

        public ImageWizardActionInput build() {
            return new ImageWizardActionInput(this);
        }
    }
}
