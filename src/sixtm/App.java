package sixtm;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.GraphicsEnvironment;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.event.ActionEvent;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.awt.image.RenderedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.function.UnaryOperator;
import java.util.prefs.Preferences;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import javax.imageio.ImageIO;
import javax.swing.AbstractAction;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.DefaultListCellRenderer;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JList;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JProgressBar;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.TransferHandler;
import javax.swing.UIManager;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.MenuEvent;
import javax.swing.event.MenuListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.text.JTextComponent;
import sixtm.Ai;
import sixtm.CdcGen;
import sixtm.DiagramCanvas;
import sixtm.DiagramData;
import sixtm.Edits;
import sixtm.Edits2;
import sixtm.Icons;
import sixtm.Json;
import sixtm.MatrixPanel;
import sixtm.Model;
import sixtm.ModelTree;
import sixtm.Project;
import sixtm.PropsPanel;
import sixtm.ReportGen;
import sixtm.ReqPanel;
import sixtm.RhpConvert;
import sixtm.RhpExport;
import sixtm.Shortcuts;
import sixtm.Theme;
import sixtm.Util;
import sixtm.WrapLayout;

final class App
extends JFrame {
    static final String NAME = "6TM";
    static final Color ACCENT = Util.hex("#1f5fbf");
    static final Color BG = Util.hex("#eef1f5");
    static final Color PANEL = Color.WHITE;
    static final Color LINEC = Util.hex("#d5dbe4");
    static final Color MUTED = Util.hex("#5d6878");
    static final Color HLC = Util.hex("#e8590c");
    Project project;
    Model model;
    Model.Dia curDia;
    DiagramData curData;
    boolean editMode;
    Tool tool;
    String selView;
    String selRef;
    boolean focusDia;
    Set<String> origOrphans;
    final Preferences prefs = Preferences.userNodeForPackage(App.class);
    final JLabel fileLbl = new JLabel(" ");
    final JLabel statsLbl = new JLabel(" ");
    final JButton journalBtn = new JButton("Aucune modification");
    JMenuItem undoItem;
    JMenuItem redoItem;
    JMenuItem saveItem;
    JMenuItem exportItem;
    JMenuItem rhpItem;
    JMenuItem reportItem;
    JMenuItem zipItem;
    JMenuItem closeItem;
    JMenuItem rmItem;
    JMenuItem missingItem;
    JCheckBoxMenuItem editItem;
    JCheckBoxMenuItem propsItem;
    JCheckBoxMenuItem darkItem;
    JMenu recentMenu;
    final JTabbedPane tabs = new JTabbedPane();
    final JComboBox<Model.Dia> diaSel = new JComboBox();
    final JToggleButton editBtn = new JToggleButton("Modifier le diagramme");
    final JButton discardBtn = new JButton("Annuler les modifications");
    /** Profondeur de l'historique quand on est entré en modification (pour tout annuler d'un coup). */
    int editMark = -1;
    Project editProject;
    final JToggleButton fullBtn = new JToggleButton("Plein \u00e9cran", Icons.fullScreen(false));
    static final String[][] STYLES = new String[][]{{"cameo", "CAM", "Cameo"}, {"rhapsody", "RHA", "Rhapsody"}};  // style Capella désactivé pour l'instant
    final Map<String, JMenuItem> styleMenuItems = new HashMap<String, JMenuItem>();
    final Map<String, JToggleButton> styleBtns = new HashMap<String, JToggleButton>();
    final JPanel stylePanel = new JPanel(new FlowLayout(2, 0, 5));
    boolean fullScreen;
    private Rectangle preFullBounds;
    private int preFullState;
    private int preTreeW;
    private boolean preProps;
    final JButton exportBtn = new JButton("Exporter en PNG");
    final JButton missingBtn = new JButton("Liens non trac\u00e9s\u2026");
    final JButton rmViewBtn = new JButton("Retirer du diagramme");
    final JButton propsBtn = new JButton("Propri\u00e9t\u00e9s");
    final JPanel palette = new JPanel();
    final DiagramCanvas canvas = new DiagramCanvas(this);
    final ModelTree tree = new ModelTree(this);
    final ReqPanel reqPanel = new ReqPanel(this);
    final MatrixPanel matrixPanel = new MatrixPanel(this);
    final Sources.Panel sourcesPanel = new Sources.Panel(this);
    final CameoMatrix cameoMatrix = new CameoMatrix(this);
    final JPanel viewCards = new JPanel(new CardLayout());
    Model.Dia curMatrix;
    Model.Dia curTable;
    final CameoTable cameoTable = new CameoTable(this);
    javax.swing.JCheckBoxMenuItem gridItem;
    final PropsPanel propsPanel = new PropsPanel(this);
    final JSplitPane rightSplit;
    final JSplitPane mainSplit;
    final JPanel welcome = new JPanel(new GridBagLayout());
    final JPanel center = new JPanel(new CardLayout());
    final JPanel status = new JPanel(new BorderLayout());
    final JLayeredPane layers;
    final JLabel toast = new JLabel();
    final Timer toastTimer;
    final JLabel editHint = new JLabel("Palette \u00e0 gauche : choisis un \u00e9l\u00e9ment puis clique sur le diagramme, ou une relation puis clique sur la source et la cible. Glisse aussi un \u00e9l\u00e9ment depuis l'arborescence. Ctrl+clic ou cadre pour s\u00e9lectionner plusieurs formes, double-clic pour renommer, clic droit pour aligner, copier ou afficher les \u00e9l\u00e9ments li\u00e9s.");
    private boolean propsVisible = false;
    private int lastPropsWidth = 340;
    private JPanel cwRef;
    private JScrollPane palScroll;
    private boolean fillingCombo;

   void setStyle(String var1) {
      sixtm.DiagramCanvas.rhapsody = var1.equals("rhapsody");
      sixtm.DiagramCanvas.capella = false;
      if (var1.equals("capella")) var1 = "cameo";
      this.prefs.put("diaStyle", var1);

      for (Map.Entry var3 : this.styleMenuItems.entrySet()) {
         ((JMenuItem)var3.getValue()).setSelected(((String)var3.getKey()).equals(var1));
      }

      for (Map.Entry var5 : this.styleBtns.entrySet()) {
         ((JToggleButton)var5.getValue()).setSelected(((String)var5.getKey()).equals(var1));
      }

      this.canvas.repaint();
      this.flash("Style des diagrammes : " + sixtm.DiagramCanvas.styleName(), false);
   }

   App() {
      super("6TM");
      this.setDefaultCloseOperation(0);
      this.addWindowListener(new WindowAdapter() {
         @Override
         public void windowClosing(WindowEvent var1) {
            App.this.quit();
         }
      });
      this.setIconImages(sixtm.Icons.appIcons());
      Rectangle var1 = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
      this.setSize(Math.min(1440, var1.width), Math.min(900, var1.height));
      this.setMinimumSize(new Dimension(Math.min(900, var1.width), Math.min(600, var1.height)));
      this.setLocationRelativeTo(null);
      if (this.prefs.getBoolean("maximized", true)) {
         this.setExtendedState(6);
      }

      this.addWindowStateListener(var1x -> this.prefs.putBoolean("maximized", (var1x.getNewState() & 6) == 6));
      this.setJMenuBar(this.buildMenuBar());
      JPanel var2 = new JPanel(new BorderLayout());
      JPanel var3 = new JPanel(new sixtm.WrapLayout(0, 6, 5));
      var3.setOpaque(false);
      this.diaSel.setPreferredSize(new Dimension(420, this.diaSel.getPreferredSize().height));
      this.diaSel.setRenderer(new DefaultListCellRenderer() {
         @Override
         public Component getListCellRendererComponent(JList<?> var1, Object var2, int var3, boolean var4, boolean var5) {
            sixtm.Model.Dia var6 = (sixtm.Model.Dia)var2;
            return super.getListCellRendererComponent(var1, var6 == null ? "Aucun diagramme" : var6.name + "  ·  " + var6.kind, var3, var4, var5);
         }
      });
      JButton var4 = new JButton("−");
      JButton var5 = new JButton("+");
      JButton var6 = new JButton("Ajuster");
      var4.setToolTipText("Zoom arrière (−)");
      var5.setToolTipText("Zoom avant (+)");
      var6.setToolTipText("Ajuster (Ctrl+0)");
      var3.add(this.diaSel);
      var3.add(this.editBtn);
      var3.add(this.discardBtn);
      this.discardBtn.setVisible(false);
      this.discardBtn.setToolTipText("Quitter la modification en annulant tout ce qui a été fait depuis « Modifier le diagramme »");
      this.discardBtn.addActionListener(ev -> this.discardEdits());
      var3.add(this.fullBtn);
      var3.add(this.exportBtn);
      var3.add(this.missingBtn);
      var3.add(this.rmViewBtn);
      var3.add(var4);
      var3.add(var5);
      var3.add(var6);
      JButton askBtn = new JButton("Demander à l'IA");
      askBtn.setToolTipText("Décris une modification en français, l'IA la prépare et tu valides (Ctrl+J)");
      askBtn.addActionListener(ev -> sixtm.AiCommand.open(this));
      var3.add(askBtn);
      JButton checkBtn = new JButton("Vérifier (IA)");
      checkBtn.setToolTipText("L'IA relit le projet et propose des corrections (Ctrl+Maj+K)");
      checkBtn.addActionListener(ev -> Checker.run(this));
      var3.add(checkBtn);
      var3.add(this.propsBtn);
      ButtonGroup var7 = new ButtonGroup();
      this.stylePanel.setOpaque(false);
      this.stylePanel.setBorder(new EmptyBorder(0, 0, 0, 8));
      JLabel var8 = new JLabel("Style  ");
      var8.setForeground(sixtm.Theme.muted());
      this.stylePanel.add(var8);

      for (String[] var12 : STYLES) {
         JToggleButton var13 = new JToggleButton(var12[1], sixtm.DiagramCanvas.styleName().equals(var12[1]));
         var13.setToolTipText("Style " + var12[2]);
         var13.setFocusable(false);
         var13.setMargin(new Insets(2, 8, 2, 8));
         var13.putClientProperty("JButton.buttonType", "segmented");
         var13.addActionListener(var2x -> this.setStyle(var12[0]));
         var7.add(var13);
         this.stylePanel.add(var13);
         this.styleBtns.put(var12[0], var13);
      }

      this.stylePanel.setVisible(false);
      JPanel var16 = new JPanel(new BorderLayout());
      var16.setOpaque(false);
      var16.add(var3, "Center");
      var16.add(this.stylePanel, "East");
      JPanel var17 = new JPanel(new BorderLayout());
      var17.setOpaque(false);
      var17.add(var16, "North");
      this.editHint.setBorder(new EmptyBorder(0, 10, 5, 10));
      var17.add(this.editHint, "South");
      this.editHint.setVisible(false);
      var2.add(var17, "North");
      this.palette.setLayout(new BoxLayout(this.palette, 1));
      JScrollPane var18 = new JScrollPane(this.palette, 20, 31);
      var18.setBorder(null);
      var18.setPreferredSize(new Dimension(222, 100));
      var18.setVisible(false);
      this.palScroll = var18;
      JPanel var19 = new JPanel(new BorderLayout());
      var19.setBorder(new EmptyBorder(0, 8, 8, 8));
      var19.setOpaque(false);
      this.cwRef = var19;
      var19.add(var18, "West");
      this.viewCards.add(this.canvas, "canvas");
      JScrollPane mxScroll = new JScrollPane(this.cameoMatrix);
      mxScroll.setBorder(BorderFactory.createLineBorder(new Color(0xD0, 0xD4, 0xDA)));
      mxScroll.getVerticalScrollBar().setUnitIncrement(22);
      mxScroll.getHorizontalScrollBar().setUnitIncrement(22);
      this.viewCards.add(mxScroll, "matrix");
      this.viewCards.add(this.cameoTable, "table");
      var19.add(this.viewCards, "Center");
      var2.add(var19, "Center");
      this.tabs.addTab("Diagrammes", var2);
      this.tabs.addTab("Exigences", this.reqPanel);
      this.tabs.addTab("Matrice de traçabilité", this.matrixPanel);
      this.tabs.addTab("Sources", this.sourcesPanel);
      this.tabs.setToolTipTextAt(3, "D'où vient chaque élément proposé par l'IA : la phrase du cahier des charges, vérifiée par 6TM");
      this.tabs.setMinimumSize(new Dimension(320, 200));
      this.diaSel.setMinimumSize(new Dimension(120, 24));
      this.tree.setMinimumSize(new Dimension(140, 100));
      this.propsPanel.scroll.setMinimumSize(new Dimension(220, 100));
      this.rightSplit = new JSplitPane(1, this.tabs, this.propsPanel.scroll);
      this.rightSplit.setResizeWeight(1.0);
      this.rightSplit.setContinuousLayout(true);
      this.rightSplit.setBorder(null);
      this.rightSplit.setMinimumSize(new Dimension(320, 200));
      this.mainSplit = new JSplitPane(1, this.tree, this.rightSplit);
      this.mainSplit.setDividerLocation(this.prefs.getInt("treeW", 280));
      this.mainSplit.setContinuousLayout(true);
      this.mainSplit.setBorder(null);
      this.mainSplit.addPropertyChangeListener("dividerLocation", var1x -> this.prefs.putInt("treeW", this.mainSplit.getDividerLocation()));
      this.lastPropsWidth = this.prefs.getInt("propsW", 340);
      this.setPropsVisible(false);
      JPanel var20 = new JPanel(new FlowLayout(0, 14, 2));
      var20.setOpaque(false);
      var20.add(this.fileLbl);
      var20.add(this.statsLbl);
      JPanel var14 = new JPanel(new FlowLayout(2, 8, 0));
      var14.setOpaque(false);
      var14.add(this.journalBtn);
      this.journalBtn.putClientProperty("JButton.buttonType", "borderless");
      this.journalBtn.setFocusable(false);
      this.journalBtn.setToolTipText("Journal des modifications");
      this.status.add(var20, "West");
      this.status.add(var14, "East");
      this.buildWelcome();
      this.center.add(this.welcome, "welcome");
      this.center.add(this.mainSplit, "main");
      JPanel var15 = new JPanel(new BorderLayout());
      var15.add(this.center, "Center");
      var15.add(this.status, "South");
      this.layers = this.getLayeredPane();
      this.setContentPane(var15);
      this.toast.setOpaque(true);
      this.toast.setBorder(new EmptyBorder(9, 16, 9, 16));
      this.toast.setFont(this.toast.getFont().deriveFont(13.0F));
      this.toast.setVisible(false);
      this.layers.add(this.toast, JLayeredPane.POPUP_LAYER);
      this.toastTimer = new Timer(3500, var1x -> this.toast.setVisible(false));
      this.toastTimer.setRepeats(false);
      this.journalBtn.addActionListener(var1x -> this.showJournal());
      this.diaSel.addActionListener(var1x -> {
         sixtm.Model.Dia var2x = (sixtm.Model.Dia)this.diaSel.getSelectedItem();
         if (var2x != null && (this.curDia == null || !var2x.id.equals(this.curDia.id)) && !this.fillingCombo) {
            this.openDiagram(var2x.id, false);
         }
      });
      this.editBtn.addActionListener(var1x -> this.setEditMode(this.editBtn.isSelected()));
      this.fullBtn.setToolTipText("Plein écran : le diagramme occupe tout l'écran (F11, Échap pour sortir)");
      this.fullBtn.addActionListener(var1x -> this.setFullScreen(this.fullBtn.isSelected()));
      this.getRootPane().getInputMap(2).put(KeyStroke.getKeyStroke(122, 0), "fullScreen");
      this.getRootPane().getActionMap().put("fullScreen", new AbstractAction() {
         @Override
         public void actionPerformed(ActionEvent var1) {
            if (App.this.project != null) {
               App.this.setFullScreen(!App.this.fullScreen);
            }
         }
      });
      this.getRootPane().getInputMap(2).put(KeyStroke.getKeyStroke(27, 0), "exitFull");
      this.getRootPane().getActionMap().put("exitFull", new AbstractAction() {
         @Override
         public void actionPerformed(ActionEvent var1) {
            if (App.this.tool != null) {
               App.this.setTool(null);
               App.this.canvas.cancelEdge();
            } else if (App.this.fullScreen) {
               App.this.setFullScreen(false);
            }
         }
      });
      this.exportBtn.addActionListener(var1x -> this.exportPng());
      this.missingBtn.addActionListener(var1x -> this.showMissing(null));
      this.rmViewBtn.addActionListener(var1x -> this.removeSelectedView());
      var4.addActionListener(var1x -> this.canvas.zoom(0.8));
      var5.addActionListener(var1x -> this.canvas.zoom(1.25));
      var6.addActionListener(var1x -> this.canvas.fit());
      this.propsBtn.addActionListener(var1x -> this.setPropsVisible(!this.propsVisible));
      this.canvas.addComponentListener(new ComponentAdapter() {
         @Override
         public void componentResized(ComponentEvent var1) {
            App.this.canvas.fit();
         }
      });
      sixtm.Shortcuts.install(this);
      var15.setTransferHandler(new TransferHandler() {
         @Override
         public boolean canImport(TransferSupport var1) {
            return var1.isDataFlavorSupported(DataFlavor.javaFileListFlavor);
         }

         @Override
         public boolean importData(TransferSupport var1) {
            try {
               List var2 = (List)var1.getTransferable().getTransferData(DataFlavor.javaFileListFlavor);
               if (!var2.isEmpty()) {
                  App.this.openFile(((File)var2.get(0)).toPath());
               }

               return true;
            } catch (Exception var3) {
               return false;
            }
         }
      });
      this.applyTheme();
      this.updateBars();
      ((CardLayout)this.center.getLayout()).show(this.center, "welcome");
   }

    private boolean ownedByShortcuts(KeyStroke keyStroke) {
        if (this.getRootPane().getInputMap(2).get(keyStroke) == null) return false;
        return true;
    }

    private JMenuItem mi(JMenu jMenu, String string, KeyStroke keyStroke, boolean bl, Runnable runnable) {
        MItem mItem = new MItem(string);
        if (keyStroke != null) {
            mItem.setAccelerator(keyStroke);
        }
        mItem.addActionListener(actionEvent -> {
            if (bl && this.project == null) {
                return;
            }
            runnable.run();
        });
        jMenu.add(mItem);
        return mItem;
    }

    private JCheckBoxMenuItem cb(JMenu jMenu, String string, KeyStroke keyStroke, Runnable runnable) {
        MCheck mCheck = new MCheck(string);
        if (keyStroke != null) {
            mCheck.setAccelerator(keyStroke);
        }
        mCheck.addActionListener(actionEvent -> runnable.run());
        jMenu.add(mCheck);
        return mCheck;
    }

   private JMenuBar buildMenuBar() {
      int var1 = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
      byte var2 = 64;
      JMenuBar var3 = new JMenuBar();
      JMenu var4 = new JMenu("Fichier");
      var4.setMnemonic('F');
      this.mi(var4, "Ouvrir…", KeyStroke.getKeyStroke(79, var1), false, this::openDialog);
      this.recentMenu = new JMenu("Projets récents");
      var4.add((JMenuItem)this.recentMenu);
      var4.addMenuListener(new MenuListener() {
         @Override
         public void menuSelected(MenuEvent var1) {
            App.this.fillRecent();
         }

         @Override
         public void menuDeselected(MenuEvent var1) {
         }

         @Override
         public void menuCanceled(MenuEvent var1) {
         }
      });
      var4.addSeparator();
      this.saveItem = this.mi(var4, "Enregistrer sous…", KeyStroke.getKeyStroke(83, var1), false, () -> {
         if (this.project != null && this.project.savable()) {
            this.save();
         } else {
            this.flash(this.project == null ? "Aucun projet ouvert." : "Aucune modification à enregistrer.", false);
         }
      });
      this.exportItem = this.mi(var4, "Exporter le diagramme en PNG…", KeyStroke.getKeyStroke(69, var1), true, this::exportPng);
      this.zipItem = this.mi(var4, "Exporter tous les diagrammes en PNG (zip)…", KeyStroke.getKeyStroke(69, var1 | 64), true, this::exportAllPng);
      this.rhpItem = this.mi(var4, "Exporter en projet Rhapsody…", null, true, this::exportRhapsody);
      this.reportItem = this.mi(var4, "Générer le rapport Word (exigences système)…", KeyStroke.getKeyStroke(82, var1 | 64), true, this::generateReport);
      var4.addSeparator();
      this.closeItem = this.mi(var4, "Fermer le projet", KeyStroke.getKeyStroke(87, var1), false, this::closeProject);
      this.mi(var4, "Quitter", KeyStroke.getKeyStroke(81, var1), false, this::quit);
      JMenu var5 = new JMenu("Édition");
      var5.setMnemonic('E');
      this.undoItem = this.mi(var5, "Annuler", KeyStroke.getKeyStroke(90, var1), true, this::undo);
      this.redoItem = this.mi(var5, "Rétablir", KeyStroke.getKeyStroke(89, var1), true, this::redo);
      var5.addSeparator();
      this.mi(var5, "Couper du diagramme", KeyStroke.getKeyStroke(88, var1), true, () -> sixtm.EditorActions.copy(this, true));
      this.mi(var5, "Copier", KeyStroke.getKeyStroke(67, var1), true, () -> sixtm.EditorActions.copy(this, false));
      this.mi(var5, "Coller", KeyStroke.getKeyStroke(86, var1), true, () -> sixtm.EditorActions.paste(this, false));
      this.mi(var5, "Coller comme nouveaux éléments", KeyStroke.getKeyStroke(86, var1 | 64), true, () -> sixtm.EditorActions.paste(this, true));
      this.mi(var5, "Dupliquer", KeyStroke.getKeyStroke(68, var1 | 64), true, () -> sixtm.EditorActions.duplicate(this));
      this.mi(var5, "Tout sélectionner", KeyStroke.getKeyStroke(65, var1), true, () -> sixtm.EditorActions.selectAll(this));
      var5.addSeparator();
      this.mi(var5, "Renommer…", KeyStroke.getKeyStroke(113, 0), true, () -> sixtm.Shortcuts.rename(this));
      this.mi(var5, "Propriétés", null, true, () -> {
         if (this.selRef != null) {
            this.props(this.selRef);
         }
      });
      var5.addSeparator();
      this.rmItem = this.mi(var5, "Retirer du diagramme / supprimer", KeyStroke.getKeyStroke(127, 0), true, () -> sixtm.Shortcuts.delete(this));
      this.mi(var5, "Supprimer du modèle", KeyStroke.getKeyStroke(68, var1), true, () -> {
         if (this.selRef != null) {
            sixtm.Shortcuts.deleteFromModel(this, this.selRef, true);
         } else {
            this.flash("Sélectionne d'abord un élément.", true);
         }
      });
      var5.addSeparator();
      this.mi(var5, "Rechercher dans l'arborescence", KeyStroke.getKeyStroke(70, var1), true, this.tree::focusFilter);
      this.mi(var5, "Journal des modifications", null, true, this::showJournal);
      JMenu var6 = new JMenu("Affichage");
      var6.setMnemonic('A');
      this.mi(var6, "Diagrammes", KeyStroke.getKeyStroke(49, var1), true, () -> this.tabs.setSelectedIndex(0));
      this.mi(var6, "Exigences", KeyStroke.getKeyStroke(50, var1), true, () -> this.tabs.setSelectedIndex(1));
      this.mi(var6, "Matrice de traçabilité", KeyStroke.getKeyStroke(51, var1), true, () -> this.tabs.setSelectedIndex(2));
      this.mi(var6, "Plein écran (F11)", null, true, () -> this.setFullScreen(!this.fullScreen));
      var6.addSeparator();
      this.mi(var6, "Ajuster la vue", KeyStroke.getKeyStroke(48, var1), true, this.canvas::fit);
      this.mi(var6, "Zoom avant", null, true, () -> this.canvas.zoom(1.25));
      this.mi(var6, "Zoom arrière", null, true, () -> this.canvas.zoom(0.8));
      var6.addSeparator();
      this.propsItem = this.cb(var6, "Panneau des propriétés", KeyStroke.getKeyStroke(80, var1 | var2), () -> this.setPropsVisible(this.propsItem.isSelected()));
      this.darkItem = this.cb(var6, "Mode sombre", null, () -> this.setDark(this.darkItem.isSelected()));
      JMenu var7 = new JMenu("Style des diagrammes");
      ButtonGroup var8 = new ButtonGroup();

      for (String[] var12 : STYLES) {
         JRadioButtonMenuItem var13 = new JRadioButtonMenuItem(var12[1] + "  (" + var12[2] + ")", sixtm.DiagramCanvas.styleName().equals(var12[1]));
         var8.add(var13);
         var7.add((JMenuItem)var13);
         this.styleMenuItems.put(var12[0], var13);
         var13.addActionListener(var2x -> this.setStyle(var12[0]));
      }

      var6.add((JMenuItem)var7);
      javax.swing.JCheckBoxMenuItem numItem = new javax.swing.JCheckBoxMenuItem("Numéroter les messages (séquences)", sixtm.DiagramCanvas.msgNumbers);
      numItem.addActionListener(ev -> {
         sixtm.DiagramCanvas.msgNumbers = numItem.isSelected();
         java.util.prefs.Preferences.userNodeForPackage(App.class).putBoolean("msgNumbers", sixtm.DiagramCanvas.msgNumbers);
         this.canvas.repaint();
      });
      var6.add((JMenuItem)numItem);
      javax.swing.JCheckBoxMenuItem darkDiaItem = new javax.swing.JCheckBoxMenuItem("Diagrammes en sombre", sixtm.DiagramCanvas.darkDia);
      darkDiaItem.addActionListener(ev -> {
         sixtm.DiagramCanvas.darkDia = darkDiaItem.isSelected();
         java.util.prefs.Preferences.userNodeForPackage(App.class).putBoolean("darkDiagrams", sixtm.DiagramCanvas.darkDia);
         this.canvas.repaint();
         this.flash(sixtm.DiagramCanvas.darkDia ? "Diagrammes en sombre (affichage seulement : les exports PNG et Word restent clairs)." : "Diagrammes en clair.", false);
      });
      var6.add((JMenuItem)darkDiaItem);
      this.darkItem.setSelected(sixtm.Theme.dark);
      JMenu var14 = new JMenu("Diagramme");
      var14.setMnemonic('D');
      this.mi(var14, "Nouveau diagramme…", KeyStroke.getKeyStroke(78, var1 | 64), true, () -> this.newDiagram(this.selRef));
      var14.addSeparator();
      this.editItem = this.cb(var14, "Modifier le diagramme", null, () -> this.setEditMode(this.editItem.isSelected()));
      this.missingItem = this.mi(var14, "Liens non tracés…", null, true, () -> this.showMissing(null));
      this.mi(var14, "Quitter la modification sans garder les changements", null, true, this::discardEdits);
      var14.addSeparator();
      JMenu alignM = new JMenu("Aligner et répartir");
      for (String[] al : sixtm.Edits4.ALIGN) {
         if (al[0].equals("top") || al[0].equals("distH") || al[0].equals("sameW") || al[0].equals("grid")) alignM.addSeparator();
         this.mi(alignM, al[1], null, true, () -> sixtm.EditorActions.align(this, al[0]));
      }
      var14.add((JMenuItem)alignM);
      this.mi(var14, "Ranger automatiquement", KeyStroke.getKeyStroke(76, var1), true, () -> sixtm.EditorActions.autoLayout(this));
      this.mi(var14, "Tous les traits à angles droits", null, true, () -> sixtm.EditorActions.routeAll(this));
      this.gridItem = this.cb(var14, "Grille magnétique", KeyStroke.getKeyStroke(71, var1), () -> sixtm.EditorActions.toggleGrid(this));
      this.gridItem.setSelected(sixtm.DiagramCanvas.grid);
      var14.addSeparator();
      this.mi(var14, "Nouvelle table d'exigences…", null, true, () -> sixtm.EditorActions.newReqTable(this));
      this.mi(var14, "Exporter en PNG…", null, true, this::exportPng);
      JMenu var15 = new JMenu("Outils");
      var15.setMnemonic('O');
      this.mi(var15, "Copier la liste des exigences pour Excel", null, true, () -> {
         this.tabs.setSelectedIndex(1);
         this.reqPanel.copyTsv();
      });
      this.mi(var15, "Copier la matrice pour Excel", null, true, () -> {
         this.tabs.setSelectedIndex(2);
         this.matrixPanel.copyTsv();
      });
      var15.addSeparator();
      this.mi(var15, "Générer un projet Cameo à partir d'un cahier des charges (IA)…", null, false, this::generateFromCdc);
      this.mi(var15, "Améliorer le projet avec l'IA (compléter ce qui manque)…", KeyStroke.getKeyStroke(73, 192), true, this::improveWithAi);
      this.mi(var15, "Demander à l'IA…", KeyStroke.getKeyStroke(74, var1), true, () -> sixtm.AiCommand.open(this));
      this.mi(var15, "Vérifier le projet avec l'IA…", KeyStroke.getKeyStroke(75, 192), true, () -> Checker.run(this));
      this.mi(var15, "Paramètres de l'IA (Gemini, Claude, ChatGPT)…", null, false, () -> this.aiSettings(true));
      this.mi(var15, "Cahier des charges du projet (pour l'IA)…", null, true, () -> sixtm.AiTools.chooseRefDoc(this));
      this.mi(var15, "Reconstruire le dernier projet généré (sans IA)", null, true, this::rebuildLast);
      this.mi(var15, "Modèle de projet Cameo…", null, false, () -> sixtm.Template.choose(this, false));
      this.mi(var15, "Modèle Word du rapport…", null, false, () -> sixtm.Template.chooseWord(this));
      JMenu var16 = new JMenu("Aide");
      var16.setMnemonic('i');
      this.mi(var16, "Raccourcis clavier", KeyStroke.getKeyStroke(112, 0), false, this::showKeys);
      this.mi(
         var16,
         "À propos de 6TM",
         null,
         false,
         () -> JOptionPane.showMessageDialog(
               this,
               "<html><b>6TM</b> 1.0<br>Modeleur SysML compatible Cameo (.mdzip).<br><br>Interface : FlatLaf (licence Apache 2.0).</html>",
               "À propos",
               1,
               new ImageIcon(sixtm.Icons.appIcon(64))
            )
      );
      var3.add(var4);
      var3.add(var5);
      var3.add(var6);
      var3.add(var14);
      var3.add(var15);
      var3.add(var16);
      return var3;
   }

   private void fillRecent() {
      this.recentMenu.removeAll();
      List var1 = this.recent();
      if (var1.isEmpty()) {
         JMenuItem var2 = new JMenuItem("(aucun)");
         var2.setEnabled(false);
         this.recentMenu.add(var2);
      }

      for (String var3 : (Iterable<String>)(Iterable)(var1)) {
         JMenuItem var4 = new JMenuItem(Paths.get(var3).getFileName().toString());
         var4.setToolTipText(var3);
         var4.addActionListener(var2x -> {
            if (this.confirmDiscard()) {
               this.openFile(Paths.get(var3));
            }
         });
         this.recentMenu.add(var4);
      }
   }

    void quit() {
        if (!this.confirmDiscard()) return;
        this.dispose();
        System.exit(0);
    }

    void closeProject() {
        if (this.fullScreen) {
            this.setFullScreen(false);
        }
        if (this.project == null) return;
        if (!this.confirmDiscard()) {
            return;
        }
        this.project = null;
        this.model = null;
        this.curDia = null;
        this.curData = null;
        this.selRef = null;
        this.selView = null;
        this.editMode = false;
        this.tool = null;
        this.canvas.setDiagram(null, null, false);
        this.setPropsVisible(false);
        this.buildWelcome();
        ((CardLayout)this.center.getLayout()).show(this.center, "welcome");
        this.setTitle(NAME);
        this.fileLbl.setText(" ");
        this.statsLbl.setText(" ");
        this.updateBars();
    }

    void setDark(boolean bl) {
        this.prefs.putBoolean("dark", bl);
        Theme.apply(bl);
        this.applyTheme();
        if (this.project != null) {
            this.tree.refill();
            this.renderPalette();
            this.reqPanel.draw();
            if (this.reqPanel.cfg != null) {
                this.reqPanel.openCfg(this.reqPanel.cfg);
            }
            this.matrixPanel.repaint();
            if (this.selRef != null && this.model.byId.containsKey(this.selRef)) {
                this.propsPanel.show(this.selRef);
            } else {
                this.propsPanel.empty();
            }
        } else {
            this.buildWelcome();
        }
        this.repaint();
    }

    void applyTheme() {
        this.editHint.setForeground(Theme.muted());
        this.statsLbl.setForeground(Theme.muted());
        this.fileLbl.setForeground(Theme.ink());
        this.status.setBorder(new CompoundBorder(new MatteBorder(1, 0, 0, 0, Theme.line()), new EmptyBorder(1, 4, 1, 4)));
        this.palette.setBackground(Theme.palBg());
        this.palette.setBorder(new CompoundBorder(new MatteBorder(1, 1, 1, 0, Theme.palLine()), new EmptyBorder(6, 6, 6, 6)));
        this.canvas.setBorder(new LineBorder(Theme.line()));
        this.tree.applyTheme();
        this.reqPanel.applyTheme();
        this.matrixPanel.applyTheme();
        this.propsPanel.applyTheme();
        if (this.darkItem == null) return;
        this.darkItem.setSelected(Theme.dark);
    }

    void buildWelcome() {
        this.welcome.removeAll();
        JPanel jPanel = new JPanel();
        jPanel.setLayout(new BoxLayout(jPanel, 1));
        jPanel.setOpaque(false);
        JLabel jLabel = new JLabel(NAME);
        jLabel.setFont(jLabel.getFont().deriveFont(1, 44.0f));
        jLabel.setAlignmentX(0.5f);
        JLabel jLabel2 = new JLabel("Ouvre un projet Cameo (.mdzip) ou Rhapsody (.rpyx, .rpy, .zip), ou glisse-le sur la fen\u00eatre.");
        jLabel2.setForeground(Theme.muted());
        jLabel2.setAlignmentX(0.5f);
        jLabel2.setFont(jLabel2.getFont().deriveFont(14.0f));
        JButton jButton = new JButton("Ouvrir un projet\u2026");
        jButton.setAlignmentX(0.5f);
        jButton.setFont(jButton.getFont().deriveFont(15.0f));
        jButton.addActionListener(actionEvent -> this.openDialog());
        JButton jButton2 = new JButton("G\u00e9n\u00e9rer un projet Cameo \u00e0 partir d'un cahier des charges\u2026");
        jButton2.setAlignmentX(0.5f);
        jButton2.setFont(jButton2.getFont().deriveFont(15.0f));
        jButton2.addActionListener(actionEvent -> this.generateFromCdc());
        JLabel jLabel3 = new JLabel("L'IA (Gemini, Claude ou ChatGPT) lit ton cahier des charges (.pdf, .docx, .txt) et construit le mod\u00e8le complet : exigences, contextes, cas d'utilisation, sc\u00e9narios, \u00e9tats, architecture (blocs, ports, IBD), activit\u00e9s et allocations.");
        jLabel3.setForeground(Theme.muted());
        jLabel3.setAlignmentX(0.5f);
        jPanel.add(jLabel);
        jPanel.add(Box.createVerticalStrut(8));
        jPanel.add(jLabel2);
        jPanel.add(Box.createVerticalStrut(18));
        jPanel.add(jButton);
        jPanel.add(Box.createVerticalStrut(12));
        jPanel.add(jButton2);
        jPanel.add(Box.createVerticalStrut(4));
        jPanel.add(jLabel3);
        List<String> list = this.recent();
        if (!list.isEmpty()) {
            jPanel.add(Box.createVerticalStrut(26));
            JLabel jLabel4 = new JLabel("Projets r\u00e9cents");
            jLabel4.setForeground(Theme.muted());
            jLabel4.setAlignmentX(0.5f);
            jPanel.add(jLabel4);
            jPanel.add(Box.createVerticalStrut(6));
            for (String string : list) {
                JButton jButton3 = new JButton(Paths.get(string, new String[0]).getFileName().toString());
                jButton3.setToolTipText(string);
                jButton3.setAlignmentX(0.5f);
                jButton3.setBorderPainted(false);
                jButton3.setContentAreaFilled(false);
                jButton3.setForeground(Theme.link());
                jButton3.setCursor(Cursor.getPredefinedCursor(12));
                jButton3.addActionListener(actionEvent -> this.openFile(Paths.get(string, new String[0])));
                jPanel.add(jButton3);
            }
        }
        this.welcome.add(jPanel);
        this.welcome.revalidate();
        this.welcome.repaint();
    }

    List<String> recent() {
        ArrayList<String> arrayList = new ArrayList<String>();
        String[] stringArray = this.prefs.get("recent", "").split("\n");
        int n = stringArray.length;
        int n2 = 0;
        while (n2 < n) {
            String string = stringArray[n2];
            if (!string.isBlank() && Files.exists(Paths.get(string, new String[0]), new LinkOption[0])) {
                arrayList.add(string);
            }
            ++n2;
        }
        return arrayList;
    }

    void addRecent(Path path) {
        ArrayList<String> arrayList = new ArrayList<String>(this.recent());
        arrayList.remove(path.toString());
        arrayList.add(0, path.toString());
        while (true) {
            if (arrayList.size() <= 6) {
                this.prefs.put("recent", String.join((CharSequence)"\n", arrayList));
                return;
            }
            arrayList.remove(arrayList.size() - 1);
        }
    }

    boolean confirmDiscard() {
        if (this.project == null) return true;
        if (!this.project.dirty()) {
            return true;
        }
        int n = JOptionPane.showConfirmDialog(this, "Le projet a " + this.project.log.size() + " modification(s) non enregistr\u00e9e(s). Les enregistrer avant de continuer ?", NAME, 1, 2);
        if (n == 2) return false;
        if (n == -1) {
            return false;
        }
        if (n != 0) return true;
        return this.save();
    }

    void openDialog() {
        if (!this.confirmDiscard()) {
            return;
        }
        JFileChooser jFileChooser = new NativeChooser(this.prefs.get("dir", System.getProperty("user.home")));
        jFileChooser.setFileFilter(new FileNameExtensionFilter("Projets Cameo ou Rhapsody (*.mdzip, *.rpyx, *.rpy, *.zip)", "mdzip", "rpyx", "rpy", "zip", "xml", "xmi"));
        if (jFileChooser.showOpenDialog(this) != 0) return;
        this.openFile(jFileChooser.getSelectedFile().toPath());
    }

   void openFile(Path var1) {
      try {
         sixtm.Project var2;
         if (sixtm.RhpConvert.isRhapsody(var1)) {
            if (!sixtm.Template.ensure(this)) return;
            this.setCursor(Cursor.getPredefinedCursor(3));

            try {
               Object[] var3 = sixtm.RhpConvert.convert(var1);
               var2 = sixtm.Project.load((byte[])var3[0], var3[2] + ".mdzip", null);
               var2.imported = true;
               var2.importReport = (String)var3[1];
            } finally {
               this.setCursor(Cursor.getDefaultCursor());
            }
         } else {
            var2 = sixtm.Project.load(var1);
         }

         sixtm.Model var9 = new sixtm.Model(var2.state);
         this.project = var2;
         this.model = var9;
         this.origOrphans = null;
         this.curDia = null;
         this.curData = null;
         this.selRef = null;
         this.selView = null;
         this.editMode = false;
         this.tool = null;
         this.prefs.put("dir", var1.toAbsolutePath().getParent() == null ? "" : var1.toAbsolutePath().getParent().toString());
         this.addRecent(var1);
         ((CardLayout)this.center.getLayout()).show(this.center, "main");
         this.tree.resetExpansion();
         this.renderAll(true);
         this.setTitle("6TM — " + var2.fileName + (var2.imported ? " (importé de Rhapsody)" : ""));
         if (var2.imported) {
            this.flash(
               "Projet Rhapsody ouvert. Fichier > Enregistrer sous… pour le garder en .mdzip Cameo."
                  + (var2.importReport.isEmpty() ? "" : " " + var2.importReport),
               false
            );
         }
      } catch (Exception var8) {
         var8.printStackTrace();
         JOptionPane.showMessageDialog(this, "Impossible d'ouvrir ce fichier :\n" + var8.getMessage(), "6TM", 0);
      }
   }

    boolean save() {
        int n;
        if (this.project == null) {
            return false;
        }
        if (!this.project.isZip) {
            this.flash("L'enregistrement n'est possible que pour un projet .mdzip.", true);
            return false;
        }
        String string = this.project.fileName.replaceAll("(?i)\\.(mdzip|zip)$", "").replaceAll("_modifie(_\\d+)?$", "");
        JFileChooser jFileChooser = new NativeChooser(this.prefs.get("dir", System.getProperty("user.home")));
        jFileChooser.setSelectedFile(new File(jFileChooser.getCurrentDirectory(), string + (this.project.imported ? ".mdzip" : "_modifie.mdzip")));
        jFileChooser.setFileFilter(new FileNameExtensionFilter("Projet Cameo (*.mdzip)", "mdzip"));
        if (jFileChooser.showSaveDialog(this) != 0) {
            this.flash("Enregistrement annul\u00e9.", false);
            return false;
        }
        File file = jFileChooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".mdzip")) {
            file = new File(file.getParentFile(), file.getName() + ".mdzip");
        }
        if (file.exists() && this.project.path != null && file.toPath().toAbsolutePath().equals(this.project.path.toAbsolutePath()) ? (n = JOptionPane.showConfirmDialog(this, "Remplacer le fichier d'origine ? Garde plut\u00f4t une copie si tu n'es pas s\u00fbr.", NAME, 2, 2)) != 0 : file.exists() && (n = JOptionPane.showConfirmDialog(this, file.getName() + " existe d\u00e9j\u00e0. Le remplacer ?", NAME, 2, 2)) != 0) {
            return false;
        }
        try {
            this.project.save(file.toPath());
            sixtm.AiTools.rememberRefDoc(this.project, file.toPath());
            this.project.imported = false;
            this.project.log.clear();
            this.project.hist.clear();
            this.project.redo.clear();
            this.addRecent(file.toPath());
            this.updateBars();
            this.flash("Projet enregistr\u00e9 : " + file.getName(), false);
            return true;
        }
        catch (Exception exception) {
            JOptionPane.showMessageDialog(this, "Enregistrement impossible :\n" + exception.getMessage(), NAME, 0);
            return false;
        }
    }

   void renderAll(boolean var1) {
      int var2 = 0;

      for (sixtm.Model.Dia var4 : this.model.diagrams) {
         if (var4.xml != null) {
            var2++;
         }
      }

      int var7 = 0;

      for (sixtm.Model.Rel var5 : this.model.rels) {
         if (!var5.kind.equals("Transition") && !var5.kind.equals("Generalization")) {
            var7++;
         }
      }

      this.statsLbl
         .setText(
            String.format("%,d éléments   %d exigences   %d diagrammes   %d liens", this.model.byId.size(), this.model.reqs.size(), var2, var7)
               .replace(',', ' ')
         );
      this.fileLbl.setText(this.project.fileName);
      this.tree.rebuild();
      this.fillDiagrams();
      this.reqPanel.refresh();
      this.matrixPanel.refresh();
      this.sourcesPanel.refresh();
      if (!var1 && this.curTable != null && this.model.dia(this.curTable.id) != null) {
         this.curTable = this.model.dia(this.curTable.id);
         this.cameoTable.open(this.model, this.curTable);
      } else if (!var1 && this.curMatrix != null && this.model.dia(this.curMatrix.id) != null) {
         this.curMatrix = this.model.dia(this.curMatrix.id);
         this.cameoMatrix.open(this.model, this.curMatrix);
      } else if (!var1 && this.curDia != null && this.model.dia(this.curDia.id) != null && this.model.dia(this.curDia.id).xml != null) {
         this.openDiagram(this.curDia.id, true);
      } else {
         sixtm.Model.Dia var9 = null;

         for (sixtm.Model.Dia var6 : this.model.diagrams) {
            if (var6.xml != null && (var6.name + var6.kind).matches("(?is).*(PFMS|Exigence|Requirement).*")) {
               var9 = var6;
               break;
            }
         }

         if (var9 == null) {
            for (sixtm.Model.Dia var12 : this.model.diagrams) {
               if (var12.xml != null) {
                  var9 = var12;
                  break;
               }
            }
         }

         if (var9 != null) {
            this.openDiagram(var9.id, false);
         } else {
            this.curDia = null;
            this.curData = null;
            this.canvas.setDiagram(null, null, false);
         }
      }

      if (!var1 && this.selRef != null && this.model.byId.containsKey(this.selRef)) {
         this.propsPanel.show(this.selRef);
      } else {
         this.propsPanel.empty();
      }

      this.updateBars();
   }

    void fillDiagrams() {
        this.fillingCombo = true;
        this.diaSel.removeAllItems();
        ArrayList<Model.Dia> arrayList = new ArrayList<Model.Dia>();
        for (Model.Dia dia2 : this.model.diagrams) {
            if (dia2.xml == null) continue;
            arrayList.add(dia2);
        }
        arrayList.sort(Comparator.comparing(dia -> Util.natKey(dia.name)));
        Iterator<Model.Dia> iterator = arrayList.iterator();
        while (true) {
            Model.Dia dia2;
            if (!iterator.hasNext()) {
                this.fillingCombo = false;
                return;
            }
            dia2 = iterator.next();
            this.diaSel.addItem(dia2);
        }
    }

    /** Affiche une matrice de dépendances Cameo dans la zone des diagrammes, avec le rendu de Cameo. */
    void showMatrix(Model.Dia d) {
        if (this.editMode) this.setEditMode(false);
        this.curTable = null;
        this.curMatrix = d;
        this.curDia = null;
        this.curData = null;
        this.canvas.setDiagram(null, null, false);
        this.fillingCombo = true;
        this.diaSel.setSelectedIndex(-1);
        this.fillingCombo = false;
        this.cameoMatrix.open(this.model, d);
        this.updateBars();
        ((CardLayout) this.viewCards.getLayout()).show(this.viewCards, "matrix");
        this.setTitle("6TM \u2014 " + (this.project == null ? "" : this.project.fileName) + " \u2014 matrice \u00ab " + d.name + " \u00bb");
        this.showDiagramTab();
    }

    /** Affiche une table Cameo (table d'exigences…) dans la zone des diagrammes, modifiable comme dans Cameo. */
    void showTable(Model.Dia d) {
        if (this.editMode) this.setEditMode(false);
        this.curMatrix = null;
        this.curTable = d;
        this.curDia = null;
        this.curData = null;
        this.canvas.setDiagram(null, null, false);
        this.fillingCombo = true;
        this.diaSel.setSelectedIndex(-1);
        this.fillingCombo = false;
        this.cameoTable.open(this.model, d);
        this.updateBars();
        ((CardLayout) this.viewCards.getLayout()).show(this.viewCards, "table");
        this.setTitle("6TM \u2014 " + (this.project == null ? "" : this.project.fileName) + " \u2014 table \u00ab " + d.name + " \u00bb");
        this.showDiagramTab();
    }

    void showCanvasCard() {
        this.curMatrix = null;
        this.curTable = null;
        ((CardLayout) this.viewCards.getLayout()).show(this.viewCards, "canvas");
    }

    void openDiagram(String string, boolean bl) {
        if (bl && this.curMatrix != null && this.model.dia(this.curMatrix.id) != null) {
            this.curMatrix = this.model.dia(this.curMatrix.id);
            this.cameoMatrix.open(this.model, this.curMatrix);
        } else {
            this.showCanvasCard();
        }
        Model.Dia dia = this.model.dia(string);
        if (dia == null) return;
        if (dia.xml == null) {
            return;
        }
        try {
            this.curData = new DiagramData(dia.xml);
        }
        catch (Exception exception) {
            this.curData = null;
        }
        this.curDia = dia;
        this.fillingCombo = true;
        for (int i = 0; i < this.diaSel.getItemCount(); ++i) {
            if (!this.diaSel.getItemAt((int)i).id.equals(string)) continue;
            this.diaSel.setSelectedIndex(i);
        }
        this.fillingCombo = false;
        if (!this.layoutEditable() && this.editMode) {
            this.editMode = false;
        }
        this.canvas.setDiagram(dia, this.curData, bl);
        this.renderPalette();
        this.updateBars();
    }

    void showDiagramTab() {
        this.tabs.setSelectedIndex(0);
    }

    void select(String string) {
        this.selRef = string;
        this.propsPanel.show(string);
        this.tree.selectId(string);
        this.canvas.repaint();
        this.updateBars();
    }

    void props(String string) {
        this.select(string);
        this.setPropsVisible(true);
    }

    void editText(String string) {
        this.props(string);
        SwingUtilities.invokeLater(() -> {
            JTextComponent jTextComponent = this.propsPanel.nameField != null ? this.propsPanel.nameField : this.propsPanel.nameArea;
            if (jTextComponent == null) return;
            jTextComponent.requestFocusInWindow();
            jTextComponent.scrollRectToVisible(new Rectangle(0, 0, 1, 1));
            if (!(jTextComponent instanceof JTextComponent)) return;
            jTextComponent.selectAll();
        });
    }

    void setPropsVisible(boolean bl) {
        if (this.propsVisible && !bl) {
            this.lastPropsWidth = Math.max(220, this.rightSplit.getWidth() - this.rightSplit.getDividerLocation());
        }
        this.prefs.putInt("propsW", this.lastPropsWidth);
        this.propsVisible = bl;
        this.propsPanel.scroll.setVisible(bl);
        if (bl) {
            SwingUtilities.invokeLater(() -> this.rightSplit.setDividerLocation(Math.max(300, this.rightSplit.getWidth() - this.lastPropsWidth)));
        }
        this.propsBtn.setText(bl ? "Masquer les propri\u00e9t\u00e9s" : "Propri\u00e9t\u00e9s");
        if (this.propsItem != null) {
            this.propsItem.setSelected(bl);
        }
        this.rightSplit.revalidate();
    }

    boolean propsVisible() {
        return this.propsVisible;
    }

    boolean diaEditable() {
        if (this.project == null) return false;
        if (!this.project.isZip) return false;
        if (this.curDia == null) return false;
        if (this.curData == null) return false;
        if (!this.curDia.kind.matches("(?i).*(Block Definition|Requirement Diagram|Use Case|State Machine|Sequence|Package Diagram|Internal Block|Activity Diagram).*")) return false;
        return true;
    }

    boolean layoutEditable() {
        if (this.project == null) return false;
        if (!this.project.isZip) return false;
        if (this.curDia == null) return false;
        if (this.curData == null) return false;
        return true;
    }

    void setFullScreen(boolean bl) {
        if (bl == this.fullScreen) {
            this.fullBtn.setSelected(bl);
            return;
        }
        if (bl && (this.project == null || this.curDia == null)) {
            this.fullBtn.setSelected(false);
            return;
        }
        this.fullScreen = bl;
        if (bl) {
            this.preFullBounds = this.getBounds();
            this.preFullState = this.getExtendedState();
            this.preTreeW = this.mainSplit.getDividerLocation();
            this.preProps = this.propsVisible;
            this.tabs.setSelectedIndex(0);
            GraphicsConfiguration graphicsConfiguration = this.getGraphicsConfiguration();
            Rectangle rectangle = graphicsConfiguration != null ? graphicsConfiguration.getBounds() : new Rectangle(Toolkit.getDefaultToolkit().getScreenSize());
            this.dispose();
            this.setUndecorated(true);
            this.setExtendedState(0);
            this.setBounds(rectangle);
            this.tree.setVisible(false);
            this.mainSplit.setDividerSize(0);
            this.setPropsVisible(false);
            this.status.setVisible(false);
            this.getJMenuBar().setVisible(false);
            this.setVisible(true);
            this.flash("Plein \u00e9cran \u2014 \u00c9chap ou F11 pour revenir.", false);
        } else {
            this.dispose();
            this.setUndecorated(false);
            this.tree.setVisible(true);
            this.mainSplit.setDividerSize(UIManager.getInt("SplitPane.dividerSize") > 0 ? UIManager.getInt("SplitPane.dividerSize") : 6);
            this.status.setVisible(true);
            this.getJMenuBar().setVisible(true);
            if (this.preFullBounds != null) {
                this.setBounds(this.preFullBounds);
            }
            this.setExtendedState(this.preFullState);
            this.setVisible(true);
            SwingUtilities.invokeLater(() -> {
                this.mainSplit.setDividerLocation(this.preTreeW);
                if (!this.preProps) return;
                this.setPropsVisible(true);
            });
        }
        this.fullBtn.setSelected(bl);
        this.fullBtn.setText(bl ? "Quitter le plein \u00e9cran" : "Plein \u00e9cran");
        this.fullBtn.setIcon(Icons.fullScreen(bl));
        SwingUtilities.invokeLater(this.canvas::fit);
    }

   void newDiagram(String var1) {
      if (this.project != null && this.project.isZip) {
         String var2 = var1 != null && this.model.byId.containsKey(var1)
            ? var1
            : (
               this.curDia != null
                  ? (
                     this.model.byId.containsKey(this.curDia.owner) && sixtm.Edits2.isPkg(this.model.byId.get(this.curDia.owner))
                        ? this.curDia.owner
                        : this.model.ownerPackageId(this.curDia.owner)
                  )
                  : null
            );
         String[] var3 = new String[sixtm.Edits2.DIA_TYPES.length];

         for (int var4 = 0; var4 < var3.length; var4++) {
            var3[var4] = sixtm.Edits2.DIA_TYPES[var4][0];
         }

         JComboBox var15 = new JComboBox<>(var3);
         var15.setSelectedIndex(this.prefs.getInt("newDiaType", 0));
         JTextField var5 = new JTextField(24);
         sixtm.Model.El var6 = var2 == null ? null : this.model.byId.get(var2);
         JLabel var7 = new JLabel();
         Runnable var8 = () -> {
            String var4x = sixtm.Edits2.DIA_TYPES[var15.getSelectedIndex()][4];
            String var10000;
            if (var6 == null) {
               var10000 = "à la racine du modèle";
            } else {
               switch (var4x) {
                  case "block":
                     var10000 = sixtm.Edits2.isBlockLike(this.model, var6)
                        ? "à l'intérieur du bloc « " + var6.name + " »"
                        : "⚠ sélectionne un bloc dans l'arborescence";
                     break;
                  case "sm":
                  case "int":
                  case "act":
                     var10000 = (
                           !sixtm.Edits2.isBlockLike(this.model, var6) && !var6.type.equals("uml:UseCase") && !var6.type.equals("uml:Actor")
                              ? "dans « "
                              : "comportement de « "
                        )
                        + var6.name
                        + " » ("
                        + (var4x.equals("sm") ? "nouvelle machine à états" : (var4x.equals("int") ? "nouvelle interaction" : "nouvelle activité"))
                        + ")";
                     break;
                  default:
                     var10000 = "dans le paquetage « " + (sixtm.Edits2.isPkg(var6) ? var6.name : this.model.label(this.model.ownerPackageId(var6.id))) + " »";
               }
            }

            String var5x = var10000;
            var7.setText("<html><small>Rangé " + var5x + ".<br>Sélectionne un autre élément dans l'arborescence pour changer d'endroit.</small></html>");
         };
         var15.addActionListener(var1x -> var8.run());
         var8.run();
         JPanel var9 = new JPanel(new GridBagLayout());
         GridBagConstraints var10 = new GridBagConstraints();
         var10.insets = new Insets(4, 4, 4, 4);
         var10.anchor = 17;
         var10.fill = 2;
         var10.gridx = 0;
         var10.gridy = 0;
         var9.add(new JLabel("Type"), var10);
         var10.gridx = 1;
         var9.add(var15, var10);
         var10.gridx = 0;
         var10.gridy = 1;
         var9.add(new JLabel("Nom"), var10);
         var10.gridx = 1;
         var9.add(var5, var10);
         var10.gridx = 0;
         var10.gridy = 2;
         var10.gridwidth = 2;
         var9.add(var7, var10);
         SwingUtilities.invokeLater(var5::requestFocusInWindow);
         if (JOptionPane.showConfirmDialog(this, var9, "Nouveau diagramme", 2, -1) == 0) {
            int var11 = var15.getSelectedIndex();
            this.prefs.putInt("newDiaType", var11);
            String var12 = var5.getText().trim();
            if (var12.isEmpty()) {
               var12 = sixtm.Edits2.DIA_TYPES[var11][0];
            }

            String var13 = var12;
            if (this.applyState(var4x -> sixtm.Edits2.createDiagram(var4x, this.model, var2, var11, var13), "Diagramme « " + var13 + " » créé", null)) {
               String var14 = sixtm.Edits2.lastDia;
               SwingUtilities.invokeLater(() -> {
                  this.showDiagramTab();
                  this.openDiagram(var14, false);
                  if (this.layoutEditable()) {
                     this.setEditMode(true);
                  }

                  this.tree.selectId(var14);
               });
            }
         }
      } else {
         this.flash("Ouvre d'abord un projet .mdzip.", true);
      }
   }

    /** Sort du mode modification en annulant tout ce qui a été fait depuis l'entrée dans ce mode. */
    void discardEdits() {
        if (this.project == null || this.editProject != this.project || this.editMark < 0) {
            this.setEditMode(false);
            return;
        }
        int n = this.project.hist.size() - this.editMark;
        if (n > 0 && JOptionPane.showConfirmDialog(this, "Annuler les " + n + " modification(s) faites depuis « Modifier le diagramme » ?", "Annuler les modifications", JOptionPane.OK_CANCEL_OPTION) != 0) return;
        for (int i = 0; i < n; i++) if (this.project.undo() == null) break;
        this.setEditMode(false);
        if (n > 0) {
            this.reload();
            this.flash(n + " modification(s) annulée(s). Ctrl+Y pour les rétablir.", false);
        }
    }

    void setEditMode(boolean bl) {
        boolean was = this.editMode;
        this.editMode = bl && this.layoutEditable();
        if (this.editMode && !was && this.project != null) {
            this.editMark = this.project.hist.size();
            this.editProject = this.project;
        } else if (!this.editMode) {
            this.editMark = -1;
        }
        this.selView = null;
        this.tool = null;
        this.canvas.cancelEdge();
        this.renderPalette();
        this.updateBars();
        this.canvas.repaint();
        if (this.selRef == null) return;
        this.propsPanel.show(this.selRef);
    }

    void setTool(Tool tool) {
        this.tool = tool;
        this.canvas.cancelEdge();
        this.renderPalette();
        this.canvas.setCursor(tool != null ? Cursor.getPredefinedCursor(1) : Cursor.getDefaultCursor());
        if (tool == null) return;
        this.flash(tool.node ? tool.label + " : clique sur le diagramme \u00e0 l'endroit voulu." : tool.label + " : clique sur l'\u00e9l\u00e9ment source, puis sur la cible.", false);
    }

    boolean apply(UnaryOperator<String> unaryOperator, String string) {
        return this.applyState(state -> state.with((String)unaryOperator.apply(state.text)), string, null);
    }

    boolean applyAll(UnaryOperator<Project.State> unaryOperator, String string) {
        return this.applyState(unaryOperator, string, null);
    }

    boolean applyDia(UnaryOperator<Project.State> unaryOperator, String string) {
        String string2;
        if (this.curDia == null) {
            string2 = null;
            return this.applyState(unaryOperator, string, string2);
        }
        string2 = this.curDia.sid;
        return this.applyState(unaryOperator, string, string2);
    }

    boolean applyState(UnaryOperator<Project.State> unaryOperator, String string, String string2) {
        Model model;
        Project.State state;
        try {
            state = (Project.State)unaryOperator.apply(this.project.state);
        }
        catch (Edits.EditError editError) {
            this.flash(editError.getMessage(), true);
            return false;
        }
        catch (Exception exception) {
            exception.printStackTrace();
            this.flash("Modification impossible : " + exception.getMessage(), true);
            return false;
        }
        try {
            model = new Model(state);
        }
        catch (Exception exception) {
            this.flash("Modification annul\u00e9e : le fichier serait devenu invalide.", true);
            return false;
        }
        try {
            state = Edits.syncTexts(state, this.model, model);
        }
        catch (Exception exception) {
            exception.printStackTrace();
        }
        for (Map.Entry<String, String> entry : state.bins.entrySet()) {
            String string3;
            if (Objects.equals(entry.getValue(), this.project.state.bins.get(entry.getKey())) || (string3 = Edits.binCheck(entry.getValue())) == null) continue;
            this.flash("Modification annul\u00e9e : " + string3 + ".", true);
            return false;
        }
        if (this.origOrphans == null) {
            this.origOrphans = Edits.orphans(this.project.state.text);
        }
        HashSet<String> hashSet = new HashSet<String>(Edits.orphans(state.text));
        hashSet.removeAll(this.origOrphans);
        if (!hashSet.isEmpty()) {
            this.flash("Modification refus\u00e9e : un \u00e9l\u00e9ment supprim\u00e9 est encore utilis\u00e9 ailleurs dans le mod\u00e8le (diagramme, propri\u00e9t\u00e9\u2026). Fais cette suppression dans Cameo.", true);
            return false;
        }
        this.project.push(state, string);
        this.model = model;
        this.renderAll(false);
        this.flash(string, false);
        return true;
    }

    void undo() {
        if (this.project == null) {
            return;
        }
        String string = this.project.undo();
        if (string == null) {
            this.flash("Rien \u00e0 annuler.", false);
            return;
        }
        this.reload();
        this.flash("Annul\u00e9 : " + string, false);
    }

    void redo() {
        if (this.project == null) {
            return;
        }
        String string = this.project.redo();
        if (string == null) {
            this.flash("Rien \u00e0 r\u00e9tablir.", false);
            return;
        }
        this.reload();
        this.flash("R\u00e9tabli : " + string, false);
    }

    private void reload() {
        try {
            this.model = new Model(this.project.state);
        }
        catch (Exception exception) {
            exception.printStackTrace();
        }
        this.renderAll(false);
    }

   void placeAt(String var1, double var2, double var4) {
      if (!this.diaEditable()) {
         this.flash("Ce diagramme ne peut pas être modifié ici.", true);
      } else {
         if (!this.editMode) {
            this.setEditMode(true);
         }

         sixtm.Model.Dia var6 = this.curDia;
         sixtm.DiagramData var7 = this.curData;
         if (this.applyDia(
            var8x -> sixtm.Edits.placeOn(var8x, this.model, var6, var7, var1, var2, var4), "« " + this.model.label(var1) + " » placé sur « " + var6.name + " »"
         )) {
            int var8 = sixtm.Edits.missingRels(this.model, this.curData.views, sixtm.Edits.drawnRels(this.curData), var1).size();
            if (var8 > 0) {
               Timer var9 = new Timer(
                  1200,
                  var2x -> this.flash(
                        var8 + (var8 > 1 ? " autres liens existent" : " autre lien existe") + " avec cet élément : clic droit dessus → « Liens non tracés ».",
                        false
                     )
               );
               var9.setRepeats(false);
               var9.start();
            }
         }
      }
   }

    void showMissing(String string) {
        this.propsPanel.showMissing(string);
        this.setPropsVisible(true);
    }

    void removeSelectedView() {
        if (this.canvas.multi.size() > 1) {
            this.canvas.removeSelection();
            return;
        }
        if (this.selView == null) return;
        if (this.curData == null) {
            return;
        }
        DiagramData.View view = this.curData.byVid.get(this.selView);
        if (view == null) {
            return;
        }
        Model.Dia dia = this.curDia;
        DiagramData diagramData = this.curData;
        this.selView = null;
        if (view.isLink()) {
            this.applyDia(state -> Edits.removeLink(state, this.model, dia, view), "Trait \u00ab " + this.model.label(view.ref) + " \u00bb effac\u00e9 du diagramme");
            return;
        }
        this.applyDia(state -> Edits4.removeDeep(state, this.model, dia, diagramData, view), "\u00ab " + this.model.label(view.ref) + " \u00bb retir\u00e9 du diagramme \u00ab " + dia.name + " \u00bb");
    }

    List<Tool> toolsFor(Model.Dia dia) {
        String string;
        ArrayList<Tool> arrayList = new ArrayList<Tool>();
        String string2 = string = dia == null ? "" : dia.kind;
        if (!this.diaEditable()) {
            arrayList.add(new Tool("", "Mise en page seulement", "", false));
            return arrayList;
        }
        Tool tool = new Tool("Comment", "Commentaire", "Comment", true);
        Tool tool2 = new Tool("Note", "Note", "Note", true);
        Tool tool3 = new Tool("Anchor", "Ancre (note \u2192 \u00e9l\u00e9ment)", "anchor", false);
        if (string.contains("State Machine")) {
            arrayList.add(null);
            arrayList.add(new Tool("State", "\u00c9tat", "State", true));
            arrayList.add(new Tool("Initial", "\u00c9tat initial", "Initial", true));
            arrayList.add(new Tool("Final", "\u00c9tat final", "Final", true));
            arrayList.add(new Tool("Choice", "Choix (losange)", "Choice", true));
            arrayList.add(tool);
            arrayList.add(tool2);
            arrayList.add(new Tool("", "Relations", "", false));
            arrayList.add(new Tool("Transition", "Transition", "trans", false));
            arrayList.add(tool3);
            arrayList.add(new Tool("", "Astuce : clique dans un \u00e9tat pour y cr\u00e9er un sous-\u00e9tat", "", false));
            return arrayList;
        }
        if (string.contains("Internal Block")) {
            arrayList.add(null);
            arrayList.add(new Tool("Part", "Part (bloc interne)", "Part", true));
            arrayList.add(new Tool("Port", "Port (clic sur une part)", "Port", true));
            arrayList.add(tool);
            arrayList.add(tool2);
            arrayList.add(new Tool("", "Relations", "", false));
            arrayList.add(new Tool("Connector", "Connecteur (port \u2192 port)", "conn", false));
            arrayList.add(tool3);
            arrayList.add(new Tool("", "Astuce : le port appartient au bloc qui type la part", "", false));
            return arrayList;
        }
        if (string.contains("Activity")) {
            arrayList.add(null);
            arrayList.add(new Tool("aAction", "Action (fonction)", "Action", true));
            arrayList.add(new Tool("aInitial", "D\u00e9but", "Initial", true));
            arrayList.add(new Tool("aFinal", "Fin de l'activit\u00e9", "Final", true));
            arrayList.add(new Tool("aFlowFinal", "Fin de flux", "FlowFinal", true));
            arrayList.add(new Tool("aDecision", "D\u00e9cision", "Choice", true));
            arrayList.add(new Tool("aMerge", "Fusion", "Choice", true));
            arrayList.add(new Tool("aFork", "Bifurcation (parall\u00e8le)", "Fork", true));
            arrayList.add(new Tool("aJoin", "Jonction", "Fork", true));
            arrayList.add(new Tool("aLane", "Couloir (bloc responsable)", "Lane", true));
            arrayList.add(tool);
            arrayList.add(tool2);
            arrayList.add(new Tool("", "Relations", "", false));
            arrayList.add(new Tool("ControlFlow", "Flux de contr\u00f4le", "trans", false));
            arrayList.add(new Tool("ObjectFlow", "Flux d'objets", "oflow", false));
            arrayList.add(tool3);
            arrayList.add(new Tool("", "Astuce : clique dans un couloir pour y allouer l'action", "", false));
            return arrayList;
        }
        if (string.contains("Sequence")) {
            arrayList.add(null);
            arrayList.add(new Tool("Lifeline", "Ligne de vie", "Lifeline", true));
            arrayList.add(tool);
            arrayList.add(tool2);
            arrayList.add(new Tool("", "Messages", "", false));
            arrayList.add(new Tool("asynchSignal", "Message asynchrone", "msg", false));
            arrayList.add(new Tool("synchCall", "Message synchrone", "msgSync", false));
            arrayList.add(new Tool("reply", "R\u00e9ponse", "msgReply", false));
            arrayList.add(tool3);
            return arrayList;
        }
        arrayList.add(null);
        if (string.contains("Use Case")) {
            arrayList.add(new Tool("Actor", "Acteur", "Actor", true));
            arrayList.add(new Tool("UseCase", "Cas d'utilisation", "UseCase", true));
            arrayList.add(new Tool("Block", "Bloc", "Block", true));
            if (this.model.profileHas(this.project.state.text, "Syst\u00e8me_externe")) {
                arrayList.add(new Tool("BlockExt", "Syst\u00e8me externe", "BlockExt", true));
            }
            arrayList.add(new Tool("Package", "Cadre (paquetage)", "Package", true));
        } else if (string.contains("Requirement")) {
            arrayList.add(new Tool("Req", "Exigence", "Req", true));
            arrayList.add(new Tool("Block", "Bloc", "Block", true));
        } else {
            arrayList.add(new Tool("Block", "Bloc", "Block", true));
            if (this.model.profileHas(this.project.state.text, "Syst\u00e8me_externe")) {
                arrayList.add(new Tool("BlockExt", "Syst\u00e8me externe", "BlockExt", true));
            }
            arrayList.add(new Tool("Actor", "Acteur", "Actor", true));
            arrayList.add(new Tool("Package", "Paquetage", "Package", true));
        }
        arrayList.add(tool);
        arrayList.add(tool2);
        arrayList.add(new Tool("", "Relations", "", false));
        if (string.contains("Requirement")) {
            for (String string3 : new String[]{"DeriveReqt", "Satisfy", "Refine", "Verify", "Trace"}) {
                arrayList.add(new Tool(string3, "\u00ab" + Model.stereoTxt(string3) + "\u00bb", "dep", false));
            }
        } else {
            arrayList.add(new Tool("dassoc", "Association orient\u00e9e", "dassoc", false));
            arrayList.add(new Tool("assoc", "Association", "assoc", false));
            if (string.contains("Use Case")) {
                arrayList.add(new Tool("Include", "\u00abinclude\u00bb", "dep", false));
                arrayList.add(new Tool("Extend", "\u00abextend\u00bb", "dep", false));
            } else {
                arrayList.add(new Tool("Composition", "Composition (tout \u2192 partie)", "comp", false));
                arrayList.add(new Tool("Generalization", "G\u00e9n\u00e9ralisation (fils \u2192 parent)", "gen", false));
                for (String string4 : new String[]{"Satisfy", "Refine", "Trace", "Allocate"}) {
                    arrayList.add(new Tool(string4, "\u00ab" + Model.stereoTxt(string4) + "\u00bb", "dep", false));
                }
            }
        }
        arrayList.add(tool3);
        return arrayList;
    }

    void renderPalette() {
        this.palette.removeAll();
        this.palScroll.setVisible(this.editMode);
        if (this.editMode) {
            this.palette.add(this.palButton(new Tool("select", "S\u00e9lection", "select", false), this.tool == null));
            for (Tool tool : this.toolsFor(this.curDia)) {
                if (tool == null) {
                    this.palette.add(this.palGroup("\u00c9l\u00e9ments"));
                    continue;
                }
                if (tool.id.isEmpty()) {
                    this.palette.add(this.palGroup(tool.label));
                    continue;
                }
                this.palette.add(this.palButton(tool, this.tool != null && this.tool.id.equals(tool.id)));
            }
        }
        this.palette.revalidate();
        this.palette.repaint();
        this.palScroll.getParent().revalidate();
    }

    private JComponent palGroup(String string) {
        JLabel jLabel = new JLabel(string){

            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D graphics2D = (Graphics2D)graphics;
                graphics2D.setPaint(new GradientPaint(0.0f, 0.0f, Theme.palGrp1(), 0.0f, this.getHeight(), Theme.palGrp2()));
                graphics2D.fillRect(0, 0, this.getWidth(), this.getHeight());
                graphics2D.setColor(Theme.palLine());
                graphics2D.drawRect(0, 0, this.getWidth() - 1, this.getHeight() - 1);
                super.paintComponent(graphics);
            }
        };
        jLabel.setBorder(new EmptyBorder(3, 6, 3, 6));
        jLabel.setFont(jLabel.getFont().deriveFont(1, 12.0f));
        jLabel.setForeground(Theme.palText());
        jLabel.setAlignmentX(0.0f);
        jLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        JPanel jPanel = new JPanel(new BorderLayout());
        jPanel.setOpaque(false);
        jPanel.setBorder(new EmptyBorder(8, 0, 3, 0));
        jPanel.add(jLabel);
        jPanel.setAlignmentX(0.0f);
        jPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        return jPanel;
    }

    private JComponent palButton(Tool tool, boolean bl) {
        JButton jButton = new JButton(tool.label, Icons.tool(tool.icon));
        jButton.setHorizontalAlignment(2);
        jButton.setAlignmentX(0.0f);
        jButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        jButton.setFocusable(false);
        jButton.setBorder(new CompoundBorder(new LineBorder(bl ? Theme.palOnLine() : Theme.palBg()), new EmptyBorder(4, 6, 4, 6)));
        jButton.setContentAreaFilled(bl);
        jButton.setOpaque(bl);
        jButton.setBackground(Theme.palOn());
        jButton.setForeground(Theme.palText());
        jButton.setToolTipText(tool.id.equals("select") ? "S\u00e9lection : d\u00e9placer les formes" : (tool.node ? "Clique sur le diagramme pour cr\u00e9er" : "Clique sur la source, puis sur la cible"));
        jButton.addActionListener(actionEvent -> this.setTool(tool.id.equals("select") || this.tool != null && this.tool.id.equals(tool.id) ? null : tool));
        return jButton;
    }

    void updateBars() {
        int n;
        boolean bl = this.project != null;
        int n2 = n = bl ? this.project.log.size() : 0;
        this.journalBtn.setText((String)(n == 0 ? "Aucune modification" : n + (n > 1 ? " modifications" : " modification")));
        this.journalBtn.setForeground(n > 0 ? Theme.hl() : Theme.muted());
        this.journalBtn.setVisible(bl);
        this.undoItem.setEnabled(bl && !this.project.hist.isEmpty());
        this.redoItem.setEnabled(bl && !this.project.redo.isEmpty());
        this.saveItem.setEnabled(bl && this.project.isZip);
        this.rhpItem.setEnabled(bl);
        this.reportItem.setEnabled(bl);
        this.zipItem.setEnabled(bl);
        this.closeItem.setEnabled(bl);
        this.exportItem.setEnabled(this.curData != null || this.curMatrix != null || this.curTable != null);
        this.undoItem.setText((String)(bl && !this.project.hist.isEmpty() ? "Annuler : " + Util.truncate((String)this.project.hist.peek()[1], 50) : "Annuler"));
        this.redoItem.setText((String)(bl && !this.project.redo.isEmpty() ? "R\u00e9tablir : " + Util.truncate((String)this.project.redo.peek()[1], 50) : "R\u00e9tablir"));
        this.stylePanel.setVisible(this.editMode);
        boolean bl2 = this.layoutEditable();
        this.editBtn.setEnabled(bl2);
        this.editBtn.setSelected(this.editMode);
        this.editBtn.setText(this.editMode ? "Terminer la modification" : "Modifier le diagramme");
        this.discardBtn.setVisible(this.editMode);
        this.discardBtn.setEnabled(this.editMode && this.project != null && this.editProject == this.project && this.editMark >= 0 && this.project.hist.size() > this.editMark);
        this.editBtn.setToolTipText(bl2 ? null : "Ce type de diagramme ne peut pas encore \u00eatre modifi\u00e9 ici (s\u00e9quence, \u00e9tats\u2026)");
        this.editItem.setEnabled(bl2);
        this.editItem.setSelected(this.editMode);
        this.missingItem.setEnabled(this.editMode);
        this.rmItem.setEnabled(bl);
        this.propsItem.setSelected(this.propsVisible);
        this.missingBtn.setVisible(this.editMode);
        this.rmViewBtn.setVisible(this.editMode);
        this.rmViewBtn.setEnabled(this.selView != null || this.canvas.multi.size() > 1);
        this.editHint.setVisible(this.editMode);
        this.exportBtn.setEnabled(this.curData != null || this.curMatrix != null || this.curTable != null);
    }

    void showJournal() {
        if (this.project == null) {
            return;
        }
        JPopupMenu jPopupMenu = new JPopupMenu();
        if (this.project.log.isEmpty()) {
            JMenuItem jMenuItem = new JMenuItem("Tes modifications appara\u00eetront ici.");
            jMenuItem.setEnabled(false);
            jPopupMenu.add(jMenuItem);
        }
        int n = 1;
        Iterator<String> iterator = this.project.log.iterator();
        while (true) {
            if (!iterator.hasNext()) {
                jPopupMenu.show(this.journalBtn, 0, this.journalBtn.getHeight());
                return;
            }
            String string = iterator.next();
            JMenuItem jMenuItem = new JMenuItem(n++ + ". " + string);
            jMenuItem.setEnabled(false);
            jPopupMenu.add(jMenuItem);
        }
    }

    void showKeys() {
        String string = "<html><body style='font-family:sans-serif;font-size:11px;width:360px'><b>Raccourcis clavier</b><table cellpadding=3>" + App.row("Ctrl+Z", "Annuler") + App.row("Ctrl+Y \u00b7 Ctrl+Maj+Z", "R\u00e9tablir") + App.row("Ctrl+S", "Enregistrer le .mdzip") + App.row("Ctrl+O", "Ouvrir un projet") + App.row("Suppr", "Sur le diagramme : retirer la forme ou le trait s\u00e9lectionn\u00e9. Dans l'arborescence : supprimer l'\u00e9l\u00e9ment du mod\u00e8le (2 appuis)") + App.row("Ctrl+D", "Supprimer l'\u00e9l\u00e9ment s\u00e9lectionn\u00e9 du mod\u00e8le") + App.row("F2 \u00b7 double-clic", "Renommer sur place (Entr\u00e9e valide, \u00c9chap annule)") + App.row("Double-clic", "Sur un \u00e9l\u00e9ment marqu\u00e9 du petit r\u00e2teau : ouvrir son diagramme (ex. le diagramme de s\u00e9quence d'un cas d'utilisation) ; sinon, renommer") + App.row("Ctrl+clic \u00b7 cadre", "S\u00e9lection multiple (en mode modification) ; Ctrl+A : tout") + App.row("Ctrl+C \u00b7 X \u00b7 V", "Copier \u00b7 couper du diagramme \u00b7 coller (ici ou sur un autre diagramme)") + App.row("Ctrl+Maj+V", "Coller comme nouveaux \u00e9l\u00e9ments (copies)") + App.row("Ctrl+Maj+D", "Dupliquer la s\u00e9lection") + App.row("Glisser un texte de trait", "En mode modification : d\u00e9placer le nom, la multiplicit\u00e9 ou le \u00abinclude\u00bb d'un trait") + App.row("Ctrl+L", "Ranger le diagramme automatiquement") + App.row("Ctrl+G", "Grille magn\u00e9tique (Alt : d\u00e9placement libre)") + App.row("Clic molette", "D\u00e9placer la vue (Alt+glisser en mode modification)") + App.row("Entr\u00e9e", "Propri\u00e9t\u00e9s de l'\u00e9l\u00e9ment s\u00e9lectionn\u00e9") + App.row("Fl\u00e8ches", "D\u00e9placer la forme s\u00e9lectionn\u00e9e (Maj : plus vite)") + App.row("Ctrl+E", "Exporter le diagramme en PNG") + App.row("Ctrl+F", "Chercher dans l'arborescence") + App.row("Ctrl+0 \u00b7 + \u00b7 \u2212", "Ajuster \u00b7 zoomer \u00b7 d\u00e9zoomer") + App.row("\u00c9chap", "Annuler l'outil ou fermer le panneau") + "</table></body></html>";
        JOptionPane.showMessageDialog(this, string, "Raccourcis \u2014 6TM", -1);
    }

    private static String row(String string, String string2) {
        return "<tr><td valign=top><code>" + string + "</code></td><td>" + string2 + "</td></tr>";
    }

    void flash(String string, boolean bl) {
        this.toast.setText(string);
        this.toast.setBackground(bl ? Theme.hl() : (Theme.dark ? Util.hex("#3a4250") : Util.hex("#18202c")));
        this.toast.setForeground(Color.WHITE);
        Dimension dimension = this.toast.getPreferredSize();
        int n = Math.min(dimension.width, this.getWidth() - 60);
        this.toast.setBounds((this.layers.getWidth() - n) / 2, this.layers.getHeight() - dimension.height - 28, n, dimension.height);
        this.toast.setVisible(true);
        this.toastTimer.setInitialDelay(bl ? 5500 : 3500);
        this.toastTimer.restart();
    }

    void exportPng() {
        boolean mx = this.curMatrix != null;
        boolean tb = this.curTable != null;
        if (this.curData == null && !mx && !tb) {
            this.flash("Aucun diagramme \u00e0 exporter.", true);
            return;
        }
        BufferedImage bufferedImage = tb ? this.cameoTable.render(2.0) : mx ? this.cameoMatrix.render(2.0) : this.canvas.render(2.0);
        JFileChooser jFileChooser = new NativeChooser(this.prefs.get("dir", System.getProperty("user.home")));
        jFileChooser.setSelectedFile(new File(jFileChooser.getCurrentDirectory(), (tb ? this.curTable : mx ? this.curMatrix : this.curDia).name.replaceAll("[\\\\/:*?\"<>|]+", "_").trim() + ".png"));
        jFileChooser.setFileFilter(new FileNameExtensionFilter("Image PNG", "png"));
        if (jFileChooser.showSaveDialog(this) != 0) {
            return;
        }
        File file = jFileChooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".png")) {
            file = new File(file.getParentFile(), file.getName() + ".png");
        }
        try {
            ImageIO.write((RenderedImage)bufferedImage, "png", file);
            this.flash("Image enregistr\u00e9e : " + file.getName(), false);
            return;
        }
        catch (Exception exception) {
            this.flash("Export impossible : " + exception.getMessage(), true);
        }
    }

    void exportRhapsody() {
        if (this.project == null) return;
        if (this.model == null) {
            return;
        }
        String string = this.project.fileName.replaceAll("(?i)\\.(mdzip|zip|rpyx|rpy)$", "").replaceAll("_modifie(_\\d+)?$", "");
        JFileChooser jFileChooser = new NativeChooser(this.prefs.get("dir", System.getProperty("user.home")));
        jFileChooser.setSelectedFile(new File(jFileChooser.getCurrentDirectory(), RhpExport.safe(string) + "_Rhapsody.zip"));
        jFileChooser.setFileFilter(new FileNameExtensionFilter("Projet Rhapsody zipp\u00e9 (*.zip)", "zip"));
        if (jFileChooser.showSaveDialog(this) != 0) {
            return;
        }
        File file = jFileChooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".zip")) {
            file = new File(file.getParentFile(), file.getName() + ".zip");
        }
        try {
            RhpExport rhpExport = new RhpExport(this.model, RhpExport.safe(string));
            Files.write(file.toPath(), rhpExport.build(), new OpenOption[0]);
            JOptionPane.showMessageDialog(this, "<html><b>Projet Rhapsody cr\u00e9\u00e9 :</b> " + file.getName() + "<br><br>Contenu : " + rhpExport.report() + ".<br><br>D\u00e9zippe-le, puis ouvre le fichier <b>" + RhpExport.safe(string) + ".rpyx</b> dans Rhapsody.<br>Diagrammes export\u00e9s : cas d\u2019utilisation, blocs et exigences. Pas encore : machines \u00e0 \u00e9tats, s\u00e9quences, activit\u00e9s, blocs internes (les parts et ports sont bien export\u00e9s dans le mod\u00e8le).</html>", NAME, 1);
            return;
        }
        catch (Exception exception) {
            exception.printStackTrace();
            JOptionPane.showMessageDialog(this, "Export impossible :\n" + exception.getMessage(), NAME, 0);
        }
    }

    Ai.Provider provider() {
        try {
            return Ai.Provider.valueOf(this.prefs.get("aiProvider", "GEMINI"));
        }
        catch (Exception exception) {
            return Ai.Provider.GEMINI;
        }
    }

   Object[] aiSettings(boolean var1) {
      sixtm.Ai.Provider var2 = this.provider();
      String var3 = this.prefs.get(var2.pref(), "");
      if (!var3.isEmpty() && !var1) {
         return new Object[]{var2, var3};
      } else {
         JComboBox var4 = new JComboBox<>(sixtm.Ai.Provider.values());
         var4.setSelectedItem(var2);
         JTextField var5 = new JTextField(var3, 42);
         JLabel var6 = new JLabel();
         JButton var7 = new JButton();
         Runnable var8 = () -> {
            sixtm.Ai.Provider var5x = (sixtm.Ai.Provider)var4.getSelectedItem();
            var6.setText(
               "<html>Colle ta clé API "
                  + var5x.label
                  + ". Elle reste enregistrée sur ce PC.<br><br>Pour l'obtenir : "
                  + var5x.help
                  + "<br>La clé commence par « "
                  + var5x.prefix
                  + " ».</html>"
            );
            var7.setText("Ouvrir " + var5x.site);
            var5.setText(this.prefs.get(var5x.pref(), ""));
         };
         var4.addActionListener(var1x -> var8.run());
         var8.run();
         var7.addActionListener(var1x -> {
            try {
               Desktop.getDesktop().browse(new URI(((sixtm.Ai.Provider)var4.getSelectedItem()).url));
            } catch (Exception var3x) {
            }
         });
         JPanel var9 = new JPanel(new BorderLayout(6, 6));
         var9.add(new JLabel("IA utilisée :"), "West");
         var9.add(var4, "Center");
         JPanel var10 = new JPanel(new BorderLayout(6, 10));
         var10.add(var9, "North");
         var10.add(var6, "Center");
         JPanel var11 = new JPanel(new BorderLayout(6, 6));
         var11.add(var5, "North");
         var11.add(var7, "South");
         javax.swing.JRadioButton ecoB = new javax.swing.JRadioButton("<html><b>Économe</b> : 1 requête par génération (idéal avec Gemini gratuit)</html>", !sixtm.AiTools.maxQuality());
         javax.swing.JRadioButton maxB = new javax.swing.JRadioButton("<html><b>Qualité maximale</b> : génération puis relecture et correction automatiques<br>(2 requêtes, conseillé avec une clé payante)</html>", sixtm.AiTools.maxQuality());
         ButtonGroup qbg = new ButtonGroup();
         qbg.add(ecoB);
         qbg.add(maxB);
         JPanel qual = new JPanel(new java.awt.GridLayout(0, 1, 2, 4));
         qual.setBorder(javax.swing.BorderFactory.createTitledBorder("Niveau de l'IA"));
         qual.add(ecoB);
         qual.add(maxB);
         qual.add(new JLabel("<html><small>Requêtes IA envoyées aujourd'hui par 6TM : " + sixtm.AiTools.today()
            + " · le quota gratuit Gemini se recharge chaque jour vers " + sixtm.AiTools.geminiReset() + "</small></html>"));
         JPanel southP = new JPanel(new BorderLayout(6, 10));
         southP.add(var11, "North");
         southP.add(qual, "South");
         var10.add(southP, "South");
         if (JOptionPane.showConfirmDialog(this, var10, "Paramètres de l'IA", 2, -1) != 0) {
            return null;
         } else {
            sixtm.Ai.Provider var12 = (sixtm.Ai.Provider)var4.getSelectedItem();
            String var13 = var5.getText().strip();
            sixtm.AiTools.setMaxQuality(maxB.isSelected());
            this.prefs.put("aiProvider", var12.name());
            if (!var13.isEmpty()) {
               this.prefs.put(var12.pref(), var13);
            }

            return var13.isEmpty() ? null : new Object[]{var12, var13};
         }
      }
   }

   void generateFromCdc() {
      if (this.confirmDiscard() && sixtm.Template.ensure(this)) {
         Object[] var1 = this.aiSettings(false);
         if (var1 != null) {
            final sixtm.Ai.Provider var2 = (sixtm.Ai.Provider)var1[0];
            final String var3 = (String)var1[1];
            JFileChooser var4 = new NativeChooser(this.prefs.get("cdcDir", this.prefs.get("dir", System.getProperty("user.home"))));
            var4.setDialogTitle("Choisis le cahier des charges");
            var4.setFileFilter(
               new FileNameExtensionFilter("Cahier des charges (*.pdf, *.docx, *.odt, *.txt, *.md)", "pdf", "docx", "docm", "odt", "pptx", "txt", "md")
            );
            if (var4.showOpenDialog(this) == 0) {
               final Path var5 = var4.getSelectedFile().toPath();
               this.prefs.put("cdcDir", var5.toAbsolutePath().getParent().toString());
               final JTextArea var6 = new JTextArea(3, 40);
               var6.setLineWrap(true);
               var6.setWrapStyleWord(true);
               JPanel var7 = new JPanel(new BorderLayout(4, 6));
               var7.add(
                  new JLabel(
                     "<html><b>"
                        + var5.getFileName()
                        + "</b> — analysé par "
                        + var2.label
                        + " <i>(changer : Outils &gt; Paramètres de l'IA)</i><br><br>Précisions pour l'IA (facultatif) : nom du système, phases à considérer, niveau de détail…</html>"
                  ),
                  "North"
               );
               var7.add(new JScrollPane(var6), "Center");
               if (JOptionPane.showConfirmDialog(this, var7, "Générer le projet", 2, -1) == 0) {
                  final JDialog var8 = new JDialog(this, "Génération en cours", true);
                  final JLabel var9 = new JLabel("Lecture du document…");
                  JProgressBar var10 = new JProgressBar();
                  var10.setIndeterminate(true);
                  JPanel var11 = new JPanel(new BorderLayout(8, 8));
                  var11.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
                  var11.add(var9, "North");
                  var11.add(var10, "Center");
                  var11.add(new JLabel("<html><small>L'analyse prend en général 30 secondes à 2 minutes.</small></html>"), "South");
                  var8.setContentPane(var11);
                  var8.pack();
                  var8.setSize(Math.max(460, var8.getWidth()), var8.getHeight());
                  var8.setLocationRelativeTo(this);
                  var8.setDefaultCloseOperation(0);
                  SwingWorker var12 = new SwingWorker<Object[], String>() {
                     protected Object[] doInBackground() throws Exception {
                        Map var1 = sixtm.Ai.analyse(var2, var3, var5, var6.getText(), var1x -> this.publish(new String[]{var1x}));
                        if (sixtm.AiTools.maxQuality()) {
                           this.publish(new String[]{"Relecture et correction du modèle par l'IA…"});
                           var1 = sixtm.AiTools.review(var2, var3, var5, var6.getText(), var1, sixtm.Gemini.basePrompt(""), var1x -> this.publish(new String[]{var1x}));
                        }
                        this.publish(new String[]{"Construction du projet Cameo…"});

                        try {
                           Files.writeString(Paths.get(System.getProperty("java.io.tmpdir"), "6tm_derniere_analyse.json"), sixtm.Json.write(var1));
                        } catch (Exception var3x) {
                        }

                        sixtm.Sources.lastSpec = var1;
                        return sixtm.CdcGen.fromSpec(var1);
                     }

                     @Override
                     protected void process(List<String> var1) {
                        var9.setText((String)var1.get(var1.size() - 1));
                     }

                     @Override
                     protected void done() {
                        var8.dispose();

                        try {
                           Object[] var1 = this.get();
                           App.this.openGenerated((byte[])var1[0], sixtm.RhpExport.safe((String)var1[1]) + ".mdzip");
                           sixtm.AiTools.setRefDoc(App.this, var5);
                           JOptionPane.showMessageDialog(
                              App.this,
                              "<html><b>Projet « "
                                 + var1[1]
                                 + " » généré.</b><br><br>"
                                 + var1[2]
                                 + ".<br><br>Relis-le : c'est un premier jet produit par une IA.<br>Fichier &gt; Enregistrer sous… pour le garder en .mdzip et l'ouvrir dans Cameo.</html>",
                              "6TM",
                              1
                           );
                        } catch (Exception var3x) {
                           Throwable var2x = var3x instanceof ExecutionException && var3x.getCause() != null ? var3x.getCause() : var3x;
                           var2x.printStackTrace();
                           String where = "";
                           for (StackTraceElement f : var2x.getStackTrace()) if (f.getClassName().startsWith("sixtm.")) { where = "\n(" + f.getClassName().substring(6) + ":" + f.getLineNumber() + ")"; break; }
                           boolean saved = Files.exists(Paths.get(System.getProperty("java.io.tmpdir"), "6tm_derniere_analyse.json"));
                           JOptionPane.showMessageDialog(App.this, "Génération impossible :\n" + var2x.getMessage() + where
                              + (saved ? "\n\nLa réponse de l'IA est gardée : après une mise à jour de 6TM, Outils > Reconstruire le dernier projet généré\nrefait le projet sans nouvelle requête." : ""), "6TM", 0);
                        }
                     }
                  };
                  var12.execute();
                  var8.setVisible(true);
               }
            }
         }
      }
   }

    /** Envoie le projet ouvert à l'IA, qui complète ce qui manque ; le résultat s'ouvre comme un nouveau projet. */
    void improveWithAi() {
        if (this.project == null || this.model == null) {
            this.flash("Ouvre d'abord un projet Cameo à compléter.", true);
            return;
        }
        if (!this.project.isZip) {
            this.flash("Seuls les projets .mdzip peuvent être complétés.", true);
            return;
        }
        Object[] cfg = this.aiSettings(false);
        if (cfg == null) return;
        final Ai.Provider prov = (Ai.Provider) cfg[0];
        final String key = (String) cfg[1];
        final Path[] doc = {null};
        JLabel docLbl = new JLabel("aucun (l'IA complète à partir du modèle)");
        JButton pick = new JButton("Joindre le cahier des charges…");
        pick.addActionListener(e -> {
            JFileChooser fc = new NativeChooser(this.prefs.get("cdcDir", this.prefs.get("dir", System.getProperty("user.home"))));
            fc.setFileFilter(new FileNameExtensionFilter("Cahier des charges (*.pdf, *.docx, *.odt, *.txt, *.md)", "pdf", "docx", "docm", "odt", "pptx", "txt", "md"));
            if (fc.showOpenDialog(this) == 0) {
                doc[0] = fc.getSelectedFile().toPath();
                this.prefs.put("cdcDir", doc[0].toAbsolutePath().getParent().toString());
                docLbl.setText(doc[0].getFileName().toString());
            }
        });
        JTextArea hint = new JTextArea(3, 42);
        hint.setLineWrap(true);
        hint.setWrapStyleWord(true);
        JPanel docRow = new JPanel(new BorderLayout(8, 0));
        docRow.add(pick, "West");
        docRow.add(docLbl, "Center");
        JPanel pane = new JPanel(new BorderLayout(4, 8));
        pane.add(new JLabel("<html><b>Compléter « " + this.project.fileName + " » avec " + prov.label + "</b><br><br>"
            + "L'IA lit ce qui existe déjà et ajoute ce qui manque : besoins, exigences, liens de traçabilité,<br>"
            + "acteurs, cas d'utilisation, scénarios, états, concepts, architecture, activités, allocations.<br>"
            + "Rien n'est modifié ni supprimé ; le résultat s'ouvre comme un <b>nouveau projet</b>.<br><br>"
            + "Cahier des charges (facultatif, recommandé) :</html>"), "North");
        pane.add(docRow, "Center");
        JPanel south = new JPanel(new BorderLayout(4, 4));
        south.add(new JLabel("Précisions pour l'IA (facultatif) : ce qu'il faut compléter en priorité…"), "North");
        south.add(new JScrollPane(hint), "Center");
        pane.add(south, "South");
        if (JOptionPane.showConfirmDialog(this, pane, "Améliorer avec l'IA", 2, -1) != 0) return;
        final byte[] bytes;
        final Model oldModel = this.model;
        final String baseName = this.project.fileName.replaceAll("(?i)\\.(mdzip|zip|rpyx|rpy)$", "");
        try {
            Path tmp = Files.createTempFile("6tm_ameliorer", ".mdzip");
            this.project.save(tmp);
            bytes = Files.readAllBytes(tmp);
            Files.deleteIfExists(tmp);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Lecture du projet impossible :\n" + ex.getMessage(), NAME, 0);
            return;
        }
        final String existing = Json.write(new Reverse(oldModel).spec());
        final JDialog dlg = new JDialog(this, "Amélioration en cours", true);
        final JLabel step = new JLabel("Lecture du projet…");
        JProgressBar bar = new JProgressBar();
        bar.setIndeterminate(true);
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        p.add(step, "North");
        p.add(bar, "Center");
        p.add(new JLabel("<html><small>L'analyse prend en général 1 à 3 minutes.</small></html>"), "South");
        dlg.setContentPane(p);
        dlg.pack();
        dlg.setSize(Math.max(460, dlg.getWidth()), dlg.getHeight());
        dlg.setLocationRelativeTo(this);
        dlg.setDefaultCloseOperation(0);
        SwingWorker<Object[], String> w = new SwingWorker<Object[], String>() {
            protected Object[] doInBackground() throws Exception {
                Map<String, Object> spec;
                Gemini.existing = existing;
                try {
                    spec = Ai.analyse(prov, key, doc[0], hint.getText(), s -> this.publish(s));
                } finally {
                    Gemini.existing = null;
                }
                if (AiTools.maxQuality()) {
                    this.publish("Relecture et correction par l'IA…");
                    String base;
                    Gemini.existing = existing;
                    try {
                        base = Gemini.prompt("");
                    } finally {
                        Gemini.existing = null;
                    }
                    spec = AiTools.review(prov, key, doc[0], hint.getText(), spec, base, s -> this.publish(s));
                }
                this.publish("Ajout des éléments manquants au projet…");
                try {
                    Files.writeString(Paths.get(System.getProperty("java.io.tmpdir"), "6tm_derniere_amelioration.json"), Json.write(spec));
                } catch (Exception ignored) {
                }
                Sources.lastSpec = spec;
                return CdcGen.improve(spec, bytes, oldModel);
            }

            protected void process(List<String> c) {
                step.setText(c.get(c.size() - 1));
            }

            protected void done() {
                dlg.dispose();
                try {
                    Object[] r = this.get();
                    Path keepDoc = AiTools.refDoc(App.this);
                    App.this.openGenerated((byte[]) r[0], RhpExport.safe(baseName) + "_complete.mdzip");
                    AiTools.setRefDoc(App.this, doc[0] != null ? doc[0] : keepDoc);
                    String rep = String.valueOf(r[2]);
                    JOptionPane.showMessageDialog(App.this, "<html><b>Projet complété.</b><br><br>Ajouts : " + (rep.isEmpty() ? "aucun (le projet semblait déjà complet)" : rep)
                        + ".<br><br>Les diagrammes qui existaient déjà et reçoivent des nouveautés sont recréés avec le suffixe « (complété par l'IA) ».<br>"
                        + "Ton fichier d'origine n'est pas modifié : Fichier &gt; Enregistrer sous… pour garder la version complétée.</html>", NAME, 1);
                } catch (Exception ex) {
                    Throwable t = ex instanceof ExecutionException && ex.getCause() != null ? ex.getCause() : ex;
                    t.printStackTrace();
                    String where = "";
                    for (StackTraceElement f : t.getStackTrace()) if (f.getClassName().startsWith("sixtm.")) { where = "\n(" + f.getClassName().substring(6) + ":" + f.getLineNumber() + ")"; break; }
                    JOptionPane.showMessageDialog(App.this, "Amélioration impossible :\n" + t.getMessage() + where
                        + "\n\nLa réponse de l'IA est gardée dans 6tm_derniere_amelioration.json (dossier temporaire).", NAME, 0);
                }
            }
        };
        w.execute();
        dlg.setVisible(true);
    }

    /** Refait le dernier projet généré à partir de la réponse de l'IA gardée sur le disque : aucune requête. */
    void rebuildLast() {
        Path f = Paths.get(System.getProperty("java.io.tmpdir"), "6tm_derniere_analyse.json");
        if (!Files.exists(f)) {
            JOptionPane.showMessageDialog(this, "Aucune analyse gardée : génère d'abord un projet depuis un cahier des charges.", NAME, 1);
            return;
        }
        try {
            if (!Template.ensure(this)) return;
            @SuppressWarnings("unchecked") Map<String, Object> spec = (Map<String, Object>) Json.parse(Files.readString(f));
            Sources.lastSpec = spec;
            Object[] r = CdcGen.fromSpec(spec);
            Path keep = AiTools.refDoc(this);
            this.openGenerated((byte[]) r[0], RhpExport.safe((String) r[1]) + ".mdzip");
            if (keep != null) AiTools.setRefDoc(this, keep);
            JOptionPane.showMessageDialog(this, "<html><b>Projet « " + Util.xesc(String.valueOf(r[1])) + " » reconstruit</b> à partir de la dernière réponse de l'IA ("
                + Files.getLastModifiedTime(f).toString().replace('T', ' ').substring(0, 16) + "), sans nouvelle requête.<br><br>" + r[2]
                + ".<br><br>Outils &gt; Cahier des charges du projet… pour lui rattacher le document.</html>", NAME, 1);
        } catch (Exception ex) {
            ex.printStackTrace();
            String where = "";
            for (StackTraceElement e : ex.getStackTrace()) if (e.getClassName().startsWith("sixtm.")) { where = "\n(" + e.getClassName().substring(6) + ":" + e.getLineNumber() + ")"; break; }
            JOptionPane.showMessageDialog(this, "Reconstruction impossible :\n" + ex + where, NAME, 0);
        }
    }

    void openGenerated(byte[] byArray, String string) throws Exception {
        Project project = Project.load(byArray, string, null);
        Map<String, Object> spec = Sources.lastSpec;
        Sources.lastSpec = null;
        if (spec != null) {
            try {
                project.state = project.state.with(Sources.fromSpec(project.state.text, new Model(project.state), spec));
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
        project.imported = true;
        project.importReport = "";
        Model model = new Model(project.state);
        this.project = project;
        this.model = model;
        this.origOrphans = null;
        this.curDia = null;
        this.curData = null;
        this.selRef = null;
        this.selView = null;
        this.editMode = false;
        this.tool = null;
        ((CardLayout)this.center.getLayout()).show(this.center, "main");
        this.tree.resetExpansion();
        this.renderAll(true);
        this.setTitle("6TM \u2014 " + string + " (g\u00e9n\u00e9r\u00e9 par IA, non enregistr\u00e9)");
        this.updateBars();
    }

    void exportAllPng() {
        if (this.project == null) return;
        if (this.model == null) {
            return;
        }
        ArrayList<Model.Dia> arrayList = new ArrayList<Model.Dia>();
        for (Model.Dia object2 : this.model.diagrams) {
            if (object2.xml == null && !"matrix".equals(object2.cfgKind) || object2.cfgKind != null && !"matrix".equals(object2.cfgKind)) continue;
            arrayList.add(object2);
        }
        if (arrayList.isEmpty()) {
            this.flash("Aucun diagramme \u00e0 exporter.", true);
            return;
        }
        String string = this.project.fileName.replaceAll("(?i)\\.(mdzip|zip|rpyx|rpy)$", "").replaceAll("_modifie(_\\d+)?$", "");
        JFileChooser jFileChooser = new NativeChooser(this.prefs.get("dir", System.getProperty("user.home")));
        jFileChooser.setSelectedFile(new File(jFileChooser.getCurrentDirectory(), RhpExport.safe(string) + "_diagrammes.zip"));
        jFileChooser.setFileFilter(new FileNameExtensionFilter("Archive zip (*.zip)", "zip"));
        if (jFileChooser.showSaveDialog(this) != 0) {
            return;
        }
        File file = jFileChooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".zip")) {
            file = new File(file.getParentFile(), file.getName() + ".zip");
        }
        this.setCursor(Cursor.getPredefinedCursor(3));
        int n = 0;
        ArrayList<String> arrayList2 = new ArrayList<String>();
        HashSet<String> hashSet = new HashSet<String>();
        try (ZipOutputStream exception = new ZipOutputStream(Files.newOutputStream(file.toPath(), new OpenOption[0]));){
            int n2 = 0;
            for (Model.Dia dia : arrayList) {
                ++n2;
                try {
                    BufferedImage bufferedImage;
                    if ("matrix".equals(dia.cfgKind)) {
                        CameoMatrix cmx = new CameoMatrix(this);
                        cmx.open(this.model, dia);
                        bufferedImage = cmx.render(2.0);
                    } else {
                    DiagramCanvas exception2 = new DiagramCanvas(this);
                    exception2.setSize(1200, 800);
                    exception2.setDiagram(dia, new DiagramData(dia.xml), true);
                    bufferedImage = exception2.render(2.0);
                    }
                    if (bufferedImage == null) {
                        arrayList2.add(dia.name);
                        continue;
                    }
                    String string2 = String.format("%02d_%s", n2, dia.name.replaceAll("[\\\\/:*?\"<>|]+", "_").strip());
                    Object object = string2;
                    int n3 = 2;
                    while (!hashSet.add((String)object)) {
                        object = string2 + "_" + n3++;
                    }
                    ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
                    ImageIO.write((RenderedImage)bufferedImage, "png", byteArrayOutputStream);
                    exception.putNextEntry(new ZipEntry((String)object + ".png"));
                    exception.write(byteArrayOutputStream.toByteArray());
                    exception.closeEntry();
                    ++n;
                }
                catch (Exception exception3) {
                    arrayList2.add(dia.name);
                }
            }
        }
        catch (Exception exception4) {
            this.setCursor(Cursor.getDefaultCursor());
            JOptionPane.showMessageDialog(this, "Export impossible :\n" + exception4.getMessage(), NAME, 0);
            return;
        }
        this.setCursor(Cursor.getDefaultCursor());
        this.flash(n + " diagramme(s) export\u00e9(s) dans " + file.getName() + (String)(arrayList2.isEmpty() ? "" : " \u2014 non export\u00e9s : " + String.join((CharSequence)", ", arrayList2)), !arrayList2.isEmpty());
    }

    void generateReport() {
        if (this.project == null) return;
        if (this.model == null) {
            return;
        }
        String string = this.project.fileName.replaceAll("(?i)\\.(mdzip|zip|rpyx|rpy)$", "").replaceAll("_modifie(_\\d+)?$", "");
        JTextField jTextField = new JTextField(ReportGen.guessSystem(this.model, string), 28);
        JTextField jTextField2 = new JTextField(this.prefs.get("repTitle", "Exigences syst\u00e8me"), 28);
        JTextField jTextField3 = new JTextField(this.prefs.get("repAuthor", System.getProperty("user.name", "")), 28);
        JCheckBox jCheckBox = new JCheckBox("Ajouter les points \u00e0 v\u00e9rifier (contr\u00f4les qualit\u00e9 du mod\u00e8le)", this.prefs.getBoolean("repChecks", true));
        JCheckBox jCheckBox2 = new JCheckBox("Ajouter la structure du projet (arborescence)", this.prefs.getBoolean("repTree", true));
        JCheckBox jCheckBox3 = new JCheckBox("Mettre les diagrammes non class\u00e9s en annexe", this.prefs.getBoolean("repAnnex", true));
        JPanel jPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gridBagConstraints = new GridBagConstraints();
        gridBagConstraints.insets = new Insets(4, 4, 4, 4);
        gridBagConstraints.anchor = 17;
        gridBagConstraints.fill = 2;
        Object[][] objectArrayArray = new Object[][]{{"Nom du syst\u00e8me", jTextField}, {"Titre du document", jTextField2}, {"Auteur", jTextField3}};
        for (int i = 0; i < objectArrayArray.length; ++i) {
            gridBagConstraints.gridx = 0;
            gridBagConstraints.gridy = i;
            gridBagConstraints.weightx = 0.0;
            jPanel.add((Component)new JLabel((String)objectArrayArray[i][0]), gridBagConstraints);
            gridBagConstraints.gridx = 1;
            gridBagConstraints.weightx = 1.0;
            jPanel.add((Component)objectArrayArray[i][1], gridBagConstraints);
        }
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridwidth = 2;
        gridBagConstraints.gridy = 3;
        jPanel.add((Component)jCheckBox, gridBagConstraints);
        gridBagConstraints.gridy = 4;
        jPanel.add((Component)jCheckBox2, gridBagConstraints);
        gridBagConstraints.gridy = 5;
        jPanel.add((Component)jCheckBox3, gridBagConstraints);
        gridBagConstraints.gridy = 6;
        jPanel.add((Component)new JLabel("<html><small>Les diagrammes sont dessin\u00e9s dans le style actuel (" + DiagramCanvas.styleName() + ").</small></html>"), gridBagConstraints);
        if (JOptionPane.showConfirmDialog(this, jPanel, "Rapport Word", 2, -1) != 0) {
            return;
        }
        this.prefs.put("repTitle", jTextField2.getText().trim());
        this.prefs.put("repAuthor", jTextField3.getText().trim());
        this.prefs.putBoolean("repChecks", jCheckBox.isSelected());
        this.prefs.putBoolean("repTree", jCheckBox2.isSelected());
        this.prefs.putBoolean("repAnnex", jCheckBox3.isSelected());
        JFileChooser jFileChooser = new NativeChooser(this.prefs.get("dir", System.getProperty("user.home")));
        jFileChooser.setSelectedFile(new File(jFileChooser.getCurrentDirectory(), RhpExport.safe(jTextField.getText().trim().isEmpty() ? string : jTextField.getText().trim()) + "_" + RhpExport.safe(jTextField2.getText().trim()) + ".docx"));
        jFileChooser.setFileFilter(new FileNameExtensionFilter("Document Word (*.docx)", "docx"));
        if (jFileChooser.showSaveDialog(this) != 0) {
            return;
        }
        File file = jFileChooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".docx")) {
            file = new File(file.getParentFile(), file.getName() + ".docx");
        }
        ReportGen.Options options = new ReportGen.Options();
        options.sys = jTextField.getText().trim();
        options.title = jTextField2.getText().trim();
        options.author = jTextField3.getText().trim();
        options.project = this.project.fileName;
        options.checks = jCheckBox.isSelected();
        options.tree = jCheckBox2.isSelected();
        options.annex = jCheckBox3.isSelected();
        this.setCursor(Cursor.getPredefinedCursor(3));
        try {
            ReportGen reportGen = new ReportGen(this, this.model, options);
            Files.write(file.toPath(), reportGen.build(), new OpenOption[0]);
            this.setCursor(Cursor.getDefaultCursor());
            int n = JOptionPane.showOptionDialog(this, "<html><b>Rapport cr\u00e9\u00e9 :</b> " + file.getName() + "<br>" + reportGen.report + ".<br><br>\u00c0 l\u2019ouverture, Word propose de mettre \u00e0 jour les champs : r\u00e9ponds <b>Oui</b> pour avoir les num\u00e9ros de page du sommaire.</html>", NAME, -1, 1, null, new Object[]{"Ouvrir", "Fermer"}, "Ouvrir");
            if (n != 0) return;
            if (!Desktop.isDesktopSupported()) return;
            try {
                Desktop.getDesktop().open(file);
                return;
            }
            catch (Exception exception) {
                return;
            }
        }
        catch (Exception exception) {
            this.setCursor(Cursor.getDefaultCursor());
            exception.printStackTrace();
            JOptionPane.showMessageDialog(this, "G\u00e9n\u00e9ration impossible :\n" + String.valueOf(exception), NAME, 0);
        }
    }

    static void copy(String string) {
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(string), null);
    }

    public static void main(String[] stringArray) {
        System.setProperty("java.net.useSystemProxies", "true");
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("sun.java2d.uiScale.enabled", "true");
        Theme.install(Preferences.userNodeForPackage(App.class).getBoolean("dark", false));
        SwingUtilities.invokeLater(() -> {
            App app = new App();
            app.setVisible(true);
            if (stringArray.length <= 0) return;
            if (!Files.exists(Paths.get(stringArray[0], new String[0]), new LinkOption[0])) return;
            app.openFile(Paths.get(stringArray[0], new String[0]));
        });
    }







    private final class MItem
    extends JMenuItem {
        MItem(String string) {
            super(string);
        }

        @Override
        protected boolean processKeyBinding(KeyStroke keyStroke, KeyEvent keyEvent, int n, boolean bl) {
            if (App.this.ownedByShortcuts(keyStroke)) return false;
            if (!super.processKeyBinding(keyStroke, keyEvent, n, bl)) return false;
            return true;
        }
    }

    private final class MCheck
    extends JCheckBoxMenuItem {
        MCheck(String string) {
            super(string);
        }

        @Override
        protected boolean processKeyBinding(KeyStroke keyStroke, KeyEvent keyEvent, int n, boolean bl) {
            if (App.this.ownedByShortcuts(keyStroke)) return false;
            if (!super.processKeyBinding(keyStroke, keyEvent, n, bl)) return false;
            return true;
        }
    }

    static final class Tool {
        final String id;
        final String label;
        final String icon;
        final boolean node;

        Tool(String string, String string2, String string3, boolean bl) {
            this.id = string;
            this.label = string2;
            this.icon = string3;
            this.node = bl;
        }
    }
}
