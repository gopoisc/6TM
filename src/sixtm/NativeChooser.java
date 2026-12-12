package sixtm;

import java.awt.Component;
import java.awt.Dialog;
import java.awt.FileDialog;
import java.awt.Frame;
import java.awt.KeyboardFocusManager;
import java.awt.Window;
import java.io.File;
import java.util.Locale;
import javax.swing.JFileChooser;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileFilter;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * Sélecteur de fichiers : sous Windows (et macOS), ouvre l'explorateur natif du système
 * (boîte « Ouvrir » / « Enregistrer sous » de Windows 11) au lieu du sélecteur Swing.
 * S'utilise exactement comme un JFileChooser.
 */
final class NativeChooser extends JFileChooser {
    private File chosen;
    private File preset;
    static final boolean NATIVE;

    static {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        NATIVE = os.contains("win") || os.contains("mac");
    }

    NativeChooser(String dir) {
        super(dir);
    }

    @Override
    public void setSelectedFile(File f) {
        this.preset = f;
        if (!NATIVE) super.setSelectedFile(f);
    }

    @Override
    public File getSelectedFile() {
        return NATIVE ? this.chosen : super.getSelectedFile();
    }

    @Override
    public int showOpenDialog(Component parent) {
        return NATIVE ? show(parent, FileDialog.LOAD) : super.showOpenDialog(parent);
    }

    @Override
    public int showSaveDialog(Component parent) {
        return NATIVE ? show(parent, FileDialog.SAVE) : super.showSaveDialog(parent);
    }

    private int show(Component parent, int mode) {
        Window w = KeyboardFocusManager.getCurrentKeyboardFocusManager().getActiveWindow();
        if (w == null && parent != null) w = parent instanceof Window ? (Window) parent : SwingUtilities.getWindowAncestor(parent);
        String title = getDialogTitle() != null ? getDialogTitle() : (mode == FileDialog.LOAD ? "Ouvrir" : "Enregistrer sous");
        FileDialog fd = w instanceof Dialog ? new FileDialog((Dialog) w, title, mode)
            : new FileDialog(w instanceof Frame ? (Frame) w : (Frame) null, title, mode);
        File dir = this.preset != null && this.preset.getParentFile() != null ? this.preset.getParentFile() : getCurrentDirectory();
        if (dir != null) fd.setDirectory(dir.getAbsolutePath());
        String[] ext = null;
        FileFilter ff = getFileFilter();
        if (ff instanceof FileNameExtensionFilter) ext = ((FileNameExtensionFilter) ff).getExtensions();
        if (this.preset != null) fd.setFile(this.preset.getName());
        else if (ext != null && ext.length > 0) {
            StringBuilder b = new StringBuilder();
            for (String e : ext) b.append(b.length() == 0 ? "" : ";").append("*.").append(e);
            fd.setFile(b.toString()); // filtre de la boîte Windows
        }
        if (ext != null) {
            final String[] ex = ext;
            fd.setFilenameFilter((d, n) -> {
                String l = n.toLowerCase(Locale.ROOT);
                for (String e : ex) if (l.endsWith("." + e.toLowerCase(Locale.ROOT))) return true;
                return false;
            });
        }
        fd.setVisible(true);
        if (fd.getFile() == null) return CANCEL_OPTION;
        this.chosen = new File(fd.getDirectory(), fd.getFile());
        setCurrentDirectory(this.chosen.getParentFile());
        return APPROVE_OPTION;
    }
}
