package sixtm;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.datatransfer.DataFlavor;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RectangularShape;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.lang.invoke.CallSite;
import java.util.ArrayList;
import java.util.List;
import java.awt.Stroke;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.Vector;
import java.util.function.UnaryOperator;
import java.util.prefs.Preferences;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.swing.JComboBox;
import javax.swing.JTextField;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.TransferHandler;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import sixtm.App;
import sixtm.DiagramData;
import sixtm.Edits;
import sixtm.Edits2;
import sixtm.Model;
import sixtm.Project;
import sixtm.ReportGen;
import sixtm.Util;

final class DiagramCanvas
extends JComponent {
    static final Color BLK1 = Util.hex("#dccb9a");
    static final Color BLK2 = Util.hex("#fffee2");
    static final Color BLK_S = Util.hex("#8f7a50");
    static final Color REQ1 = Util.hex("#fde2dc");
    static final Color REQ2 = Color.WHITE;
    static final Color REQ_S = Util.hex("#a1786b");
    static final Color NOTE1 = Util.hex("#ededed");
    static final Color NOTE2 = Color.WHITE;
    static final Color NOTE_S = Util.hex("#444444");
    static final Color TNOTE1 = Util.hex("#fde69c");
    static final Color TNOTE2 = Util.hex("#fffbea");
    static final Color PKG1 = Util.hex("#cbd6ff");
    static final Color PKG2 = Color.WHITE;
    static final Color PKG_S = Util.hex("#555555");
    static final Color UC1 = Util.hex("#fffbc4");
    static final Color UC2 = Util.hex("#ffffee");
    static final Color UC_S = Util.hex("#8c8a5a");
    static final Color ST1 = Util.hex("#fffbc2");
    static final Color ST2 = Util.hex("#fffff6");
    static final Color ST_S = Util.hex("#a99a5c");
    static final Color SD1 = Util.hex("#bfe1d0");
    static final Color SD2 = Util.hex("#eef7f2");
    static final Color SD_S = Util.hex("#4f8a6c");
    static final Color ACT = Util.hex("#c2e3d3");
    static final Color SD_ICO = Util.hex("#3a9a5c");
    static final Color LINE = Util.hex("#2b2b2b");
    static final Color ACTOR_S = Util.hex("#5a4a2a");
    static final Color HEAD = Util.hex("#ffffdb");
    static final Color HL = Util.hex("#e8590c");
    static final Color SEL = Util.hex("#2d73bb");
    static final Color SHADOW = new Color(154, 154, 154, 190);
    static final String FONT = "Arial";
    static final Font F_TXT = new Font("Arial", 0, 11);
    static final Font F_B = new Font("Arial", 1, 11).deriveFont(11.5f);
    static final Font F_ST = new Font("Arial", 0, 11).deriveFont(10.5f);
    static final Font F_SM = new Font("Arial", 0, 10);
    static final Font F_NOTE = new Font("Arial", 0, 11).deriveFont(10.5f);
    static final Font F_TITLE = new Font("Arial", 1, 11).deriveFont(11.5f);
    static final Font F_PKG = new Font("Arial", 1, 12).deriveFont(12.5f);
    final App app;
    Model.Dia dia;
    DiagramData dd;
    double scale = 1.0;
    double ox = 0.0;
    double oy = 0.0;
    private final List<Object[]> hits = new ArrayList<Object[]>();
    private Point panStart;
    private double panOx;
    private double panOy;
    private DiagramData.View moving;
    /** Texte d'un trait (nom, multiplicité, «include»…) en cours de déplacement. */
    private DiagramData.View textMoving;
    private double mvX0;
    private double mvY0;
    private double mvDx;
    private double mvDy;
    private DiagramData.View sizing;
    private int sizeH = -1;
    private double[] sizeBox;
    private Point pressPt;
    private Point rubberTo;
    private boolean edgeDrag;
    private DiagramData.View linkEdit;
    private int linkIdx;
    private List<double[]> linkPts;
    private double[][] linkOrig;
    private boolean linkMoved;
    private DiagramData.View edgeSrc;
    /** Sélection multiple (identifiants de vues), en mode modification. */
    final java.util.LinkedHashSet<String> multi = new java.util.LinkedHashSet<>();
    private final java.util.Set<DiagramData.View> movingAll = new java.util.HashSet<>();
    private boolean groupMove;
    private Point marqStart;
    private Point marqTo;
    private boolean marqAdd;
    private JTextField inplace;
    private String inplaceRef;
    static final int GRID = 10;
    static boolean grid = Preferences.userNodeForPackage(App.class).getBoolean("grid", false);
    boolean exporting;
    final List<Object[]> noteHits = new ArrayList<Object[]>();
    static final int[] HCUR = new int[]{6, 8, 7, 11, 5, 9, 4, 10};
    private double msgY;
    static boolean rhapsody = Preferences.userNodeForPackage(App.class).get("diaStyle", "cameo").equals("rhapsody");
    static boolean msgNumbers = Preferences.userNodeForPackage(App.class).getBoolean("msgNumbers", true);
    static boolean capella = false; // style Capella désactivé pour l'instant
    static boolean darkDia = Preferences.userNodeForPackage(App.class).getBoolean("darkDiagrams", false);
    private java.awt.image.BufferedImage darkBuf;
    static final Color C_COMP = new Color(150, 177, 218);
    static final Color C_COMP_MIN = new Color(195, 230, 255);
    static final Color C_BORDER = new Color(74, 74, 151);
    static final Color C_ACT = new Color(198, 230, 255);
    static final Color C_ACT_MIN = new Color(218, 253, 255);
    static final Color C_CAPA_MIN = Util.hex("#FDFCFA");
    static final Color C_CAPA = Util.hex("#E0CAB0");
    static final Color C_CAPA_B = Util.hex("#563B18");
    static final Color C_STATE = new Color(208, 208, 208);
    static final Color C_STATE_MIN = new Color(239, 239, 239);
    static final Color C_STATE_B = new Color(117, 117, 117);
    static final Color C_CHOICE = new Color(168, 168, 168);
    static final Color C_CLASS = new Color(232, 224, 210);
    static final Color C_CLASS_B = new Color(123, 105, 79);
    static final Color C_LIFE = new Color(128, 128, 128);
    static final Color C_FRAG = new Color(242, 242, 242);
    static final Color C_FUNC = new Color(197, 255, 166);
    static final Color C_FUNC_MIN = new Color(244, 255, 224);
    static final Color C_FUNC_B = new Color(77, 137, 20);
    static final Font C_F = new Font("Segoe UI", 0, 11);
    static final Font C_FB = new Font("Segoe UI", 1, 11);
    static final Font C_FS = new Font("Segoe UI", 0, 10);
    static final Color R_BLUE = Util.hex("#5b8fd6");
    static final Color R_BLUE2 = Util.hex("#dbe8f8");
    static final Color R_NAVY = Util.hex("#14287a");
    static final Color R_LINK = Util.hex("#7a7a7a");
    static final Color R_FRAME = Util.hex("#c2c0c0");
    static final Color R_FILL = Util.hex("#f7f7f7");
    static final Color R_TITLE = Util.hex("#2a4fc4");
    static final Color R_RED = Util.hex("#c00000");
    static final Color R_ST = Util.hex("#2741c8");
    static final Color R_HEAD1 = Util.hex("#f4f8fe");
    static final Color R_HEAD2 = Util.hex("#c6daf3");
    static final Color R_HATCH = Util.hex("#9a9a9a");
    static final Font R_F = new Font("Tahoma", 0, 11).deriveFont(11.5f);
    static final Font R_FB = new Font("Tahoma", 1, 11).deriveFont(11.5f);
    static final Font R_FS = new Font("Tahoma", 0, 9).deriveFont(9.5f);
    static final Font R_FT = new Font("Tahoma", 0, 12).deriveFont(12.5f);

   DiagramCanvas(final sixtm.App var1) {
      this.app = var1;
      this.setLayout(null);
      this.setBackground(Color.WHITE);
      this.setOpaque(true);
      this.setFocusable(true);
      MouseAdapter var2 = new MouseAdapter() {
         @Override
         public void mousePressed(MouseEvent var1x) {
            DiagramCanvas.this.requestFocusInWindow();
            if (var1x.isPopupTrigger()) {
               DiagramCanvas.this.popup(var1x);
            } else {
               if (SwingUtilities.isLeftMouseButton(var1x)) {
                  DiagramCanvas.this.press(var1x);
               } else if (SwingUtilities.isMiddleMouseButton(var1x)) {
                  DiagramCanvas.this.startPan(var1x.getPoint());
               }
            }
         }

         @Override
         public void mouseReleased(MouseEvent var1x) {
            if (var1x.isPopupTrigger()) {
               DiagramCanvas.this.popup(var1x);
            } else {
               DiagramCanvas.this.release(var1x);
            }
         }

         @Override
         public void mouseDragged(MouseEvent var1x) {
            DiagramCanvas.this.drag(var1x);
         }

         @Override
         public void mouseMoved(MouseEvent var1x) {
            if (DiagramCanvas.this.edgeSrc != null) {
               DiagramCanvas.this.rubberTo = var1x.getPoint();
               DiagramCanvas.this.repaint();
            }

            if (var1.editMode && var1.tool == null) {
               Object[] var2 = DiagramCanvas.this.handleAt(var1x.getPoint());
               sixtm.DiagramData.View var3 = DiagramCanvas.this.selLink();
               Object[] var4 = var3 == null ? null : DiagramCanvas.this.linkHandleAt(var3, var1x.getPoint());
               DiagramCanvas.this.setCursor(
                  var2 != null
                     ? Cursor.getPredefinedCursor(sixtm.DiagramCanvas.HCUR[(Integer)var2[1]])
                     : (var4 != null ? Cursor.getPredefinedCursor(12) : DiagramCanvas.this.textAt(var1x.getPoint()) != null ? Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR) : Cursor.getDefaultCursor())
               );
            }
         }

         @Override
         public void mouseClicked(MouseEvent var1x) {
            if (var1x.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(var1x) && DiagramCanvas.this.selLink() != null) {
               sixtm.DiagramData.View var2 = DiagramCanvas.this.selLink();
               Object[] var3 = DiagramCanvas.this.linkHandleAt(var2, var1x.getPoint());
               if (var3 != null && var3[0].equals("pt") && (Integer)var3[1] > 0 && (Integer)var3[1] < var2.pts.length - 1) {
                  ArrayList<double[]> var4 = new ArrayList<>(Arrays.asList(var2.pts));
                  var4.remove(((Integer)var3[1]).intValue());
                  DiagramCanvas.this.linkCommit(var2, var4.toArray(new double[0][]), "Coude supprimé");
                  return;
               }
            }

            if (var1x.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(var1x)) {
               sixtm.DiagramData.View var5 = DiagramCanvas.this.noteAt(var1x.getPoint());
               if (var5 != null && DiagramCanvas.this.hitAt(var1x.getPoint()) == null) {
                  DiagramCanvas.this.editNote(var5);
                  return;
               }

               sixtm.DiagramData.View var6 = DiagramCanvas.this.hitAt(var1x.getPoint());
               if (var6 != null && var6.ref != null && var1.model.byId.containsKey(var6.ref)) {
                  if (var6.isShape() && DiagramCanvas.this.openAttached(var6, var1x.getPoint())) return;
                  if (var1.project.isZip) {
                     if (!DiagramCanvas.this.startInplace(var6)) var1.editText(var6.ref);
                  } else {
                     var1.props(var6.ref);
                  }
               }
            }
         }

         @Override
         public void mouseWheelMoved(MouseWheelEvent var1x) {
            Point2D var2 = DiagramCanvas.this.toModel(var1x.getPoint());
            DiagramCanvas.this.zoomAt(var1x.getWheelRotation() > 0 ? 0.8928571428571428 : 1.12, var2, var1x.getPoint());
         }
      };
      this.addMouseListener(var2);
      this.addMouseMotionListener(var2);
      this.addMouseWheelListener(var2);
      this.setTransferHandler(new TransferHandler() {
         @Override
         public boolean canImport(TransferSupport var1x) {
            return var1.diaEditable() && var1x.isDataFlavorSupported(DataFlavor.stringFlavor);
         }

         @Override
         public boolean importData(TransferSupport var1x) {
            try {
               String var2 = (String)var1x.getTransferable().getTransferData(DataFlavor.stringFlavor);
               if (!var2.startsWith("sixtm:")) {
                  return false;
               } else {
                  Point2D var3 = DiagramCanvas.this.toModel(var1x.getDropLocation().getDropPoint());
                  var1.placeAt(var2.substring(6), var3.getX(), var3.getY());
                  return true;
               }
            } catch (Exception var4) {
               return false;
            }
         }
      });
   }

    void setDiagram(Model.Dia dia, DiagramData diagramData, boolean bl) {
        boolean same = bl && dia != null && this.dia != null && dia.id.equals(this.dia.id);
        this.cancelInplace();
        if (!same || diagramData == null) this.multi.clear();
        else this.multi.removeIf(v -> !diagramData.byVid.containsKey(v));
        this.movingAll.clear();
        this.groupMove = false;
        this.marqStart = null;
        this.dia = dia;
        this.dd = diagramData;
        this.edgeSrc = null;
        this.moving = null;
        if (!bl) {
            SwingUtilities.invokeLater(this::fit);
        }
        this.repaint();
    }

    Point2D toModel(Point point) {
        return new Point2D.Double((double)point.x / this.scale + this.ox, (double)point.y / this.scale + this.oy);
    }

    void fit() {
        if (this.dd == null) return;
        if (this.getWidth() < 10) {
            return;
        }
        double d = (double)this.getWidth() / this.dd.bw;
        double d2 = (double)this.getHeight() / this.dd.bh;
        this.scale = Math.min(d, d2);
        this.ox = this.dd.bx - ((double)this.getWidth() / this.scale - this.dd.bw) / 2.0;
        this.oy = this.dd.by - ((double)this.getHeight() / this.scale - this.dd.bh) / 2.0;
        this.repaint();
    }

    void zoomAt(double d, Point2D point2D, Point point) {
        this.scale = Math.max(0.05, Math.min(20.0, this.scale * d));
        this.ox = point2D.getX() - (double)point.x / this.scale;
        this.oy = point2D.getY() - (double)point.y / this.scale;
        this.repaint();
    }

    void zoom(double d) {
        Point point = new Point(this.getWidth() / 2, this.getHeight() / 2);
        this.zoomAt(d, this.toModel(point), point);
    }

    DiagramData.View noteAt(Point point) {
        Point2D point2D = this.toModel(point);
        int n = this.noteHits.size() - 1;
        while (n >= 0) {
            Object[] objectArray = this.noteHits.get(n);
            if (((Shape)objectArray[1]).contains(point2D)) {
                return (DiagramData.View)objectArray[0];
            }
            --n;
        }
        return null;
    }

    void editNote(DiagramData.View view) {
        if (!this.app.project.isZip) return;
        if (this.app.curDia == null) return;
        if (this.app.curDia.sid == null) {
            return;
        }
        JTextArea jTextArea = new JTextArea(view.text == null ? "" : view.text, 6, 36);
        jTextArea.setLineWrap(true);
        jTextArea.setWrapStyleWord(true);
        if (JOptionPane.showConfirmDialog(this.app, new JScrollPane(jTextArea), "Texte de la note", 2, -1) != 0) {
            return;
        }
        String string = jTextArea.getText().trim();
        if (string.equals(view.text == null ? "" : view.text.trim())) {
            return;
        }
        String string2 = this.app.curDia.sid;
        String string3 = view.vid;
        this.app.applyDia(state -> state.withBin(string2, Edits.binSetText(state.bins.get(string2), string3, string)), "Note modifi\u00e9e");
    }

    DiagramData.View hitAt(Point point) {
        Point2D point2D = this.toModel(point);
        int n = this.hits.size() - 1;
        while (n >= 0) {
            Object[] objectArray = this.hits.get(n);
            if (((Shape)objectArray[1]).contains(point2D)) {
                return (DiagramData.View)objectArray[0];
            }
            --n;
        }
        return null;
    }

    boolean resizable(DiagramData.View view) {
        if (view == null) return false;
        if (!view.isShape()) return false;
        if (!(view.w > 0.0)) return false;
        if (Set.of("LifeLineLine", "Activation", "InteractionOperand", "Region", "PseudoState", "FinalState", "SequenceLifeline").contains(view.cls)) return false;
        if (view.cls.equals("DiagramFrame")) return true;
        if (view.ref != null) {
            if (this.app.model.byId.containsKey(view.ref)) return true;
        }
        if (!view.cls.equals("Note")) return false;
        return true;
    }

    DiagramData.View selShape() {
        if (this.dd == null) return null;
        if (this.multi.size() > 1) return null;
        if (this.app.selView == null) {
            return null;
        }
        DiagramData.View view = this.dd.byVid.get(this.app.selView);
        if (!this.resizable(view)) return null;
        DiagramData.View view2 = view;
        return view2;
    }

    double[] handlePt(double[] dArray, int n) {
        double d = dArray[0];
        double d2 = dArray[1];
        double d3 = dArray[2];
        double d4 = dArray[3];
        double[][] dArrayArray = new double[][]{{d, d2}, {d + d3 / 2.0, d2}, {d + d3, d2}, {d + d3, d2 + d4 / 2.0}, {d + d3, d2 + d4}, {d + d3 / 2.0, d2 + d4}, {d, d2 + d4}, {d, d2 + d4 / 2.0}};
        return dArrayArray[n];
    }

    Point toScreen(double d, double d2) {
        return new Point((int)Math.round((d - this.ox) * this.scale), (int)Math.round((d2 - this.oy) * this.scale));
    }

    Object[] handleAt(Point point) {
        DiagramData.View view = this.selShape();
        if (view == null) {
            return null;
        }
        double[] dArray = new double[]{view.x, view.y, view.w, Math.max(view.h, view.drawnH)};
        int n = 0;
        while (n < 8) {
            double[] dArray2 = this.handlePt(dArray, n);
            Point point2 = this.toScreen(dArray2[0], dArray2[1]);
            if (Math.abs(point2.x - point.x) <= 6 && Math.abs(point2.y - point.y) <= 6) {
                return new Object[]{view, n};
            }
            ++n;
        }
        return null;
    }

    DiagramData.View selLink() {
        if (this.dd == null) return null;
        if (this.app.selView == null) return null;
        if (!this.app.editMode) {
            return null;
        }
        DiagramData.View view = this.dd.byVid.get(this.app.selView);
        if (view == null) return null;
        if (!view.isLink()) return null;
        if (view.pts == null) return null;
        if (view.cls.startsWith("Seq")) return null;
        DiagramData.View view2 = view;
        return view2;
    }

    Object[] linkHandleAt(DiagramData.View view, Point point) {
        Point point2;
        int n;
        for (n = 0; n < view.pts.length; ++n) {
            point2 = this.toScreen(view.pts[n][0], view.pts[n][1]);
            if (Math.abs(point2.x - point.x) > 6 || Math.abs(point2.y - point.y) > 6) continue;
            return new Object[]{"pt", n};
        }
        n = 0;
        while (n + 1 < view.pts.length) {
            point2 = this.toScreen((view.pts[n][0] + view.pts[n + 1][0]) / 2.0, (view.pts[n][1] + view.pts[n + 1][1]) / 2.0);
            if (point2.distance(point) <= 6.0) {
                return new Object[]{"mid", n};
            }
            ++n;
        }
        return null;
    }

    void linkCommit(DiagramData.View view, double[][] dArray, String string) {
        this.app.applyDia(state -> Edits2.setLinkPoints(state, this.dia, view, dArray), string + " (\u00ab " + (view.ref != null && this.app.model.byId.containsKey(view.ref) ? this.app.model.label(view.ref) : view.cls) + " \u00bb)");
    }

    void linkStraight(DiagramData.View view) {
        DiagramData.View view2 = this.dd.byVid.get(view.l1);
        DiagramData.View view3 = this.dd.byVid.get(view.l2);
        if (view2 == null) return;
        if (view3 == null) {
            return;
        }
        int[][] nArray = Edits.linkGeom(view2, view3);
        this.linkCommit(view, new double[][]{{nArray[0][0], nArray[0][1]}, {nArray[1][0], nArray[1][1]}}, "Trait redress\u00e9");
    }

    void linkRect(DiagramData.View view) {
        DiagramData.View view2 = this.dd.byVid.get(view.l1);
        DiagramData.View view3 = this.dd.byVid.get(view.l2);
        if (view2 == null) return;
        if (view3 == null) {
            return;
        }
        this.linkCommit(view, Edits2.rectilinear(view2, view3), "Trait \u00e0 angles droits");
    }

    boolean movable(DiagramData.View view) {
        if (view == null) return false;
        if (!view.isShape()) return false;
        if (view.hasKids && (Set.of("Swimlane", "SwimlaneHeader", "SwimlaneCell", "CombinedFragment").contains(view.cls) || this.dia != null && this.dia.kind.contains("Sequence"))) return false;
        if (view.ref == null) return false;
        if (!this.app.model.byId.containsKey(view.ref)) return false;
        if (Set.of("DiagramFrame", "LifeLineLine", "Activation", "InteractionOperand", "Region").contains(view.cls)) return false;
        return true;
    }

   private void press(MouseEvent var1) {
      sixtm.DiagramData.View var2 = this.hitAt(var1.getPoint());
      if (this.app.editMode && this.app.tool != null) {
         boolean var11 = this.edgeSrc == null;
         this.toolClick(var2, var1);
         this.edgeDrag = var11 && this.edgeSrc != null;
         this.pressPt = var1.getPoint();
         this.rubberTo = var1.getPoint();
      } else {
         if (this.app.editMode && this.app.tool == null) {
            sixtm.DiagramData.View var3 = this.selLink();
            if (var3 != null) {
               Object[] var4 = this.linkHandleAt(var3, var1.getPoint());
               if (var4 != null) {
                  this.linkEdit = var3;
                  this.linkOrig = var3.pts;
                  this.linkPts = new ArrayList<>();

                  for (double[] var8 : var3.pts) {
                     this.linkPts.add((double[])var8.clone());
                  }

                  this.linkMoved = false;
                  int var12 = (Integer)var4[1];
                  if (var4[0].equals("mid")) {
                     this.linkPts
                        .add(var12 + 1, new double[]{(var3.pts[var12][0] + var3.pts[var12 + 1][0]) / 2.0, (var3.pts[var12][1] + var3.pts[var12 + 1][1]) / 2.0});
                     this.linkIdx = var12 + 1;
                  } else {
                     this.linkIdx = var12;
                  }

                  return;
               }
            }
         }

         if (this.app.editMode && this.app.tool == null) {
            Object[] var9 = this.handleAt(var1.getPoint());
            if (var9 != null) {
               this.sizing = (sixtm.DiagramData.View)var9[0];
               this.sizeH = (Integer)var9[1];
               this.sizeBox = new double[]{this.sizing.x, this.sizing.y, this.sizing.w, Math.max(this.sizing.h, this.sizing.drawnH)};
               return;
            }
         }

         if (this.app.editMode && this.app.tool == null && !var1.isAltDown()) {
            sixtm.DiagramData.View tv = this.textAt(var1.getPoint());
            if (tv != null) {
               this.textMoving = tv;
               this.movingAll.clear();
               this.movingAll.add(tv);
               Point2D p0 = this.toModel(var1.getPoint());
               this.mvX0 = p0.getX();
               this.mvY0 = p0.getY();
               this.mvDx = this.mvDy = 0.0;
               return;
            }
         }

         if (this.app.editMode && this.app.tool == null && (var1.isControlDown() || var1.isShiftDown() || var1.isMetaDown()) && var2 != null && this.selectable(var2)) {
            this.toggleMulti(var2);
            return;
         }

         if (this.app.editMode && this.movable(var2)) {
            this.moving = var2;
            this.groupMove = this.multi.size() > 1 && this.multi.contains(var2.vid);
            if (!this.groupMove) this.multi.clear();
            this.computeMovingAll();
            Point2D var10 = this.toModel(var1.getPoint());
            this.mvX0 = var10.getX();
            this.mvY0 = var10.getY();
            this.mvDx = this.mvDy = 0.0;
            this.app.selView = var2.vid;
            this.app.focusDia = true;
         } else if (this.app.editMode && this.app.tool == null && !var1.isAltDown() && (var2 == null || "DiagramFrame".equals(var2.cls) || !this.selectable(var2))) {
            this.marqStart = var1.getPoint();
            this.marqTo = var1.getPoint();
            this.marqAdd = var1.isControlDown() || var1.isShiftDown() || var1.isMetaDown();
         } else {
            this.startPan(var1.getPoint());
         }
      }
   }

   private void drag(MouseEvent var1) {
      if (this.linkEdit != null) {
         Point2D var20 = this.toModel(var1.getPoint());
         double var21 = (double)Math.round(var20.getX());
         double var22 = (double)Math.round(var20.getY());
         boolean var23 = this.linkIdx == 0 || this.linkIdx == this.linkPts.size() - 1;
         if (var23) {
            sixtm.DiagramData.View var8 = this.dd.byVid.get(this.linkIdx == 0 ? this.linkEdit.l1 : this.linkEdit.l2);
            if (var8 != null && var8.w > 0.0) {
               double[] var25 = sixtm.Edits2.toBorder(var8, var21, var22);
               var21 = var25[0];
               var22 = var25[1];
            }
         } else if ((var1.getModifiersEx() & 64) == 0) {
            double[] var24 = this.linkPts.get(this.linkIdx - 1);
            double[] var26 = this.linkPts.get(this.linkIdx + 1);

            for (double[] var28 : new double[][]{var24, var26}) {
               if (Math.abs(var28[0] - var21) < 6.0 / this.scale + 2.0) {
                  var21 = var28[0];
               }

               if (Math.abs(var28[1] - var22) < 6.0 / this.scale + 2.0) {
                  var22 = var28[1];
               }
            }
         }

         this.linkPts.set(this.linkIdx, new double[]{var21, var22});
         this.linkEdit.pts = this.linkPts.toArray(new double[0][]);
         this.linkMoved = true;
         this.repaint();
      } else if (this.edgeSrc != null && this.app.tool != null) {
         this.rubberTo = var1.getPoint();
         this.repaint();
      } else if (this.textMoving != null) {
         Point2D tp = this.toModel(var1.getPoint());
         this.mvDx = tp.getX() - this.mvX0;
         this.mvDy = tp.getY() - this.mvY0;
         this.setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
         this.repaint();
      } else if (this.sizing == null) {
         if (this.moving != null) {
            Point2D var19 = this.toModel(var1.getPoint());
            this.mvDx = var19.getX() - this.mvX0;
            this.mvDy = var19.getY() - this.mvY0;
            if (grid && !var1.isAltDown()) {
               this.mvDx = Math.round((this.moving.x + this.mvDx) / GRID) * (double)GRID - this.moving.x;
               this.mvDy = Math.round((this.moving.y + this.mvDy) / GRID) * (double)GRID - this.moving.y;
            }
            this.setCursor(Cursor.getPredefinedCursor(13));
            this.repaint();
         } else if (this.marqStart != null) {
            this.marqTo = var1.getPoint();
            this.repaint();
         } else {
            if (this.panStart != null) {
               this.ox = this.panOx - (double)(var1.getX() - this.panStart.x) / this.scale;
               this.oy = this.panOy - (double)(var1.getY() - this.panStart.y) / this.scale;
               this.setCursor(Cursor.getPredefinedCursor(13));
               this.repaint();
            }
         }
      } else {
         Point2D var2 = this.toModel(var1.getPoint());
         double var3 = this.sizing.x;
         double var5 = this.sizing.y;
         double var7 = this.sizing.x + this.sizing.w;
         double var9 = this.sizing.y + Math.max(this.sizing.h, this.sizing.drawnH);
         double var11 = (double)Math.round(var2.getX());
         double var13 = (double)Math.round(var2.getY());
         if (grid && !var1.isAltDown()) {
            var11 = Math.round(var11 / GRID) * (double)GRID;
            var13 = Math.round(var13 / GRID) * (double)GRID;
         }
         double var15 = 24.0;
         double var17 = 16.0;
         if (this.sizeH == 0 || this.sizeH == 6 || this.sizeH == 7) {
            var3 = Math.min(var11, var7 - var15);
         }

         if (this.sizeH == 2 || this.sizeH == 3 || this.sizeH == 4) {
            var7 = Math.max(var11, var3 + var15);
         }

         if (this.sizeH == 0 || this.sizeH == 1 || this.sizeH == 2) {
            var5 = Math.min(var13, var9 - var17);
         }

         if (this.sizeH == 4 || this.sizeH == 5 || this.sizeH == 6) {
            var9 = Math.max(var13, var5 + var17);
         }

         this.sizeBox = new double[]{var3, var5, var7 - var3, var9 - var5};
         this.repaint();
      }
   }

   private void release(MouseEvent var1) {
      this.setCursor(this.app.tool != null ? Cursor.getPredefinedCursor(1) : Cursor.getDefaultCursor());
      if (this.linkEdit != null) {
         sixtm.DiagramData.View var10 = this.linkEdit;
         double[][] var13 = this.linkPts.toArray(new double[0][]);
         this.linkEdit = null;
         if (this.linkMoved) {
            var10.pts = this.linkOrig;
            this.linkCommit(var10, var13, "Tracé modifié");
         } else {
            var10.pts = this.linkOrig;
            this.repaint();
         }
      } else if (this.textMoving != null) {
         sixtm.DiagramData.View tv = this.textMoving;
         double dx = this.mvDx, dy = this.mvDy;
         this.textMoving = null;
         this.movingAll.clear();
         this.mvDx = this.mvDy = 0.0;
         if (Math.hypot(dx, dy) > 2.0) {
            if (tv.roleMult != null || tv.roleName != null) sixtm.DiagramData.markPlaced(tv.vid);
            String what = tv.text == null || tv.text.isBlank() ? "Texte" : "Texte « " + liveText(this.app.model, tv) + " »";
            this.app.applyDia(st -> sixtm.Edits.setViewBox(st, this.dia, this.dd, tv, tv.x + dx, tv.y + dy, Math.max(tv.w, 1), Math.max(tv.h, 1)), what + " déplacé sur « " + this.dia.name + " »");
         } else this.repaint();
      } else if (this.edgeDrag) {
         this.edgeDrag = false;
         if (this.edgeSrc != null && this.app.tool != null && this.pressPt != null && this.pressPt.distance(var1.getPoint()) > 8.0) {
            sixtm.DiagramData.View var9 = this.hitAt(var1.getPoint());
            this.toolClick(var9, var1);
         }

         this.rubberTo = null;
         this.repaint();
      } else if (this.sizing != null) {
         sixtm.DiagramData.View var8 = this.sizing;
         double[] var12 = this.sizeBox;
         this.sizing = null;
         this.sizeH = -1;
         this.sizeBox = null;
         if (var12 != null
            && (
               Math.abs(var12[0] - var8.x) > 1.0
                  || Math.abs(var12[1] - var8.y) > 1.0
                  || Math.abs(var12[2] - var8.w) > 1.0
                  || Math.abs(var12[3] - Math.max(var8.h, var8.drawnH)) > 1.0
            )) {
            this.app
               .applyDia(
                  var3x -> sixtm.Edits.setViewBox(var3x, this.dia, this.dd, var8, var12[0], var12[1], var12[2], var12[3]),
                  "« "
                     + (var8.ref != null && this.app.model.byId.containsKey(var8.ref) ? this.app.model.label(var8.ref) : var8.cls)
                     + " » redimensionné sur « "
                     + this.dia.name
                     + " »"
               );
         } else {
            this.repaint();
         }
      } else if (this.moving != null) {
         sixtm.DiagramData.View var7 = this.moving;
         this.moving = null;
         boolean grp = this.groupMove;
         this.groupMove = false;
         this.movingAll.clear();
         if (grp && Math.hypot(this.mvDx, this.mvDy) > 3.0) {
            double gdx = this.mvDx;
            double gdy = this.mvDy;
            this.mvDx = this.mvDy = 0.0;
            List<String> keep = new ArrayList<>(this.multi);
            if (this.app.applyDia(st -> sixtm.Edits4.moveMany(st, this.dia, this.dd, keep, gdx, gdy), keep.size() + " formes déplacées sur « " + this.dia.name + " »")) {
               this.setSelection(keep);
            }
         } else if (Math.hypot(this.mvDx, this.mvDy) > 3.0) {
            double var11 = this.mvDx;
            double var5 = this.mvDy;
            this.mvDx = this.mvDy = 0.0;
            this.app
               .applyDia(
                  var6 -> sixtm.Edits.moveView(var6, this.dia, this.dd, var7, var11, var5),
                  "« " + this.app.model.label(var7.ref) + " » déplacé sur « " + this.dia.name + " »"
               );
         } else {
            this.mvDx = this.mvDy = 0.0;
            this.multi.clear();
            this.app.selView = var7.vid;
            this.app.select(var7.ref);
            this.repaint();
         }
      } else if (this.marqStart != null) {
         this.finishMarquee(var1);
      } else {
         boolean var2 = this.panStart != null && this.panStart.distance(var1.getPoint()) > 4.0;
         this.panStart = null;
         if (!var2 && SwingUtilities.isLeftMouseButton(var1)) {
            sixtm.DiagramData.View var3 = this.hitAt(var1.getPoint());
            if (this.app.editMode && var3 != null && this.resizable(var3) && !var3.isLink()) {
               this.app.selView = var3.vid;
               this.app.focusDia = true;
               if (var3.ref != null && this.app.model.byId.containsKey(var3.ref)) {
                  this.app.select(var3.ref);
               } else {
                  this.repaint();
               }
            } else if (var3 != null && var3.ref != null && this.app.model.byId.containsKey(var3.ref)) {
               this.app.focusDia = true;
               if (this.app.editMode && var3.isLink()) {
                  this.app.selView = var3.vid;
               }

               this.app.select(var3.ref);
            } else {
               this.app.selView = null;
               this.repaint();
            }
         }
      }
   }

    private void popup(MouseEvent mouseEvent) {
        DiagramData.View view = this.hitAt(mouseEvent.getPoint());
        JPopupMenu jPopupMenu = new JPopupMenu();
        boolean editable = this.app.diaEditable();
        boolean copyable = Edits4.copyable(this.dia);
        if (view != null && this.multi.size() > 1 && this.multi.contains(view.vid) && this.app.editMode) {
            int n = this.multi.size();
            JMenuItem head = new JMenuItem(n + " formes s\u00e9lectionn\u00e9es");
            head.setEnabled(false);
            jPopupMenu.add(head);
            jPopupMenu.addSeparator();
            jPopupMenu.add(this.alignMenu());
            if (copyable) {
                jPopupMenu.addSeparator();
                jPopupMenu.add(DiagramCanvas.item("Copier (Ctrl+C)", () -> EditorActions.copy(this.app, false)));
                jPopupMenu.add(DiagramCanvas.item("Couper du diagramme (Ctrl+X)", () -> EditorActions.copy(this.app, true)));
                if (editable) jPopupMenu.add(DiagramCanvas.item("Dupliquer (Ctrl+Maj+D)", () -> EditorActions.duplicate(this.app)));
            }
            jPopupMenu.add(DiagramCanvas.item("Traits \u00e0 angles droits", () -> EditorActions.routeAll(this.app)));
            jPopupMenu.addSeparator();
            jPopupMenu.add(DiagramCanvas.item("Retirer du diagramme (" + n + ")", this::removeSelection));
        } else if (view != null && view.ref != null && this.app.model.byId.containsKey(view.ref)) {
            this.multi.clear();
            this.app.select(view.ref);
            this.app.focusDia = true;
            if (this.app.editMode && view.isShape()) {
                this.app.selView = view.vid;
            }
            JMenuItem jMenuItem = new JMenuItem(this.app.model.label(view.ref));
            jMenuItem.setEnabled(false);
            jPopupMenu.add(jMenuItem);
            jPopupMenu.addSeparator();
            jPopupMenu.add(DiagramCanvas.item("Propri\u00e9t\u00e9s", () -> this.app.props(view.ref)));
            for (sixtm.Model.Dia ad : this.attachedDias(view)) jPopupMenu.add(DiagramCanvas.item("Ouvrir \u00ab " + ad.name + " \u00bb" + (this.attachedDias(view).size() == 1 ? " (double-clic)" : ""), () -> { this.app.openDiagram(ad.id, false); this.app.showDiagramTab(); }));
            AiTools.addMenu(jPopupMenu, this.app, view.ref);
            if (view.isShape() && this.app.project.isZip && this.nameable(view)) {
                jPopupMenu.add(DiagramCanvas.item("Renommer ici (double-clic \u00b7 F2)", () -> this.startInplace(view)));
            }
            if (view.isShape() && copyable && editable) {
                java.util.Map<String, Integer> groups = EditorActions.relatedGroups(this.app, view.ref);
                javax.swing.JMenu rel = new javax.swing.JMenu("Afficher les \u00e9l\u00e9ments li\u00e9s");
                int total = 0;
                for (int c : groups.values()) total += c;
                if (total == 0) {
                    JMenuItem none = new JMenuItem("Tous d\u00e9j\u00e0 affich\u00e9s");
                    none.setEnabled(false);
                    rel.add(none);
                } else {
                    rel.add(DiagramCanvas.item("Tous (" + total + ")", () -> EditorActions.showRelated(this.app, view.ref, null)));
                    if (groups.size() > 1) {
                        rel.addSeparator();
                        for (java.util.Map.Entry<String, Integer> g : groups.entrySet()) {
                            rel.add(DiagramCanvas.item(g.getKey() + " (" + g.getValue() + ")", () -> EditorActions.showRelated(this.app, view.ref, g.getKey())));
                        }
                    }
                }
                jPopupMenu.add(rel);
            }
            if (editable) {
                if (!this.app.editMode) {
                    jPopupMenu.add(DiagramCanvas.item("Modifier le diagramme", () -> this.app.setEditMode(true)));
                } else if (view.isShape()) {
                    jPopupMenu.add(DiagramCanvas.item("Liens non trac\u00e9s de cet \u00e9l\u00e9ment\u2026", () -> this.app.showMissing(view.ref)));
                    if (copyable) {
                        jPopupMenu.addSeparator();
                        jPopupMenu.add(DiagramCanvas.item("Copier (Ctrl+C)", () -> EditorActions.copy(this.app, false)));
                        jPopupMenu.add(DiagramCanvas.item("Dupliquer (Ctrl+Maj+D)", () -> EditorActions.duplicate(this.app)));
                    }
                    if (!view.cls.equals("DiagramFrame")) {
                        jPopupMenu.addSeparator();
                        jPopupMenu.add(DiagramCanvas.item("Retirer du diagramme", () -> this.app.applyDia(state -> Edits4.removeDeep(state, this.app.model, this.dia, this.dd, view), "\u00ab " + this.app.model.label(view.ref) + " \u00bb retir\u00e9 du diagramme \u00ab " + this.dia.name + " \u00bb")));
                    }
                } else if (view.isLink()) {
                    if (!view.cls.startsWith("Seq")) {
                        this.app.selView = view.vid;
                        this.repaint();
                        jPopupMenu.addSeparator();
                        jPopupMenu.add(DiagramCanvas.item("Angles droits", () -> this.linkRect(view)));
                        jPopupMenu.add(DiagramCanvas.item("Ligne droite (supprimer les coudes)", () -> this.linkStraight(view)));
                    }
                    jPopupMenu.addSeparator();
                    jPopupMenu.add(DiagramCanvas.item("Effacer ce trait du diagramme", () -> this.app.applyDia(state -> Edits.removeLink(state, this.app.model, this.dia, view), "Trait \u00ab " + this.app.model.label(view.ref) + " \u00bb effac\u00e9 du diagramme")));
                }
            } else if (view.isShape() && copyable) {
                jPopupMenu.add(DiagramCanvas.item("Copier (Ctrl+C)", () -> EditorActions.copy(this.app, false)));
            }
        } else {
            boolean layoutOk = this.app.layoutEditable();
            if (editable && this.app.editMode) {
                if (copyable && EditorActions.clip != null) {
                    jPopupMenu.add(DiagramCanvas.item("Coller ici (Ctrl+V)", () -> EditorActions.paste(this.app, false)));
                    jPopupMenu.add(DiagramCanvas.item("Coller comme nouveaux \u00e9l\u00e9ments (Ctrl+Maj+V)", () -> EditorActions.paste(this.app, true)));
                    jPopupMenu.addSeparator();
                }
                jPopupMenu.add(DiagramCanvas.item("Liens non trac\u00e9s\u2026", () -> this.app.showMissing(null)));
            } else if (editable) {
                jPopupMenu.add(DiagramCanvas.item("Modifier le diagramme", () -> this.app.setEditMode(true)));
            }
            if (layoutOk) {
                jPopupMenu.add(DiagramCanvas.item("Tout s\u00e9lectionner (Ctrl+A)", () -> EditorActions.selectAll(this.app)));
                if (Edits4.layoutable(this.dia)) {
                    jPopupMenu.add(DiagramCanvas.item("Ranger automatiquement (Ctrl+L)", () -> EditorActions.autoLayout(this.app)));
                }
                jPopupMenu.add(DiagramCanvas.item("Tous les traits \u00e0 angles droits", () -> EditorActions.routeAll(this.app)));
                javax.swing.JCheckBoxMenuItem g = new javax.swing.JCheckBoxMenuItem("Grille magn\u00e9tique (Ctrl+G)", grid);
                g.addActionListener(e -> EditorActions.toggleGrid(this.app));
                jPopupMenu.add(g);
            }
            jPopupMenu.addSeparator();
            jPopupMenu.add(DiagramCanvas.item("Ajuster la vue", this::fit));
            if (editable && this.app.editMode) {
                jPopupMenu.add(DiagramCanvas.item("Terminer la modification", () -> this.app.setEditMode(false)));
            }
            jPopupMenu.add(DiagramCanvas.item("Exporter en PNG", this.app::exportPng));
        }
        jPopupMenu.show(this, mouseEvent.getX(), mouseEvent.getY());
    }

    javax.swing.JMenu alignMenu() {
        javax.swing.JMenu m = new javax.swing.JMenu("Aligner et r\u00e9partir");
        for (String[] a : Edits4.ALIGN) {
            if (a[0].equals("top") || a[0].equals("distH") || a[0].equals("sameW") || a[0].equals("grid")) m.addSeparator();
            m.add(DiagramCanvas.item(a[1], () -> EditorActions.align(this.app, a[0])));
        }
        return m;
    }

    // ------------------------------------------------------------------ sélection multiple

    boolean selectable(DiagramData.View v) {
        if (v == null || !v.isShape() || v.w <= 0) return false;
        if (Set.of("DiagramFrame", "LifeLineLine", "Activation", "InteractionOperand", "Region", "SwimlaneHeader", "SwimlaneCell").contains(v.cls)) return false;
        return v.ref != null && this.app.model.byId.containsKey(v.ref) || "Note".equals(v.cls) || "TextArea".equals(v.cls);
    }

    void toggleMulti(DiagramData.View v) {
        if (this.multi.isEmpty() && this.app.selView != null && !this.app.selView.equals(v.vid)) {
            DiagramData.View cur = this.dd.byVid.get(this.app.selView);
            if (this.selectable(cur)) this.multi.add(cur.vid);
        }
        if (!this.multi.remove(v.vid)) this.multi.add(v.vid);
        String last = null;
        for (String x : this.multi) last = x;
        this.app.selView = last;
        this.app.focusDia = true;
        if (this.multi.size() == 1) this.multi.clear();
        if (v.ref != null && this.app.model.byId.containsKey(v.ref) && this.multi.contains(v.vid)) this.app.select(v.ref);
        else this.repaint();
        this.app.updateBars();
    }

    /** Vues sélectionnées : la sélection multiple, sinon la forme ou le trait sélectionné, sinon l'élément sélectionné s'il est sur le diagramme. */
    List<String> selection() {
        List<String> out = new ArrayList<>();
        if (this.dd == null) return out;
        if (!this.multi.isEmpty()) {
            for (String v : this.multi) if (this.dd.byVid.containsKey(v)) out.add(v);
            return out;
        }
        if (this.app.selView != null && this.dd.byVid.containsKey(this.app.selView)) {
            out.add(this.app.selView);
            return out;
        }
        if (this.app.selRef != null && this.app.focusDia) {
            DiagramData.View v = this.dd.views.get(this.app.selRef);
            if (v != null) out.add(v.vid);
        }
        return out;
    }

    void setSelection(List<String> vids) {
        this.multi.clear();
        if (this.dd == null) return;
        List<String> ok = new ArrayList<>();
        for (String v : vids) if (this.dd.byVid.containsKey(v)) ok.add(v);
        if (ok.size() > 1) this.multi.addAll(ok);
        this.app.selView = ok.isEmpty() ? null : ok.get(ok.size() - 1);
        this.app.focusDia = true;
        if (ok.size() == 1) {
            DiagramData.View v = this.dd.byVid.get(ok.get(0));
            if (v.ref != null && this.app.model.byId.containsKey(v.ref)) {
                this.app.select(v.ref);
                return;
            }
        }
        this.repaint();
        this.app.updateBars();
    }

    void clearSelection() {
        this.multi.clear();
        this.app.selView = null;
        this.repaint();
    }

    void removeSelection() {
        List<String> sel = this.selection();
        if (sel.isEmpty()) return;
        Model.Dia d = this.dia;
        int n = sel.size();
        if (this.app.applyDia(st -> Edits4.removeMany(st, this.app.model, d, sel), n + " forme(s) retir\u00e9e(s) du diagramme \u00ab " + d.name + " \u00bb")) {
            this.clearSelection();
        }
    }

    private void computeMovingAll() {
        this.movingAll.clear();
        if (this.moving == null) return;
        List<DiagramData.View> tops = this.groupMove ? Edits4.topsOf(this.dd, this.multi) : List.of(this.moving);
        for (DiagramData.View t : tops) {
            this.movingAll.add(t);
            for (DiagramData.View k : this.dd.byVid.values()) {
                if (!k.isLink() && sixtm.Edits3.under(k, t)) this.movingAll.add(k);
            }
        }
    }

    void startPan(Point p) {
        this.panStart = p;
        this.panOx = this.ox;
        this.panOy = this.oy;
    }

    private void finishMarquee(MouseEvent e) {
        Point a = this.marqStart;
        Point b = this.marqTo == null ? a : this.marqTo;
        this.marqStart = null;
        this.marqTo = null;
        if (a.distance(b) < 4.0) {
            // simple clic dans le vide : on vide la sélection
            DiagramData.View h = this.hitAt(e.getPoint());
            this.multi.clear();
            this.app.selView = null;
            if (h != null && h.ref != null && this.app.model.byId.containsKey(h.ref)) {
                this.app.focusDia = true;
                if (h.isLink()) this.app.selView = h.vid;
                this.app.select(h.ref);
            } else {
                this.repaint();
            }
            this.app.updateBars();
            return;
        }
        Point2D p1 = this.toModel(a);
        Point2D p2 = this.toModel(b);
        double x0 = Math.min(p1.getX(), p2.getX()), y0 = Math.min(p1.getY(), p2.getY());
        double x1 = Math.max(p1.getX(), p2.getX()), y1 = Math.max(p1.getY(), p2.getY());
        List<String> picked = new ArrayList<>(this.marqAdd ? this.selection() : List.of());
        for (DiagramData.View v : this.dd.shapes) {
            if (!this.selectable(v)) continue;
            if (v.x >= x0 && v.y >= y0 && v.x + v.w <= x1 && v.bottom() <= y1 && !picked.contains(v.vid)) picked.add(v.vid);
        }
        // on ne garde pas une forme et ce qu'elle contient
        List<String> tops = new ArrayList<>();
        for (DiagramData.View v : Edits4.topsOf(this.dd, picked)) tops.add(v.vid);
        this.setSelection(tops);
        if (tops.size() > 1) this.app.flash(tops.size() + " formes s\u00e9lectionn\u00e9es : glisse-les, aligne-les (clic droit) ou Suppr pour les retirer.", false);
    }

    private void paintGrid(Graphics2D g) {
        double step = GRID;
        while (step * this.scale < 7.0) step *= 5.0;
        double sx = Math.floor(this.ox / step) * step;
        double sy = Math.floor(this.oy / step) * step;
        double ex = this.ox + this.getWidth() / this.scale;
        double ey = this.oy + this.getHeight() / this.scale;
        g.setColor(new Color(0xC9, 0xD2, 0xDE));
        int count = 0;
        for (double x = sx; x <= ex && count < 40000; x += step) {
            for (double y = sy; y <= ey && count < 40000; y += step, count++) {
                int px = (int)Math.round((x - this.ox) * this.scale);
                int py = (int)Math.round((y - this.oy) * this.scale);
                g.fillRect(px, py, 1, 1);
            }
        }
    }

    private void paintSelectionExtras(Graphics2D g) {
        if (this.marqStart != null && this.marqTo != null) {
            int x = Math.min(this.marqStart.x, this.marqTo.x), y = Math.min(this.marqStart.y, this.marqTo.y);
            int w = Math.abs(this.marqStart.x - this.marqTo.x), h = Math.abs(this.marqStart.y - this.marqTo.y);
            g.setColor(new Color(45, 115, 187, 40));
            g.fillRect(x, y, w, h);
            g.setColor(SEL);
            g.setStroke(new BasicStroke(1.0F, 0, 0, 10.0F, new float[]{4.0F, 3.0F}, 0.0F));
            g.drawRect(x, y, w, h);
        }
        if (this.multi.size() > 1 && this.app.editMode) {
            double ddx = this.groupMove ? this.mvDx : 0, ddy = this.groupMove ? this.mvDy : 0;
            for (String vid : this.multi) {
                DiagramData.View v = this.dd.byVid.get(vid);
                if (v == null || !v.isShape()) continue;
                Point p1 = this.toScreen(v.x + ddx, v.y + ddy);
                Point p2 = this.toScreen(v.x + v.w + ddx, v.bottom() + ddy);
                g.setColor(SEL);
                g.setStroke(new BasicStroke(1.0F, 0, 0, 10.0F, new float[]{4.0F, 3.0F}, 0.0F));
                g.drawRect(p1.x - 2, p1.y - 2, p2.x - p1.x + 4, p2.y - p1.y + 4);
                g.setStroke(new BasicStroke(1.0F));
                for (int[] c : new int[][]{{p1.x - 2, p1.y - 2}, {p2.x + 2, p1.y - 2}, {p1.x - 2, p2.y + 2}, {p2.x + 2, p2.y + 2}}) {
                    g.setColor(SEL);
                    g.fillRect(c[0] - 3, c[1] - 3, 6, 6);
                }
            }
        }
    }

    // ------------------------------------------------------------------ renommage sur place

    boolean nameable(DiagramData.View v) {
        if (v == null || !v.isShape() || v.ref == null || v.w < 16) return false;
        Model.El e = this.app.model.byId.get(v.ref);
        if (e == null) return false;
        if (Set.of("uml:Comment", "uml:Pseudostate", "uml:FinalState", "uml:InitialNode", "uml:ActivityFinalNode", "uml:FlowFinalNode", "uml:DecisionNode", "uml:MergeNode", "uml:ForkNode", "uml:JoinNode", "uml:Diagram").contains(e.type)) return false;
        if (Set.of("DiagramFrame", "LifeLineLine", "Activation", "InteractionOperand", "Region", "SwimlaneCell", "PseudoNode", "Bar", "Decision").contains(v.cls)) return false;
        return true;
    }

    /** Champ de saisie posé sur la forme : Entrée valide, \u00c9chap annule. */
    boolean startInplace(DiagramData.View v) {
        if (!this.nameable(v) || this.app.project == null || !this.app.project.isZip) return false;
        this.cancelInplace();
        Model.El e = this.app.model.byId.get(v.ref);
        String cur = e.name;
        double w = Math.max(v.w, 110.0);
        double x = v.x + v.w / 2.0 - w / 2.0;
        double hScreen = Math.max(22.0, 15.0 * this.scale + 8.0);
        double hm = hScreen / this.scale;
        double y;
        String c = v.cls;
        if (c.equals("Actor")) y = v.bottom() - hm;
        else if (c.equals("UseCase") || v.bottom() - v.y < 60.0) y = v.y + (v.bottom() - v.y) / 2.0 - hm / 2.0;
        else y = v.y + Math.min(22.0, (v.bottom() - v.y) / 3.0);
        Point p = this.toScreen(x, y);
        JTextField f = new JTextField(cur);
        float fs = (float)Math.max(11.0, Math.min(28.0, 11.5 * this.scale));
        f.setFont(new Font("Arial", Font.BOLD, 11).deriveFont(fs));
        f.setHorizontalAlignment(JTextField.CENTER);
        f.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(SEL, 2), javax.swing.BorderFactory.createEmptyBorder(0, 4, 0, 4)));
        f.setBounds(p.x, p.y, (int)Math.round(w * this.scale), (int)Math.round(hScreen));
        f.addKeyListener(new java.awt.event.KeyAdapter() {
            @Override
            public void keyPressed(java.awt.event.KeyEvent ev) {
                if (ev.getKeyCode() == java.awt.event.KeyEvent.VK_ESCAPE) {
                    ev.consume();
                    DiagramCanvas.this.cancelInplace();
                } else if (ev.getKeyCode() == java.awt.event.KeyEvent.VK_ENTER) {
                    ev.consume();
                    DiagramCanvas.this.commitInplace();
                }
            }
        });
        f.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusLost(java.awt.event.FocusEvent ev) {
                if (DiagramCanvas.this.inplace == f) DiagramCanvas.this.commitInplace();
            }
        });
        this.inplace = f;
        this.inplaceRef = v.ref;
        this.add(f);
        this.revalidate();
        this.repaint();
        SwingUtilities.invokeLater(() -> {
            f.requestFocusInWindow();
            f.selectAll();
        });
        return true;
    }

    void cancelInplace() {
        JTextField f = this.inplace;
        if (f == null) return;
        this.inplace = null;
        this.inplaceRef = null;
        this.remove(f);
        this.repaint();
        this.requestFocusInWindow();
    }

    void commitInplace() {
        JTextField f = this.inplace;
        if (f == null) return;
        String ref = this.inplaceRef;
        String nv = f.getText().trim();
        this.cancelInplace();
        Model.El e = ref == null ? null : this.app.model.byId.get(ref);
        if (e == null || nv.isEmpty() || nv.equals(e.name)) return;
        String old = this.app.model.label(ref);
        this.app.apply(t -> Edits.rename(t, ref, nv), "\u00ab " + old + " \u00bb renomm\u00e9 en \u00ab " + nv + " \u00bb");
    }

    boolean renameSelected() {
        if (this.dd == null) return false;
        List<String> sel = this.selection();
        if (sel.size() != 1) return false;
        DiagramData.View v = this.dd.byVid.get(sel.get(0));
        return this.startInplace(v);
    }

    static JMenuItem item(String string, Runnable runnable) {
        JMenuItem jMenuItem = new JMenuItem(string);
        jMenuItem.addActionListener(actionEvent -> runnable.run());
        return jMenuItem;
    }

    private String askText(String string, String string2, boolean bl) {
        if (bl) {
            JTextArea jTextArea = new JTextArea(5, 34);
            jTextArea.setLineWrap(true);
            jTextArea.setWrapStyleWord(true);
            JPanel jPanel = new JPanel(new BorderLayout(4, 6));
            jPanel.add((Component)new JLabel(string2), "North");
            jPanel.add(new JScrollPane(jTextArea));
            if (JOptionPane.showConfirmDialog(this, jPanel, string, 2, -1) == 0) return jTextArea.getText().trim();
            return null;
        }
        String string3 = JOptionPane.showInputDialog(this, string2, string, -1);
        if (string3 == null) {
            return null;
        }
        String string4 = string3.trim();
        return string4;
    }

    private void done(UnaryOperator<Project.State> unaryOperator, String string) {
        this.app.applyDia(unaryOperator, string);
        this.app.setTool(null);
    }

   private void toolClick(sixtm.DiagramData.View var1, MouseEvent var2) {
      sixtm.App.Tool var3 = this.app.tool;
      Point2D var4 = this.toModel(var2.getPoint());
      double var5 = var4.getX();
      double var7 = var4.getY();
      sixtm.Model var9 = this.app.model;
      sixtm.DiagramData var10 = this.dd;
      sixtm.Model.Dia var11 = this.dia;
      String var12 = var3.id;
      if (this.archTool(var3, var5, var7)) {
         return;
      }
      if (Set.of("Initial", "Final", "Choice").contains(var12)) {
         this.done(var8 -> sixtm.Edits2.createStmNode(var8, var9, var11, var10, var12, "", var5, var7), var3.label + " ajouté sur « " + var11.name + " »");
      } else if (var12.equals("Comment") || var12.equals("Note")) {
         String var25 = this.askText(
            var3.label, var12.equals("Comment") ? "Texte du commentaire (élément du modèle)" : "Texte de la note (dessin seulement)", true
         );
         if (var25 != null && !var25.isEmpty()) {
            this.done(
               var8 -> var12.equals("Comment")
                     ? sixtm.Edits2.createComment(var8, var9, var11, var25, var5, var7)
                     : sixtm.Edits2.createNote(var8, var9, var11, var25, var5, var7),
               var3.label + " ajouté(e) sur « " + var11.name + " »"
            );
         } else {
            this.app.setTool(null);
         }
      } else if (var12.equals("State")) {
         String var24 = this.askText("État", "Nom de l'état" + (sixtm.Edits2.deepest(var10, var5, var7, Set.of("State")) != null ? " (sous-état)" : ""), false);
         if (var24 != null && !var24.isEmpty()) {
            this.done(
               var8 -> sixtm.Edits2.createStmNode(var8, var9, var11, var10, "State", var24, var5, var7),
               "État « " + var24 + " » créé sur « " + var11.name + " »"
            );
         } else {
            this.app.setTool(null);
         }
      } else if (var12.equals("Lifeline")) {
         ArrayList<sixtm.Model.El> var23 = new ArrayList();

         for (sixtm.Model.El var30 : var9.byId.values()) {
            if ((var30.type.equals("uml:Class") && !var9.reqById.containsKey(var30.id) || var30.type.equals("uml:Actor")) && !var30.name.isEmpty()) {
               var23.add(var30);
            }
         }

         var23.sort(Comparator.comparing(var0 -> var0.name.toLowerCase()));
         Vector var29 = new Vector();
         var29.add("➕ Nouveau bloc…");

         for (sixtm.Model.El var33 : (Iterable<sixtm.Model.El>)(Iterable)(var23)) {
            var29.add(var33.name + (var33.type.equals("uml:Actor") ? "  (acteur)" : ""));
         }

         JComboBox var32 = new JComboBox(var29);
         var32.setSelectedIndex(var23.isEmpty() ? 0 : 1);
         if (JOptionPane.showConfirmDialog(this, new Object[]{"Ce que représente la ligne de vie :", var32}, "Ligne de vie", 2, -1) != 0) {
            this.app.setTool(null);
         } else {
            String var35 = null;
            String var34;
            if (var32.getSelectedIndex() == 0) {
               var35 = this.askText("Nouveau bloc", "Nom du bloc", false);
               if (var35 == null || var35.isEmpty()) {
                  this.app.setTool(null);
                  return;
               }

               var34 = null;
            } else {
               var34 = ((sixtm.Model.El)var23.get(var32.getSelectedIndex() - 1)).id;
            }

            String var36 = var35;
            this.done(var7x -> sixtm.Edits2.createLifeline(var7x, var9, var11, var10, var34, var36, var5), "Ligne de vie ajoutée sur « " + var11.name + " »");
         }
      } else if (var3.node) {
         String var22 = var12.equals("Req")
            ? "Id - Nom (ex. EF22 - Signaler une batterie faible)"
            : "Nom "
               + (
                  var12.equals("Actor")
                     ? "de l'acteur"
                     : (var12.equals("UseCase") ? "du cas d'utilisation" : (var12.equals("Package") ? "du paquetage" : "du bloc"))
               );
         String var27 = this.askText(var3.label, var22, false);
         if (var27 == null) {
            this.app.setTool(null);
         } else if (var27.isEmpty()) {
            this.app.flash("Création annulée : il faut un nom.", true);
         } else {
            if (var12.equals("Req")) {
               this.done(
                  var8 -> sixtm.Edits.createNode(var8, var9, var11, var12, var27, var5, var7),
                  var3.label + " « " + var27 + " » créé sur « " + var11.name + " »"
               );
            } else {
               this.done(
                  var9x -> sixtm.Edits2.createInContainer(var9x, var9, var11, var10, var12, var27, var5, var7),
                  var3.label + " « " + var27 + " » créé sur « " + var11.name + " »"
               );
            }
         }
      } else if (Set.of("asynchSignal", "synchCall", "reply").contains(var12)) {
         sixtm.DiagramData.View var21 = sixtm.Edits2.lineAt(var10, var5, var7);
         if (var21 == null) {
            this.app.flash("Clique sur une ligne de vie (le trait pointillé).", true);
         } else if (this.edgeSrc == null) {
            this.edgeSrc = var21;
            this.msgY = var7;
            this.app.flash("Départ : « " + var9.label(var21.ref) + " ». Clique sur la ligne de vie d'arrivée (la même pour un message à soi-même).", false);
            this.repaint();
         } else {
            sixtm.DiagramData.View var26 = this.edgeSrc;
            this.edgeSrc = null;
            double var15 = this.msgY;
            String var17 = this.askText(var3.label, "Texte du message", false);
            if (var17 == null) {
               this.app.setTool(null);
               this.repaint();
            } else {
               this.done(
                  var9x -> sixtm.Edits2.createMessage(var9x, var9, var11, var10, var26, var21, var15, var17.isEmpty() ? "message" : var17, var12),
                  var3.label + " « " + var17 + " » ajouté sur « " + var11.name + " »"
               );
            }
         }
      } else {
         boolean var13 = var12.equals("Anchor") && var1 != null && (var1.cls.equals("Note") || var1.cls.equals("Comment"));
         if (var1 != null && var1.isShape() && (var13 || var1.ref != null && var9.byId.containsKey(var1.ref))) {
            if (this.edgeSrc == null) {
               this.edgeSrc = var1;
               this.app
                  .flash(
                     "Source : « "
                        + (var1.ref != null && var9.byId.containsKey(var1.ref) ? var9.label(var1.ref) : var1.cls)
                        + " ». Clique maintenant sur la cible.",
                     false
                  );
               this.repaint();
            } else {
               sixtm.DiagramData.View var14 = this.edgeSrc;
               this.edgeSrc = null;
               if (var14.vid.equals(var1.vid) && !var12.equals("Transition")) {
                  this.app.flash("Choisis une cible différente de la source.", true);
                  this.repaint();
               } else if (!var12.equals("Include") && !var12.equals("Extend")
                  || var9.byId.get(var14.ref).st().equals("UseCase") && var9.byId.get(var1.ref).st().equals("UseCase")) {
                  String var16 = (var14.ref != null && var9.byId.containsKey(var14.ref) ? var9.label(var14.ref) : var14.cls)
                     + " → "
                     + (var1.ref != null && var9.byId.containsKey(var1.ref) ? var9.label(var1.ref) : var1.cls);
                  switch (var12) {
                     case "Connector": {
                        String varF = this.askText("Connecteur", "Flux échangé (facultatif)", false);
                        if (varF == null) {
                           this.app.setTool(null);
                           this.repaint();
                           return;
                        }
                        this.done(st -> sixtm.Edits3.createConnector(st, var9, var11, var14, var1, varF), "Connecteur " + var16);
                        break;
                     }
                     case "ControlFlow":
                     case "ObjectFlow": {
                        boolean varO = var12.equals("ObjectFlow");
                        String varG = varO
                           ? this.askText("Flux d'objets", "Objet ou donnée transmis (ex. Position mesurée)", false)
                           : (var14.cls.equals("Decision") ? this.askText("Flux de contrôle", "Garde (ex. Obstacle détecté, else) — facultatif", false) : "");
                        if (varG == null) {
                           this.app.setTool(null);
                           this.repaint();
                           return;
                        }
                        this.done(st -> sixtm.Edits3.createFlow(st, var9, var11, var10, var14, var1, varO, varG), (varO ? "Flux d'objets " : "Flux de contrôle ") + var16);
                        break;
                     }
                     case "Transition":
                        String var38 = this.askText("Transition", "Évènement [garde] / effet   (tout est facultatif)", false);
                        if (var38 == null) {
                           this.app.setTool(null);
                           this.repaint();
                           return;
                        }

                        this.done(var5x -> sixtm.Edits2.createTransition(var5x, var9, var11, var14, var1, var38), "Transition " + var16);
                        break;
                     case "Anchor":
                        this.done(var4x -> sixtm.Edits2.createAnchor(var4x, var9, var11, var14, var1), "Ancre " + var16);
                        break;
                     case "Generalization":
                        this.done(var4x -> sixtm.Edits2.createGeneralization(var4x, var9, var11, var14, var1), "Généralisation " + var16);
                        break;
                     case "Composition":
                        String var37 = this.askText("Composition", "Nom du rôle de la partie (facultatif)", false);
                        if (var37 == null) {
                           this.app.setTool(null);
                           this.repaint();
                           return;
                        }

                        this.done(var5x -> sixtm.Edits2.createComposition(var5x, var9, var11, var14, var1, var37), "Composition " + var16);
                        break;
                     default:
                        String var19 = "";
                        if (var12.equals("assoc") || var12.equals("dassoc")) {
                           String var20 = this.askText(var3.label, "Nom de l'association (facultatif)", false);
                           if (var20 == null) {
                              this.app.setTool(null);
                              this.repaint();
                              return;
                           }

                           var19 = var20;
                        }

                        String var39 = var19;
                        this.done(
                           var6 -> sixtm.Edits.createEdge(var6, var9, var11, var12, var14, var1, var39),
                           var3.label + " : " + var16 + (var39.isEmpty() ? "" : " (" + var39 + ")")
                        );
                  }
               } else {
                  this.app.flash("«" + var12.toLowerCase() + "» relie deux cas d'utilisation.", true);
                  this.repaint();
               }
            }
         } else {
            this.app.flash("Clique sur une forme du diagramme.", true);
         }
      }
   }

    /** Outils de création des IBD et des diagrammes d'activité. */
    boolean archTool(sixtm.App.Tool t, double x, double y) {
        sixtm.Model m = this.app.model;
        sixtm.DiagramData dd = this.dd;
        sixtm.Model.Dia d = this.dia;
        String id = t.id;
        switch (id) {
            case "Part": {
                List<String[]> bl = sixtm.Edits3.blocks(m);
                Vector<String> items = new Vector<>();
                items.add("➕ Nouveau bloc…");
                for (String[] b : bl) items.add(b[1]);
                JComboBox<String> combo = new JComboBox<>(items);
                JTextField name = new JTextField();
                if (JOptionPane.showConfirmDialog(this, new Object[]{"Type de la part (bloc) :", combo, "Nom de la part (facultatif) :", name}, "Part", 2, -1) != 0) {
                    this.app.setTool(null);
                    return true;
                }
                String typeId = null, newType = null;
                if (combo.getSelectedIndex() == 0) {
                    newType = this.askText("Nouveau bloc", "Nom du bloc", false);
                    if (newType == null || newType.isEmpty()) {
                        this.app.setTool(null);
                        return true;
                    }
                } else typeId = bl.get(combo.getSelectedIndex() - 1)[0];
                String fT = typeId, fN = newType, nm = name.getText();
                this.done(st -> sixtm.Edits3.createPart(st, m, d, nm, fT, fN, x, y), "Part ajoutée sur « " + d.name + " »");
                return true;
            }
            case "Port": {
                if (sixtm.Edits2.deepest(dd, x, y, Set.of("Part")) == null) {
                    this.app.flash("Clique sur le bord d'une part pour y poser le port.", true);
                    return true;
                }
                String n = this.askText("Port", "Nom du port (ex. p_energie)", false);
                if (n == null || n.isEmpty()) {
                    this.app.setTool(null);
                    return true;
                }
                this.done(st -> sixtm.Edits3.createPort(st, m, d, dd, n, x, y), "Port « " + n + " » ajouté");
                return true;
            }
            case "aAction": {
                String n = this.askText("Action", "Nom de l'action (verbe à l'infinitif)", false);
                if (n == null || n.isEmpty()) {
                    this.app.setTool(null);
                    return true;
                }
                this.done(st -> sixtm.Edits3.createActNode(st, m, d, dd, "Action", n, x, y), "Action « " + n + " » ajoutée");
                return true;
            }
            case "aInitial": case "aFinal": case "aFlowFinal": case "aDecision": case "aMerge": case "aFork": case "aJoin": {
                String k = switch (id) {
                    case "aInitial" -> "Initial";
                    case "aFinal" -> "ActFinal";
                    case "aFlowFinal" -> "FlowFinal";
                    case "aMerge" -> "Merge";
                    case "aFork" -> "Fork";
                    case "aJoin" -> "Join";
                    default -> "Decision";
                };
                this.done(st -> sixtm.Edits3.createActNode(st, m, d, dd, k, "", x, y), t.label + " ajouté(e)");
                return true;
            }
            case "aLane": {
                List<String[]> bl = sixtm.Edits3.blocks(m);
                if (bl.isEmpty()) {
                    this.app.flash("Crée d'abord des blocs (sous-systèmes) : un couloir représente un bloc.", true);
                    return true;
                }
                Vector<String> items = new Vector<>();
                for (String[] b : bl) items.add(b[1]);
                JComboBox<String> combo = new JComboBox<>(items);
                if (JOptionPane.showConfirmDialog(this, new Object[]{"Bloc responsable du couloir :", combo}, "Couloir", 2, -1) != 0) {
                    this.app.setTool(null);
                    return true;
                }
                String b = bl.get(combo.getSelectedIndex())[0];
                this.done(st -> sixtm.Edits3.createLane(st, m, d, dd, b, x, y), "Couloir « " + combo.getSelectedItem() + " » ajouté");
                return true;
            }
            default:
                return false;
        }
    }

    void cancelEdge() {
        this.edgeSrc = null;
        this.rubberTo = null;
        this.edgeDrag = false;
        this.repaint();
    }

    @Override
   protected void paintComponent(Graphics g) {
      if (!darkDia || this.exporting) {
         this.paintReal(g);
         return;
      }
      // diagrammes en sombre : on dessine normalement puis on inverse la luminosité (teintes gardées)
      AffineTransform t = ((Graphics2D)g).getTransform();
      double sx = t.getScaleX(), sy = t.getScaleY();
      int w = Math.max(1, (int)Math.ceil(this.getWidth() * sx)), h = Math.max(1, (int)Math.ceil(this.getHeight() * sy));
      if (this.darkBuf == null || this.darkBuf.getWidth() != w || this.darkBuf.getHeight() != h) {
         this.darkBuf = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_RGB);
      }
      Graphics2D bg = this.darkBuf.createGraphics();
      bg.scale(sx, sy);
      this.paintReal(bg);
      bg.dispose();
      darken(((java.awt.image.DataBufferInt)this.darkBuf.getRaster().getDataBuffer()).getData());
      Graphics2D o = (Graphics2D)g.create();
      o.scale(1.0 / sx, 1.0 / sy);
      o.drawImage(this.darkBuf, 0, 0, null);
      o.dispose();
   }

   /** Inversion « intelligente » : le blanc devient gris très foncé, le noir devient clair, les couleurs gardent leur teinte. */
   static void darken(int[] px) {
      for (int i = 0; i < px.length; i++) {
         int p = px[i];
         int r = 255 - (p >> 16 & 255), gg = 255 - (p >> 8 & 255), b = 255 - (p & 255);
         int nr = (-588 * r + 1464 * gg + 147 * b) >> 10;
         int ng = (436 * r + 440 * gg + 147 * b) >> 10;
         int nb = (436 * r + 1464 * gg - 877 * b) >> 10;
         nr = nr < 0 ? 0 : nr > 255 ? 255 : nr;
         ng = ng < 0 ? 0 : ng > 255 ? 255 : ng;
         nb = nb < 0 ? 0 : nb > 255 ? 255 : nb;
         nr = 30 + nr * 220 / 255;
         ng = 30 + ng * 220 / 255;
         nb = 33 + nb * 220 / 255;
         px[i] = nr << 16 | ng << 8 | nb;
      }
   }

   void paintReal(Graphics var1) {
      Graphics2D var2 = (Graphics2D)var1.create();
      var2.setColor(Color.WHITE);
      var2.fillRect(0, 0, this.getWidth(), this.getHeight());
      if (this.dd == null) {
         var2.setColor(Color.GRAY);
         var2.setFont(F_TXT.deriveFont(14.0F));
         var2.drawString(this.dia == null ? "Aucun diagramme" : "Ce diagramme ne peut pas être affiché.", 20, 30);
         var2.dispose();
      } else {
         hints(var2);
         if (grid && this.app.editMode && !this.exporting) {
            this.paintGrid(var2);
         }
         AffineTransform var3 = var2.getTransform();
         var2.scale(this.scale, this.scale);
         var2.translate(-this.ox, -this.oy);
         this.paintDiagram(var2);
         var2.setTransform(var3);
         if (this.edgeSrc != null && this.rubberTo != null && this.app.tool != null && !this.exporting) {
            Point var4 = this.edgeSrc.cls.equals("LifeLineLine")
               ? this.toScreen(this.edgeSrc.x, this.msgY)
               : this.toScreen(this.edgeSrc.x + this.edgeSrc.w / 2.0, this.edgeSrc.y + Math.max(this.edgeSrc.h, this.edgeSrc.drawnH) / 2.0);
            var2.setColor(HL);
            var2.setStroke(new BasicStroke(1.6F, 1, 1, 10.0F, new float[]{6.0F, 4.0F}, 0.0F));
            var2.drawLine(var4.x, var4.y, this.rubberTo.x, this.rubberTo.y);
            var2.fillOval(this.rubberTo.x - 3, this.rubberTo.y - 3, 6, 6);
         }

         sixtm.DiagramData.View var12 = this.linkEdit != null ? this.linkEdit : this.selLink();
         if (var12 != null && !this.exporting) {
            var2.setStroke(new BasicStroke(1.0F));

            for (int var5 = 0; var5 + 1 < var12.pts.length; var5++) {
               Point var6 = this.toScreen((var12.pts[var5][0] + var12.pts[var5 + 1][0]) / 2.0, (var12.pts[var5][1] + var12.pts[var5 + 1][1]) / 2.0);
               var2.setColor(Color.WHITE);
               var2.fillOval(var6.x - 4, var6.y - 4, 8, 8);
               var2.setColor(SEL);
               var2.drawOval(var6.x - 4, var6.y - 4, 8, 8);
            }

            for (int var13 = 0; var13 < var12.pts.length; var13++) {
               Point var15 = this.toScreen(var12.pts[var13][0], var12.pts[var13][1]);
               boolean var7 = var13 == 0 || var13 == var12.pts.length - 1;
               var2.setColor(var7 ? SEL : Color.WHITE);
               var2.fillRect(var15.x - 4, var15.y - 4, 8, 8);
               var2.setColor(SEL);
               var2.drawRect(var15.x - 4, var15.y - 4, 8, 8);
            }
         }

         if (this.app.editMode && !this.exporting) {
            sixtm.DiagramData.View var14 = this.sizing != null ? this.sizing : this.selShape();
            if (var14 != null) {
               double[] var16 = this.sizeBox != null ? this.sizeBox : new double[]{var14.x, var14.y, var14.w, Math.max(var14.h, var14.drawnH)};
               Point var17 = this.toScreen(var16[0], var16[1]);
               Point var8 = this.toScreen(var16[0] + var16[2], var16[1] + var16[3]);
               var2.setColor(SEL);
               var2.setStroke(new BasicStroke(1.0F, 0, 0, 10.0F, new float[]{4.0F, 3.0F}, 0.0F));
               var2.drawRect(var17.x, var17.y, var8.x - var17.x, var8.y - var17.y);
               var2.setStroke(new BasicStroke(1.0F));

               for (int var9 = 0; var9 < 8; var9++) {
                  double[] var10 = this.handlePt(var16, var9);
                  Point var11 = this.toScreen(var10[0], var10[1]);
                  var2.setColor(Color.WHITE);
                  var2.fillRect(var11.x - 4, var11.y - 4, 8, 8);
                  var2.setColor(SEL);
                  var2.drawRect(var11.x - 4, var11.y - 4, 8, 8);
               }
            }
         }

         if (!this.exporting) {
            this.paintSelectionExtras(var2);
         }
         var2.setFont(new Font("Monospaced", 0, 11));
         var2.setColor(sixtm.Util.hex("#6b7a90"));
         var2.drawString(this.dia.kind, 10, this.getHeight() - 8);
         if (this.app.editMode) {
            var2.setColor(SEL);
            var2.setStroke(new BasicStroke(2.0F, 0, 0, 10.0F, new float[]{6.0F, 4.0F}, 0.0F));
            var2.drawRect(1, 1, this.getWidth() - 3, this.getHeight() - 3);
         }

         var2.dispose();
      }
   }

    static void hints(Graphics2D graphics2D) {
        graphics2D.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics2D.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        graphics2D.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        graphics2D.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }

    void paintDiagram(Graphics2D graphics2D) {
        this.hits.clear();
        this.noteHits.clear();
        for (DiagramData.View view : this.dd.shapes) {
            AffineTransform affineTransform = graphics2D.getTransform();
            if (this.moving != null && !this.exporting && this.movingAll.contains(view)) {
                graphics2D.translate(this.mvDx, this.mvDy);
            }
            this.drawShape(graphics2D, view);
            graphics2D.setTransform(affineTransform);
        }
        for (DiagramData.View view : this.dd.links) {
            this.drawLink(graphics2D, view);
        }
        graphics2D.setColor(Color.BLACK);
        Iterator<DiagramData.View> iterator = this.dd.texts.iterator();
        while (iterator.hasNext()) {
            DiagramData.View view;
            view = iterator.next();
            AffineTransform tx0 = graphics2D.getTransform();
            if ((this.moving != null || this.textMoving != null) && !this.exporting && this.movingAll.contains(view)) {
                graphics2D.translate(this.mvDx, this.mvDy);
            }
            if (this.textMoving == view && !this.exporting) {
                java.awt.geom.Rectangle2D tb = this.textBounds(view);
                Stroke os = graphics2D.getStroke();
                graphics2D.setColor(SEL);
                graphics2D.setStroke(new BasicStroke(1.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1f, new float[]{3f, 3f}, 0f));
                graphics2D.draw(tb);
                graphics2D.setStroke(os);
                graphics2D.setColor(Color.BLACK);
            }
            this.drawText(graphics2D, view);
            graphics2D.setTransform(tx0);
        }
    }

    Color strokeFor(DiagramData.View view, Color color) {
        if (color != null && view.pen != null && view.isLink() && !isDefaultPen(view.pen)) {
            color = view.pen;
        }
        if (this.exporting) {
            return color;
        }
        if (this.edgeSrc == view) {
            return HL;
        }
        if (this.app.editMode && view.vid != null && (view.vid.equals(this.app.selView) || this.multi.contains(view.vid))) {
            return SEL;
        }
        if (view.ref == null) return color;
        if (!view.ref.equals(this.app.selRef)) return color;
        return HL;
    }

    /** Couleur de trait Cameo « par défaut » : on garde alors celle du style choisi. */
    static boolean isDefaultPen(Color c) {
        return c.getRed() == c.getGreen() && c.getGreen() == c.getBlue();
    }

    float widthFor(DiagramData.View view) {
        Color color = this.strokeFor(view, null);
        if (color == null) {
            return 1.0f;
        }
        if (color != SEL) return 2.2f;
        return 2.4f;
    }

    void outline(Graphics2D graphics2D, Shape shape, DiagramData.View view, Color color) {
        Color color2 = this.strokeFor(view, color);
        graphics2D.setColor(color2);
        graphics2D.setStroke(new BasicStroke(color2 == color ? 1.0f : this.widthFor(view)));
        graphics2D.draw(shape);
    }

    void fillGrad(Graphics2D graphics2D, Shape shape, Color color, Color color2, boolean bl) {
        Rectangle2D rectangle2D = shape.getBounds2D();
        if (bl) {
            graphics2D.setColor(SHADOW);
            graphics2D.fill(AffineTransform.getTranslateInstance(3.0, 3.0).createTransformedShape(shape));
        }
        graphics2D.setPaint(new GradientPaint((float)rectangle2D.getX(), (float)rectangle2D.getY(), color, (float)rectangle2D.getMaxX(), (float)rectangle2D.getMaxY(), color2));
        graphics2D.fill(shape);
    }

    void hit(DiagramData.View view, Shape shape) {
        if (view.ref == null) return;
        if (!this.app.model.byId.containsKey(view.ref)) return;
        this.hits.add(new Object[]{view, shape});
    }

    static void textC(Graphics2D graphics2D, String string, double d, double d2, Font font) {
        graphics2D.setFont(font);
        FontMetrics fontMetrics = graphics2D.getFontMetrics();
        graphics2D.drawString(string, (float)(d - (double)fontMetrics.stringWidth(string) / 2.0), (float)d2);
    }

    static void textL(Graphics2D graphics2D, String string, double d, double d2, Font font) {
        graphics2D.setFont(font);
        graphics2D.drawString(string, (float)d, (float)d2);
    }

    static List<String> wrap(Graphics2D graphics2D, String string, double d, Font font) {
        graphics2D.setFont(font);
        return Util.wrap(string, d, graphics2D.getFontMetrics());
    }

    static String styleName() {
        if (capella) {
            return "CAP";
        }
        if (!rhapsody) return "CAM";
        return "RHA";
    }

    static void capIcon(Graphics2D graphics2D, double d, double d2, boolean bl) {
        graphics2D.setStroke(new BasicStroke(0.9f));
        if (bl) {
            graphics2D.setColor(C_BORDER);
            graphics2D.draw(new Ellipse2D.Double(d + 3.0, d2, 5.0, 5.0));
            Path2D.Double double_ = new Path2D.Double();
            ((Path2D)double_).moveTo(d + 5.5, d2 + 5.0);
            ((Path2D)double_).lineTo(d + 5.5, d2 + 10.0);
            ((Path2D)double_).moveTo(d + 1.0, d2 + 7.0);
            ((Path2D)double_).lineTo(d + 10.0, d2 + 7.0);
            ((Path2D)double_).moveTo(d + 5.5, d2 + 10.0);
            ((Path2D)double_).lineTo(d + 2.0, d2 + 14.0);
            ((Path2D)double_).moveTo(d + 5.5, d2 + 10.0);
            ((Path2D)double_).lineTo(d + 9.0, d2 + 14.0);
            graphics2D.draw(double_);
        } else {
            graphics2D.setColor(Color.WHITE);
            graphics2D.fill(new Rectangle2D.Double(d + 2.0, d2, 10.0, 11.0));
            graphics2D.setColor(C_BORDER);
            graphics2D.draw(new Rectangle2D.Double(d + 2.0, d2, 10.0, 11.0));
            graphics2D.setColor(C_COMP);
            graphics2D.fill(new Rectangle2D.Double(d, d2 + 2.0, 4.0, 2.5));
            graphics2D.fill(new Rectangle2D.Double(d, d2 + 6.5, 4.0, 2.5));
            graphics2D.setColor(C_BORDER);
            graphics2D.draw(new Rectangle2D.Double(d, d2 + 2.0, 4.0, 2.5));
            graphics2D.draw(new Rectangle2D.Double(d, d2 + 6.5, 4.0, 2.5));
        }
        graphics2D.setStroke(new BasicStroke(1.0f));
    }

    private void capBox(Graphics2D graphics2D, DiagramData.View view, Shape shape, Color color, Color color2, Color color3) {
        this.vgrad(graphics2D, shape, color, color2);
        Color color4 = this.strokeFor(view, color3);
        graphics2D.setColor(color4);
        graphics2D.setStroke(new BasicStroke(color4 == color3 ? 1.0f : this.widthFor(view)));
        graphics2D.draw(shape);
    }

   private boolean drawCap(
      Graphics2D var1,
      sixtm.DiagramData.View var2,
      sixtm.Model var3,
      double var4,
      double var6,
      double var8,
      double var10,
      double var12,
      String var14,
      List<String> var15
   ) {
      String var16 = var2.cls;
      switch (var16) {
         case "DiagramFrame":
            var1.setColor(sixtm.Util.hex("#6b6b6b"));
            textL(var1, this.dia.name, var4 + 4.0, var6 + 14.0, C_FB);
            return true;
         case "Class":
         case "Block":
            boolean var38 = var3.reqById.containsKey(var2.ref);
            boolean var41 = false;
            boolean var46 = false;

            for (String var54 : var15) {
               String var60 = sixtm.ReportGen.norm(var54);
               if (var60.contains("externe") || var60.contains("external")) {
                  var41 = true;
               } else if (var60.startsWith("systeme") || var60.equals("system")) {
                  var46 = true;
               }
            }

            if (var38) {
               sixtm.Model.Req var50 = var3.reqById.get(var2.ref);
               List var56 = wrap(var1, (var50.rid.isEmpty() ? "" : var50.rid + " - ") + (var50.name.isEmpty() ? var14 : var50.name), var8 - 10.0, C_FB);
               List var62 = wrap(var1, var50.text, var8 - 10.0, C_FS);
               double var64 = Math.max(var10, (double)(12 + var56.size() * 14 + 6 + var62.size() * 12 + 6));
               var2.drawnH = var64;
               java.awt.geom.Rectangle2D.Double var67 = new java.awt.geom.Rectangle2D.Double(var4, var6, var8, var64);
               this.capBox(var1, var2, var67, sixtm.Util.hex("#fbf8f3"), C_CLASS, C_CLASS_B);
               var1.setColor(Color.BLACK);
               double var69 = var6 + 15.0;

               for (String var30 : (Iterable<String>)(Iterable)(var56)) {
                  textL(var1, var30, var4 + 6.0, var69, C_FB);
                  var69 += 14.0;
               }

               var1.setColor(C_CLASS_B);
               var1.draw(new java.awt.geom.Line2D.Double(var4, var69 - 8.0, var4 + var8, var69 - 8.0));
               var69 += 6.0;
               var1.setColor(Color.BLACK);

               for (String var72 : (Iterable<String>)(Iterable)(var62)) {
                  textL(var1, var72, var4 + 6.0, var69, C_FS);
                  var69 += 12.0;
               }

               this.hit(var2, var67);
               return true;
            } else {
               java.awt.geom.Rectangle2D.Double var49 = new java.awt.geom.Rectangle2D.Double(var4, var6, var8, var10);
               var2.drawnH = var10;
               if (var41) {
                  this.capBox(var1, var2, var49, C_ACT_MIN, C_ACT, C_BORDER);
               } else {
                  this.capBox(var1, var2, var49, C_COMP_MIN, C_COMP, C_BORDER);
               }

               capIcon(var1, var4 + 5.0, var6 + 5.0, var41);
               var1.setColor(Color.BLACK);
               List var55 = wrap(var1, var14, var8 - 30.0, C_FB);
               double var61 = var6 + 15.0;

               for (String var66 : (Iterable<String>)(Iterable)(var55)) {
                  textC(var1, var66, var12 + 6.0, var61, C_FB);
                  var61 += 14.0;
               }

               this.hit(var2, var49);
               return true;
            }
         case "Actor":
            double var37 = Math.min(var10, 50.0);
            double var45 = var6 + (var10 - var37) / 2.0;
            java.awt.geom.Rectangle2D.Double var53 = new java.awt.geom.Rectangle2D.Double(var4 - 10.0, var45, var8 + 20.0, var37);
            this.capBox(var1, var2, var53, C_ACT_MIN, C_ACT, C_BORDER);
            capIcon(var1, var4 - 5.0, var45 + 5.0, true);
            var1.setColor(Color.BLACK);
            List var59 = wrap(var1, var14, var8 + 4.0, C_FB);
            double var63 = var45 + var37 / 2.0 - (double)((var59.size() - 1) * 7) + 4.0;

            for (String var68 : (Iterable<String>)(Iterable)(var59)) {
               textC(var1, var68, var12 + 6.0, var63, C_FB);
               var63 += 14.0;
            }

            this.hit(var2, var53);
            return true;
         case "UseCase":
            java.awt.geom.Ellipse2D.Double var36 = new java.awt.geom.Ellipse2D.Double(var4, var6, var8, var10);
            this.capBox(var1, var2, var36, C_CAPA_MIN, C_CAPA, C_CAPA_B);
            var1.setColor(Color.BLACK);
            List var40 = wrap(var1, var14, var8 * 0.78, C_F);
            double var44 = var6 + var10 / 2.0 - (double)(var40.size() - 1) * 6.5 + 4.0;

            for (String var58 : (Iterable<String>)(Iterable)(var40)) {
               textC(var1, var58, var12, var44, C_F);
               var44 += 13.0;
            }

            this.hit(var2, var36);
            return true;
         case "Package":
         case "Model":
            java.awt.geom.Rectangle2D.Double var35 = new java.awt.geom.Rectangle2D.Double(var4, var6, var8, var10);
            this.capBox(var1, var2, var35, sixtm.Util.hex("#eef7ff"), C_COMP_MIN, C_BORDER);
            capIcon(var1, var4 + 6.0, var6 + 6.0, false);
            var1.setColor(Color.BLACK);
            textL(var1, var14, var4 + 24.0, var6 + 16.0, C_FB);
            this.hit(var2, new java.awt.geom.Rectangle2D.Double(var4, var6, var8, 22.0));
            return true;
         case "State":
            java.awt.geom.RoundRectangle2D.Double var34 = new java.awt.geom.RoundRectangle2D.Double(var4, var6, var8, var10, 14.0, 14.0);
            this.capBox(var1, var2, var34, C_STATE_MIN, C_STATE, C_STATE_B);
            var1.setColor(Color.BLACK);
            if (var2.hasRegions) {
               textL(var1, var14, var4 + 10.0, var6 + 14.0, C_FB);
               var1.setColor(C_STATE_B);
               var1.draw(new java.awt.geom.Line2D.Double(var4, var6 + 19.0, var4 + var8, var6 + 19.0));
               this.hit(var2, new java.awt.geom.Rectangle2D.Double(var4, var6, var8, 19.0));
            } else {
               List var39 = wrap(var1, var14, var8 - 10.0, C_F);
               double var43 = var6 + var10 / 2.0 - (double)(var39.size() - 1) * 6.5 + 4.0;

               for (String var57 : (Iterable<String>)(Iterable)(var39)) {
                  textC(var1, var57, var12, var43, C_F);
                  var43 += 13.0;
               }

               this.hit(var2, var34);
            }

            return true;
         case "Decision":
            Path2D var33 = diamond(var4, var6, var8, var10);
            var1.setColor(C_CHOICE);
            var1.fill(var33);
            var1.setColor(Color.BLACK);
            var1.draw(var33);
            this.hit(var2, var33);
            return true;
         case "SequenceLifeline":
            sixtm.Model.El var32 = var3.byId.get(var2.ref);
            sixtm.Model.El var19 = null;
            if (var32 != null) {
               sixtm.Model.El var20 = var3.byId.get(var32.el.getAttribute("represents"));
               if (var20 != null) {
                  var19 = var3.byId.get(var20.el.getAttribute("type"));
               }
            }

            boolean var42 = var19 != null
               && (var19.type.equals("uml:Actor") || var3.stereoNames(var19.id).stream().anyMatch(var0 -> sixtm.ReportGen.norm(var0).contains("externe")));
            java.awt.geom.Rectangle2D.Double var21 = new java.awt.geom.Rectangle2D.Double(var4, var6, var8, var10);
            var2.drawnH = var10;
            if (var42) {
               this.capBox(var1, var2, var21, C_ACT_MIN, C_ACT, C_BORDER);
            } else {
               this.capBox(var1, var2, var21, C_COMP_MIN, C_COMP, C_BORDER);
            }

            capIcon(var1, var4 + 5.0, var6 + 5.0, var42);
            var1.setColor(Color.BLACK);
            String var22 = var19 != null ? var19.name : var14;
            List var23 = wrap(var1, var22, var8 - 26.0, C_FB);
            double var24 = var6 + var10 / 2.0 - (double)((var23.size() - 1) * 7) + 4.0;

            for (String var27 : (Iterable<String>)(Iterable)(var23)) {
               textC(var1, var27, var12 + 6.0, var24, C_FB);
               var24 += 14.0;
            }

            this.hit(var2, var21);
            return true;
         case "LifeLineLine":
            var1.setColor(C_LIFE);
            var1.setStroke(new BasicStroke(1.0F, 0, 0, 10.0F, new float[]{4.0F, 4.0F}, 0.0F));
            var1.draw(new java.awt.geom.Line2D.Double(var4, var6, var4, var6 + var10));
            return true;
         case "Activation":
            java.awt.geom.Rectangle2D.Double var31 = new java.awt.geom.Rectangle2D.Double(var4, var6, var8, var10);
            var1.setColor(Color.WHITE);
            var1.fill(var31);
            var1.setColor(C_LIFE);
            var1.setStroke(new BasicStroke(1.0F));
            var1.draw(var31);
            return true;
         case "CombinedFragment":
         case "InteractionUse":
            java.awt.geom.Rectangle2D.Double var18 = new java.awt.geom.Rectangle2D.Double(var4, var6, var8, var10);
            var1.setColor(new Color(C_FRAG.getRed(), C_FRAG.getGreen(), C_FRAG.getBlue(), 120));
            var1.fill(var18);
            return false;
         default:
            return false;
      }
   }

    private void vgrad(Graphics2D graphics2D, Shape shape, Color color, Color color2) {
        Rectangle2D rectangle2D = shape.getBounds2D();
        graphics2D.setPaint(new GradientPaint(0.0f, (float)rectangle2D.getY(), color, 0.0f, (float)rectangle2D.getMaxY(), color2));
        graphics2D.fill(shape);
    }

    private void rOutline(Graphics2D graphics2D, Shape shape, DiagramData.View view, Color color) {
        Color color2 = this.strokeFor(view, color);
        graphics2D.setColor(color2);
        graphics2D.setStroke(new BasicStroke(color2 == color ? 1.1f : this.widthFor(view)));
        graphics2D.draw(shape);
    }

    private void clipText(Graphics2D graphics2D, Shape shape, Runnable runnable) {
        Shape shape2 = graphics2D.getClip();
        graphics2D.clip(shape);
        runnable.run();
        graphics2D.setClip(shape2);
    }

   private boolean drawRh(
      Graphics2D var1,
      sixtm.DiagramData.View var2,
      sixtm.Model var3,
      double var4,
      double var6,
      double var8,
      double var10,
      double var12,
      String var14,
      List<String> var15
   ) {
      String var16 = var2.cls;
      switch (var16) {
         case "DiagramFrame":
            java.awt.geom.Rectangle2D.Double var40 = new java.awt.geom.Rectangle2D.Double(var4, var6, var8, var10);
            var1.setColor(R_FILL);
            var1.fill(var40);
            var1.setColor(R_FRAME);
            var1.setStroke(new BasicStroke(1.0F));
            var1.draw(var40);
            String var48 = this.dia.kind.replaceAll(" Diagram$", "").replaceAll("^SysML ", "");

            String var60 = switch (var48) {
               case "Requirement" -> "req";
               case "Block Definition" -> "bdd";
               case "Use Case" -> "uc";
               case "State Machine" -> "stm";
               case "Sequence" -> "sd";
               case "Internal Block" -> "ibd";
               case "Activity" -> "act";
               case "Package" -> "pkg";
               default -> var48.toLowerCase();
            };
            sixtm.Model.El var66 = var3.byId.get(this.dia.owner);
            if (var66 != null && (var66.st().equals("Interaction") || var66.st().equals("StateMachine") || var66.st().equals("Activity"))) {
               Node var77 = var66.el.getParentNode();

               while (var77 instanceof Element && (!((Element)var77).hasAttribute("xmi:id") || !var3.byId.containsKey(((Element)var77).getAttribute("xmi:id")))) {
                  var77 = var77.getParentNode();
               }

               if (var77 instanceof Element) {
                  var66 = var3.byId.get(((Element)var77).getAttribute("xmi:id"));
               }
            }

            String var96;
            if (var66 == null) {
               var96 = "Package";
            } else {
               String var83 = var66.st();
               switch (var83) {
                  case "Package":
                  case "Model":
                     var96 = "Package";
                     break;
                  case "Class":
                     var96 = var3.hasSt(var66.id, "Block") ? "Block" : "Class";
                     break;
                  case "Interaction":
                     var96 = "Interaction";
                     break;
                  case "StateMachine":
                     var96 = "StateMachine";
                     break;
                  default:
                     var96 = var66.st();
               }
            }

            String var78 = var96;
            String var84 = var60 + " [" + var78 + "] " + (var66 != null ? var66.name : "") + " [" + this.dia.name + "]";
            var1.setFont(R_FT);
            double var89 = Math.min((double)(var1.getFontMetrics().stringWidth(var84) + 24), var8 - 4.0);
            java.awt.geom.Path2D.Double var92 = new java.awt.geom.Path2D.Double();
            var92.moveTo(var4, var6);
            var92.lineTo(var4 + var89, var6);
            var92.lineTo(var4 + var89, var6 + 12.0);
            var92.lineTo(var4 + var89 - 8.0, var6 + 20.0);
            var92.lineTo(var4, var6 + 20.0);
            var92.closePath();
            var1.setColor(Color.WHITE);
            var1.fill(var92);
            var1.setColor(R_FRAME);
            var1.draw(var92);
            var1.setColor(R_TITLE);
            textL(var1, var84, var4 + 8.0, var6 + 15.0, R_FT);
            return true;
         case "Class":
         case "Block":
            boolean var39 = var3.reqById.containsKey(var2.ref);
            java.awt.geom.Rectangle2D.Double var47 = new java.awt.geom.Rectangle2D.Double(var4, var6, var8, var10);
            var2.drawnH = var10;
            if (var39) {
               sixtm.Model.Req var59 = var3.reqById.get(var2.ref);
               var1.setColor(Color.WHITE);
               var1.fill(var47);
               this.rOutline(var1, var47, var2, Color.BLACK);
               this.clipText(var1, var47, () -> {
                  var1.setColor(R_RED);
                  textC(var1, "«Requirement»", var12, var6 + 11.0, R_FS);
                  var1.setColor(Color.BLACK);
                  var1.setFont(R_F);
                  String var11 = var59.name.isEmpty() ? var14 : var59.name;
                  textC(var1, fit(var1, var11, var8 - 6.0), var12, var6 + 26.0, R_F);
                  var1.setStroke(new BasicStroke(1.0F));
                  var1.draw(new java.awt.geom.Line2D.Double(var4, var6 + 32.0, var4 + var8, var6 + 32.0));
                  double var12x = var6 + 48.0;
                  if (!var59.rid.isEmpty()) {
                     for (String var15x : wrap(var1, "ID = " + var59.rid, var8 - 10.0, R_F)) {
                        textL(var1, var15x, var4 + 6.0, var12x, R_F);
                        var12x += 14.0;
                     }
                  }

                  var12x += 2.0;
                  var1.draw(new java.awt.geom.Line2D.Double(var4, var12x - 10.0, var4 + var8, var12x - 10.0));
                  var12x += 6.0;

                  for (String var19x : wrap(var1, var59.text, var8 - 10.0, R_F)) {
                     textL(var1, var19x, var4 + 6.0, var12x, R_F);
                     var12x += 14.0;
                  }
               });
               this.hit(var2, var47);
               return true;
            }

            List var58 = wrap(var1, var14, var8 - 8.0, R_FB);
            double var65 = Math.min(var10, (double)(10 + var15.size() * 12 + var58.size() * 14));
            java.awt.geom.Rectangle2D.Double var82 = new java.awt.geom.Rectangle2D.Double(var4, var6, var8, var65);
            java.awt.geom.Rectangle2D.Double var87 = new java.awt.geom.Rectangle2D.Double(var4, var6 + var65, var8, var10 - var65);
            this.vgrad(var1, var87, Color.WHITE, sixtm.Util.hex("#ececec"));
            this.vgrad(var1, var82, R_HEAD1, R_HEAD2);
            var1.setColor(R_BLUE);
            var1.setStroke(new BasicStroke(1.0F));
            var1.draw(new java.awt.geom.Line2D.Double(var4, var6 + var65, var4 + var8, var6 + var65));
            this.rOutline(var1, var47, var2, R_BLUE);
            double var91 = var6 + 13.0;
            var1.setColor(Color.BLACK);
            this.clipText(var1, var47, () -> {
            });
            Shape var93 = var1.getClip();
            var1.clip(new java.awt.geom.Rectangle2D.Double(var4 + 1.0, var6, var8 - 2.0, var65));

            for (String var29 : var15) {
               textC(var1, "«" + Character.toUpperCase(var29.charAt(0)) + var29.substring(1) + "»", var12, var91, R_F);
               var91 += 12.0;
            }

            for (String var95 : (Iterable<String>)(Iterable)(var58)) {
               textC(var1, var95, var12, var91 + 2.0, R_FB);
               var91 += 14.0;
            }

            var1.setClip(var93);
            if (var3.hasSt(var2.ref, "Block") || var3.hasSt(var2.ref, "InterfaceBlock")) {
               blockIcon(var1, var4 + var8 - 13.0, var6 + 4.0);
            }

            this.hit(var2, var47);
            return true;
         case "Actor":
            double var38 = Math.max(30.0, Math.min(var10 - 16.0, 90.0));
            double var57 = var6 + 1.0;
            Shape var75 = rhActor(var12, var57, var38);
            Color var81 = this.strokeFor(var2, R_BLUE);
            var1.setColor(Color.WHITE);
            var1.fill(var75);
            var1.setColor(var81);
            var1.setStroke(new BasicStroke(var81 == R_BLUE ? 1.0F : 2.2F));
            var1.draw(var75);
            var1.setColor(R_NAVY);
            double var86 = var57 + var38 + 14.0;

            for (String var27 : wrap(var1, var14, Math.max(var8, 140.0), R_F)) {
               textC(var1, var27, var12, var86, R_F);
               var86 += 13.0;
            }

            this.hit(var2, new java.awt.geom.Rectangle2D.Double(var4, var6, var8, var10));
            return true;
         case "UseCase":
            java.awt.geom.Ellipse2D.Double var37 = new java.awt.geom.Ellipse2D.Double(var4, var6, var8, var10);
            this.vgrad(var1, var37, Color.WHITE, R_BLUE2);
            this.rOutline(var1, var37, var2, R_BLUE);
            var1.setColor(Color.BLACK);
            List var46 = wrap(var1, var14, var8 * 0.8, R_F);
            double var56 = var6 + var10 / 2.0 - (double)(var46.size() - 1) * 6.5 + 4.0;

            for (String var80 : (Iterable<String>)(Iterable)(var46)) {
               textC(var1, var80, var12, var56, R_F);
               var56 += 13.0;
            }

            if (this.hasAttached(var2)) rakeIcon(var1, var4 + var8 * 0.80, var6 + var10 * 0.70);
            this.hit(var2, var37);
            return true;
         case "Package":
         case "Model":
            java.awt.geom.Rectangle2D.Double var36 = new java.awt.geom.Rectangle2D.Double(var4, var6, var8, var10);
            this.vgrad(var1, var36, Color.WHITE, sixtm.Util.hex("#eef2f8"));
            java.awt.geom.Rectangle2D.Double var45 = new java.awt.geom.Rectangle2D.Double(var4, var6, var8, 26.0);
            this.vgrad(var1, var45, R_HEAD1, R_HEAD2);
            this.rOutline(var1, var36, var2, R_BLUE);
            var1.setColor(R_BLUE);
            var1.draw(new java.awt.geom.Line2D.Double(var4, var6 + 26.0, var4 + var8, var6 + 26.0));
            var1.setColor(Color.BLACK);
            textC(var1, var14, var12, var6 + 18.0, R_FB);
            this.hit(var2, var45);
            return true;
         case "State":
            java.awt.geom.RoundRectangle2D.Double var35 = new java.awt.geom.RoundRectangle2D.Double(var4, var6, var8, var10, 14.0, 14.0);
            this.vgrad(var1, var35, Color.WHITE, R_BLUE2);
            this.rOutline(var1, var35, var2, R_BLUE);
            var1.setColor(Color.BLACK);
            if (var2.hasRegions) {
               textL(var1, var14, var4 + 8.0, var6 + 14.0, R_F);
               var1.setColor(R_BLUE);
               var1.draw(new java.awt.geom.Line2D.Double(var4, var6 + 19.0, var4 + var8, var6 + 19.0));
               this.hit(var2, new java.awt.geom.Rectangle2D.Double(var4, var6, var8, 19.0));
            } else {
               List var44 = wrap(var1, var14, var8 - 10.0, R_F);
               double var55 = var6 + var10 / 2.0 - (double)(var44.size() - 1) * 6.5 + 4.0;

               for (String var79 : (Iterable<String>)(Iterable)(var44)) {
                  textC(var1, var79, var12, var55, R_F);
                  var55 += 13.0;
               }

               this.hit(var2, var35);
            }

            return true;
         case "Decision":
            double var34 = Math.min(Math.max(var8, var10), 24.0) / 2.0;
            double var54 = var6 + var10 / 2.0;
            java.awt.geom.Ellipse2D.Double var72 = new java.awt.geom.Ellipse2D.Double(var12 - var34, var54 - var34, 2.0 * var34, 2.0 * var34);
            var1.setColor(Color.WHITE);
            var1.fill(var72);
            this.rOutline(var1, var72, var2, R_BLUE);
            var1.setColor(R_NAVY);
            textC(var1, "C", var12, var54 + 4.0, R_FB);
            this.hit(var2, var72);
            return true;
         case "PseudoState":
         case "Pseudostate":
            sixtm.Model.El var33 = var3.byId.get(var2.ref);
            String var43 = var33 != null && !var33.el.getAttribute("kind").isEmpty() ? var33.el.getAttribute("kind") : "initial";
            double var53 = var6 + var10 / 2.0;
            if (var43.equals("initial")) {
               java.awt.geom.Ellipse2D.Double var71 = new java.awt.geom.Ellipse2D.Double(var12 - 4.0, var53 - 4.0, 8.0, 8.0);
               var1.setColor(Color.BLACK);
               var1.fill(var71);
               this.hit(var2, var71);
               return true;
            } else {
               if (var43.equals("choice")) {
                  double var70 = 11.0;
                  java.awt.geom.Ellipse2D.Double var85 = new java.awt.geom.Ellipse2D.Double(var12 - var70, var53 - var70, 2.0 * var70, 2.0 * var70);
                  var1.setColor(Color.WHITE);
                  var1.fill(var85);
                  this.rOutline(var1, var85, var2, R_BLUE);
                  var1.setColor(R_NAVY);
                  textC(var1, "C", var12, var53 + 4.0, R_FB);
                  this.hit(var2, var85);
                  return true;
               }

               return false;
            }
         case "FinalState":
            double var32 = Math.min(var8, var10) / 2.0;
            java.awt.geom.Ellipse2D.Double var52 = new java.awt.geom.Ellipse2D.Double(var12 - var32, var6 + var10 / 2.0 - var32, 2.0 * var32, 2.0 * var32);
            var1.setColor(Color.WHITE);
            var1.fill(var52);
            var1.setColor(R_BLUE);
            var1.draw(var52);
            double var64 = var32 * 0.6;
            var1.draw(new java.awt.geom.Line2D.Double(var12 - var64, var6 + var10 / 2.0 - var64, var12 + var64, var6 + var10 / 2.0 + var64));
            var1.draw(new java.awt.geom.Line2D.Double(var12 + var64, var6 + var10 / 2.0 - var64, var12 - var64, var6 + var10 / 2.0 + var64));
            this.hit(var2, var52);
            return true;
         case "Comment":
         case "Note":
            String var31 = var2.cls.equals("Note") ? (var2.text == null ? "" : var2.text) : var14;
            List var42 = wrap(var1, var31, var8 - 14.0, R_F);
            double var51 = Math.max(var10, (double)(10 + 13 * var42.size()));
            Shape var69 = note(var4, var6, var8, var51);
            var1.setColor(Color.WHITE);
            var1.fill(var69);
            this.rOutline(var1, var69, var2, sixtm.Util.hex("#808080"));
            var1.draw(fold(var4, var6, var8));
            var1.setColor(Color.BLACK);
            double var23 = var6 + 15.0;
            if (!var15.isEmpty() && var2.cls.equals("Comment")) {
               var1.setColor(R_ST);
               textC(var1, "«" + (String)var15.get(0) + "»", var12, var23, R_FS);
               var23 += 12.0;
               var1.setColor(Color.BLACK);
            }

            for (int var90 = 0; var90 < var42.size(); var90++) {
               textL(var1, (String)var42.get(var90), var4 + 6.0, var23 + (double)(var90 * 13), R_F);
            }

            if (var2.cls.equals("Note")) {
               this.noteHits.add(new Object[]{var2, var69});
            } else {
               this.hit(var2, var69);
            }

            return true;
         case "SequenceLifeline":
            java.awt.geom.Rectangle2D.Double var30 = new java.awt.geom.Rectangle2D.Double(var4, var6, var8, Math.max(var10, 30.0));
            var2.drawnH = var30.getHeight();
            var1.setColor(Color.WHITE);
            var1.fill(var30);
            this.rOutline(var1, var30, var2, R_BLUE);
            sixtm.Model.El var41 = var3.byId.get(var2.ref);
            String var50 = var14;
            if (var41 != null) {
               sixtm.Model.El var62 = var3.byId.get(var41.el.getAttribute("represents"));
               if (var62 != null && !var62.name.isEmpty()) {
                  var50 = var62.name;
               } else if (var62 != null) {
                  sixtm.Model.El var67 = var3.byId.get(var62.el.getAttribute("type"));
                  if (var67 != null) {
                     var50 = var67.name;
                  }
               }
            }

            var1.setColor(Color.BLACK);
            List var63 = wrap(var1, var50, var8 - 8.0, R_F);
            double var68 = var6 + 16.0;

            for (String var25 : (Iterable<String>)(Iterable)(var63)) {
               textC(var1, var25, var12, var68, R_F);
               var68 += 13.0;
            }

            this.hit(var2, var30);
            return true;
         case "LifeLineLine":
            sixtm.Model.El var18 = var3.byId.get(var2.ref);
            boolean var19 = false;
            if (var18 != null) {
               sixtm.Model.El var20 = var3.byId.get(var18.el.getAttribute("represents"));
               sixtm.Model.El var21 = var20 == null ? null : var3.byId.get(var20.el.getAttribute("type"));
               var19 = var21 != null && var21.type.equals("uml:Actor");
            }

            if (var19) {
               java.awt.geom.Rectangle2D.Double var49 = new java.awt.geom.Rectangle2D.Double(var4 - 5.0, var6, 10.0, var10);
               var1.setColor(Color.WHITE);
               var1.fill(var49);
               Shape var61 = var1.getClip();
               var1.clip(var49);
               var1.setColor(R_HATCH);
               var1.setStroke(new BasicStroke(0.8F));

               for (double var22 = var6 - 12.0; var22 < var6 + var10; var22 += 4.0) {
                  var1.draw(new java.awt.geom.Line2D.Double(var4 - 6.0, var22 + 12.0, var4 + 6.0, var22));
               }

               var1.setClip(var61);
               var1.setColor(R_HATCH);
               var1.draw(new java.awt.geom.Line2D.Double(var4 - 5.0, var6, var4 - 5.0, var6 + var10));
               var1.draw(new java.awt.geom.Line2D.Double(var4 + 5.0, var6, var4 + 5.0, var6 + var10));
            } else {
               var1.setColor(R_BLUE);
               var1.setStroke(new BasicStroke(1.0F, 0, 0, 10.0F, new float[]{10.0F, 4.0F}, 0.0F));
               var1.draw(new java.awt.geom.Line2D.Double(var4, var6, var4, var6 + var10));
               var1.setStroke(new BasicStroke(1.0F));
               var1.draw(new java.awt.geom.Line2D.Double(var4 - 7.0, var6 + var10, var4 + 7.0, var6 + var10));
            }

            return true;
         case "Activation":
            return true;
         default:
            return false;
      }
   }

    static Shape rhActor(double d, double d2, double d3) {
        double d4 = d3 * 0.44;
        double d5 = d3 * 0.15;
        double d6 = d4 * 0.16;
        double d7 = d4 * 0.045;
        double d8 = d4 - 2.0 * (d6 + d7);
        double d9 = d4 * 0.05;
        double d10 = (d8 - d9) / 2.0;
        double d11 = d2 + d5 + d3 * 0.025;
        double d12 = d - d4 / 2.0;
        double d13 = d11 + d3 * 0.4;
        double d14 = d11 + d3 * 0.36;
        double d15 = d2 + d3;
        double d16 = d4 * 0.3;
        Area area = new Area(new RoundRectangle2D.Double(d12, d11, d4, d3 * 0.3, d16 * 2.0, d16 * 2.0));
        area.add(new Area(new RoundRectangle2D.Double(d12, d11 + d16 * 0.5, d6, d13 - d11 - d16 * 0.5, d6, d6)));
        area.add(new Area(new RoundRectangle2D.Double(d12 + d4 - d6, d11 + d16 * 0.5, d6, d13 - d11 - d16 * 0.5, d6, d6)));
        double d17 = d12 + d6 + d7;
        area.add(new Area(new Rectangle2D.Double(d17, d11 + d3 * 0.05, d8, d14 - d11)));
        area.add(new Area(new RoundRectangle2D.Double(d17, d14 - d10, d10, d15 - d14 + d10, d10, d10)));
        area.add(new Area(new RoundRectangle2D.Double(d17 + d10 + d9, d14 - d10, d10, d15 - d14 + d10, d10, d10)));
        double d18 = d11 + d3 * 0.13;
        area.subtract(new Area(new RoundRectangle2D.Double(d12 + d6, d18, d7, d13 + d3, d7, d7)));
        area.subtract(new Area(new RoundRectangle2D.Double(d12 + d4 - d6 - d7, d18, d7, d13 + d3, d7, d7)));
        area.subtract(new Area(new RoundRectangle2D.Double(d17 + d10, d14 + d3 * 0.02, d9, d15, d9, d9)));
        area.add(new Area(new Ellipse2D.Double(d - d5 / 2.0, d2, d5, d5)));
        return area;
    }

    /** Diagrammes rattachés à l'élément de la forme, hors diagramme affiché. */
    List<sixtm.Model.Dia> attachedDias(sixtm.DiagramData.View v) {
        if (v == null || v.ref == null || this.app.model == null) return List.of();
        List<sixtm.Model.Dia> r = new ArrayList<>();
        for (sixtm.Model.Dia d : this.app.model.attached(v.ref)) if (this.dia == null || !d.id.equals(this.dia.id)) r.add(d);
        return r;
    }

    boolean hasAttached(sixtm.DiagramData.View v) { return !this.attachedDias(v).isEmpty(); }

    /** Icône « râteau » de Cameo : un diagramme est rattaché à l'élément (double-clic pour l'ouvrir). */
    /** Cadre occupé à l'écran par un texte de diagramme (coordonnées du modèle). */
    java.awt.geom.Rectangle2D textBounds(DiagramData.View v) {
        String t = liveText(this.app.model, v);
        java.awt.FontMetrics fm = this.getFontMetrics(F_TXT);
        int lines = Math.max(1, t.split("\n").length);
        double w = 0;
        for (String l : t.split("\n")) w = Math.max(w, fm.stringWidth(l));
        w = Math.min(Math.max(w, 8), Math.max(v.w + 20.0, 40.0));
        return new java.awt.geom.Rectangle2D.Double(v.x - 3, v.y - 2, w + 6, lines * 12 + 6);
    }

    /** Texte rattaché à un trait sous la souris (mode modification), ou null. */
    DiagramData.View textAt(java.awt.Point p) {
        if (this.dd == null || !this.app.editMode || this.app.project == null || !this.app.project.isZip) return null;
        Point2D m = this.toModel(p);
        for (int i = this.dd.texts.size() - 1; i >= 0; i--) {
            DiagramData.View v = this.dd.texts.get(i);
            if (v.parent == null || !v.parent.isLink()) continue;
            if (liveText(this.app.model, v).isBlank()) continue;
            java.awt.geom.Rectangle2D b = this.textBounds(v);
            b.setRect(b.getX() - 2, b.getY() - 2, b.getWidth() + 4, b.getHeight() + 4);
            if (b.contains(m)) return v;
        }
        return null;
    }

    static void rakeIcon(Graphics2D g, double x, double y) {
        Stroke s = g.getStroke();
        g.setColor(new Color(60, 60, 60));
        g.setStroke(new BasicStroke(1.6F));
        g.draw(new java.awt.geom.Line2D.Double(x, y, x, y + 5));
        g.draw(new java.awt.geom.Line2D.Double(x - 5, y + 5, x + 5, y + 5));
        for (int i = -1; i <= 1; i++) g.draw(new java.awt.geom.Line2D.Double(x + 5 * i, y + 5, x + 5 * i, y + 11));
        g.setStroke(s);
    }

    /** Ouvre le diagramme rattaché (menu de choix s'il y en a plusieurs). */
    boolean openAttached(sixtm.DiagramData.View v, java.awt.Point at) {
        List<sixtm.Model.Dia> ds = this.attachedDias(v);
        if (ds.isEmpty()) return false;
        if (ds.size() == 1) { this.app.openDiagram(ds.get(0).id, false); this.app.showDiagramTab(); return true; }
        JPopupMenu m = new JPopupMenu();
        for (sixtm.Model.Dia d : ds) m.add(DiagramCanvas.item(d.name, () -> { this.app.openDiagram(d.id, false); this.app.showDiagramTab(); }));
        m.show(this, at.x, at.y);
        return true;
    }

    static void blockIcon(Graphics2D graphics2D, double d, double d2) {
        graphics2D.setStroke(new BasicStroke(0.8f));
        graphics2D.setColor(Color.WHITE);
        graphics2D.fill(new Rectangle2D.Double(d, d2, 9.0, 9.0));
        graphics2D.setColor(Util.hex("#4f6f9a"));
        graphics2D.draw(new Rectangle2D.Double(d, d2, 9.0, 9.0));
        graphics2D.setColor(Util.hex("#6aa84f"));
        graphics2D.fill(new Rectangle2D.Double(d + 1.5, d2 + 1.5, 3.0, 2.5));
        graphics2D.setColor(Util.hex("#4f6f9a"));
        graphics2D.draw(new Rectangle2D.Double(d + 4.5, d2 + 5.0, 3.0, 2.5));
        graphics2D.draw(new Line2D.Double(d + 3.0, d2 + 4.0, d + 3.0, d2 + 6.2));
        graphics2D.draw(new Line2D.Double(d + 3.0, d2 + 6.2, d + 4.5, d2 + 6.2));
        graphics2D.setStroke(new BasicStroke(1.0f));
    }

    static void diamond(Graphics2D graphics2D, double[] dArray, double[] dArray2, Color color, boolean bl) {
        double d = Math.atan2(dArray2[1] - dArray[1], dArray2[0] - dArray[0]);
        double d2 = 15.0;
        double d3 = 5.5;
        double d4 = dArray2[0] - d2 * Math.cos(d);
        double d5 = dArray2[1] - d2 * Math.sin(d);
        double d6 = dArray2[0] - d2 / 2.0 * Math.cos(d);
        double d7 = dArray2[1] - d2 / 2.0 * Math.sin(d);
        Path2D.Double double_ = new Path2D.Double();
        ((Path2D)double_).moveTo(dArray2[0], dArray2[1]);
        ((Path2D)double_).lineTo(d6 + d3 * Math.sin(d), d7 - d3 * Math.cos(d));
        ((Path2D)double_).lineTo(d4, d5);
        ((Path2D)double_).lineTo(d6 - d3 * Math.sin(d), d7 + d3 * Math.cos(d));
        double_.closePath();
        graphics2D.setColor(bl ? color : Color.WHITE);
        graphics2D.fill(double_);
        graphics2D.setColor(color);
        graphics2D.draw(double_);
    }

    static String fit(Graphics2D graphics2D, String string, double d) {
        FontMetrics fontMetrics = graphics2D.getFontMetrics();
        if ((double)fontMetrics.stringWidth(string) <= d) {
            return string;
        }
        while (string.length() > 1) {
            if (!((double)fontMetrics.stringWidth(string) > d)) return string;
            string = string.substring(0, string.length() - 1);
        }
        return string;
    }

   void drawShape(Graphics2D var1, sixtm.DiagramData.View var2) {
      sixtm.Model var3 = this.app.model;
      double var4 = var2.x;
      double var6 = var2.y;
      double var8 = var2.w;
      double var10 = var2.h;
      double var12 = var4 + var8 / 2.0;
      String var14 = var2.ref != null ? var3.label(var2.ref) : "";
      List var15 = var2.ref != null ? var3.stereoNames(var2.ref) : List.of();
      if (ArchDraw.draw(this, var1, var2, var3)) {
         return;
      }
      if (!capella || !this.drawCap(var1, var2, var3, var4, var6, var8, var10, var12, var14, var15)) {
         if (!rhapsody || !this.drawRh(var1, var2, var3, var4, var6, var8, var10, var12, var14, var15)) {
            String var16 = var2.cls;
            switch (var16) {
               case "DiagramFrame":
                  java.awt.geom.Rectangle2D.Double var57 = new java.awt.geom.Rectangle2D.Double(var4, var6, var8, var10);
                  var1.setColor(Color.BLACK);
                  var1.setStroke(new BasicStroke(1.0F));
                  var1.draw(var57);
                  String var69 = this.dia.kind.replaceAll(" Diagram$", "").replaceAll("^SysML (?=Sequence|Use Case|State Machine|Activity)", "");

                  String var80 = switch (var69) {
                     case "Requirement" -> "req";
                     case "SysML Block Definition", "Block Definition" -> "bdd";
                     case "Use Case" -> "uc";
                     case "State Machine" -> "stm";
                     case "Sequence" -> "sd";
                     case "SysML Internal Block" -> "ibd";
                     case "Activity" -> "act";
                     case "Package" -> "pkg";
                     default -> var69.toLowerCase();
                  };
                  sixtm.Model.El var90 = var3.byId.get(this.dia.owner);
                  String var104 = var80.equals("sd")
                     ? "sd [" + (var90 != null ? var90.st() : "Interaction") + "] " + this.dia.name
                     : var80 + (var90 != null && !var90.name.isEmpty() ? " [" + var90.name + "] " : " ") + this.dia.name;
                  ArrayList var111 = new ArrayList();

                  for (String var121 : var3.stereoNames(this.dia.id)) {
                     var111.add("«" + var121 + "»");
                  }

                  var1.setFont(F_TITLE);
                  double var116 = (double)(var1.getFontMetrics().stringWidth(var104) + 24);
                  var1.setFont(F_TXT);

                  for (String var131 : (Iterable<String>)(Iterable)(var111)) {
                     var116 = Math.max(var116, (double)(var1.getFontMetrics().stringWidth(var131) + 24));
                  }

                  var116 = Math.min(var116, var8 - 4.0);
                  double var127 = var111.isEmpty() ? 12.0 : (double)(14 + var111.size() * 13);
                  java.awt.geom.Path2D.Double var133 = new java.awt.geom.Path2D.Double();
                  var133.moveTo(var4, var6);
                  var133.lineTo(var4 + var116, var6);
                  var133.lineTo(var4 + var116, var6 + var127);
                  var133.lineTo(var4 + var116 - 8.0, var6 + var127 + 8.0);
                  var133.lineTo(var4, var6 + var127 + 8.0);
                  var133.closePath();
                  var1.setColor(Color.WHITE);
                  var1.fill(var133);
                  var1.setColor(Color.BLACK);
                  var1.draw(var133);

                  for (int var135 = 0; var135 < var111.size(); var135++) {
                     textC(var1, (String)var111.get(var135), var4 + var116 / 2.0 - 4.0, var6 + 13.0 + (double)(var135 * 13), F_ST);
                  }

                  textL(var1, var104, var4 + 6.0, var6 + 14.0 + (double)(var111.size() * 13), F_TITLE);
                  return;
               case "Class":
               case "Block":
                  boolean var56 = var3.reqById.containsKey(var2.ref);
                  boolean var68 = var3.hasSt(var2.ref, "Block");
                  ArrayList var79 = new ArrayList();

                  for (String var101 : (Iterable<String>)(Iterable)(var15)) {
                     var79.add("«" + var101 + "»");
                  }

                  List var89 = wrap(var1, var14, var8 - 8.0, F_B);
                  sixtm.Model.Req var102 = var56 ? var3.reqById.get(var2.ref) : null;
                  List var110 = var102 != null && !var102.text.isEmpty() ? wrap(var1, "Text = \"" + var102.text + "\"", var8 - 12.0, F_SM) : List.of();
                  double var113 = 14.0 + 11.5 * (double)var79.size() + 12.5 * (double)var89.size();
                  if (var56) {
                     var113 += (double)(8 + (var102.rid.isEmpty() ? 0 : 13) + 12 * var110.size() + 2);
                  }

                  var113 += 4.0;
                  double var125 = Math.max(var10, Math.ceil(var113));
                  var2.drawnH = var125;
                  java.awt.geom.Rectangle2D.Double var132 = new java.awt.geom.Rectangle2D.Double(var4, var6, var8, var125);
                  Color var134 = var56 ? REQ_S : BLK_S;
                  this.fillGrad(var1, var132, var56 ? REQ1 : BLK1, var56 ? REQ2 : BLK2, true);
                  this.outline(var1, var132, var2, var134);
                  var1.setColor(Color.BLACK);
                  double var138 = var6 + 14.0;

                  for (String var145 : (Iterable<String>)(Iterable)(var79)) {
                     textC(var1, var145, var12, var138 - 1.0, F_ST);
                     var138 += 11.5;
                  }

                  for (String var146 : (Iterable<String>)(Iterable)(var89)) {
                     textC(var1, var146, var12, var138, F_B);
                     var138 += 12.5;
                  }

                  if (var56) {
                     var1.setColor(LINE);
                     var1.setStroke(new BasicStroke(1.0F));
                     var1.draw(new java.awt.geom.Line2D.Double(var4, var138 - 6.0, var4 + var8, var138 - 6.0));
                     var138 += 8.0;
                     if (!var102.rid.isEmpty()) {
                        var1.setColor(sixtm.Util.hex("#333333"));
                        textL(var1, "Id = \"" + var102.rid + "\"", var4 + 6.0, var138, F_SM);
                        var138 += 13.0;
                     }

                     var1.setColor(Color.BLACK);

                     for (int var144 = 0; var144 < var110.size(); var144++) {
                        textL(var1, (String)var110.get(var144), var4 + 6.0, var138 + (double)(var144 * 12), F_SM);
                     }
                  }

                  this.hit(var2, var132);
                  return;
               case "Actor":
                  boolean var55 = var10 < 70.0;
                  double var67 = var55 ? Math.max(16.0, var10 - 14.0) : var10;
                  double var87 = var67 * 0.16;
                  double var109 = var6 + 1.0;
                  java.awt.geom.Ellipse2D.Double var120 = new java.awt.geom.Ellipse2D.Double(var12 - var87, var109, var87 * 2.0, var87 * 2.0);
                  var1.setColor(HEAD);
                  var1.fill(var120);
                  Color var124 = this.strokeFor(var2, ACTOR_S);
                  var1.setColor(var124);
                  var1.setStroke(new BasicStroke(var124 == ACTOR_S ? 1.3F : 2.2F));
                  var1.draw(var120);
                  double var130 = var109 + 2.0 * var87;
                  double var29 = var109 + var67 * 0.62;
                  double var141 = var109 + var67 * 0.4;
                  double var33 = var67 * 0.34;
                  double var35 = var67 * 0.3;
                  java.awt.geom.Path2D.Double var37 = new java.awt.geom.Path2D.Double();
                  var37.moveTo(var12, var130);
                  var37.lineTo(var12, var29);
                  var37.moveTo(var12 - var33, var141);
                  var37.lineTo(var12 + var33, var141);
                  var37.moveTo(var12, var29);
                  var37.lineTo(var12 - var35, var109 + var67);
                  var37.moveTo(var12, var29);
                  var37.lineTo(var12 + var35, var109 + var67);
                  var1.draw(var37);
                  var1.setColor(Color.BLACK);
                  double var38 = var55 ? var6 + var10 - 2.0 : var6 + var10 + 12.0;

                  for (String var41 : (Iterable<String>)(Iterable)(var15)) {
                     textC(var1, "«" + var41 + "»", var12, var38, F_ST);
                     var38 += 12.0;
                  }

                  for (String var148 : wrap(var1, var14, Math.max(var8, 160.0), F_TXT)) {
                     textC(var1, var148, var12, var38, F_TXT);
                     var38 += 13.0;
                  }

                  this.hit(var2, new java.awt.geom.Rectangle2D.Double(var4, var6, var8, var10));
                  return;
               case "Note":
                  List var54 = wrap(var1, var2.text == null ? "" : var2.text, var8 - 22.0, F_NOTE);
                  double var66 = Math.max(var10, (double)(8 + 13 * var54.size()));
                  Shape var86 = note(var4, var6, var8, var66);
                  this.fillGrad(var1, var86, TNOTE1, TNOTE2, true);
                  this.outline(var1, var86, var2, NOTE_S);
                  var1.draw(fold(var4, var6, var8));
                  var1.setColor(Color.BLACK);
                  double var100 = var6 + Math.max(14.0, (var66 - (double)(13 * var54.size())) / 2.0 + 10.0);

                  for (int var112 = 0; var112 < var54.size(); var112++) {
                     textL(var1, (String)var54.get(var112), var4 + 6.0, var100 + (double)(var112 * 13), F_NOTE);
                  }

                  this.noteHits.add(new Object[]{var2, var86});
                  return;
               case "UseCase":
                  java.awt.geom.Ellipse2D.Double var53 = new java.awt.geom.Ellipse2D.Double(var4, var6, var8, var10);
                  this.fillGrad(var1, var53, UC1, UC2, true);
                  this.outline(var1, var53, var2, UC_S);
                  List var65 = wrap(var1, var14, var8 * 0.78, F_TXT);
                  var1.setColor(Color.BLACK);
                  double var78 = var6 + var10 / 2.0 - (double)(var65.size() - 1) * 6.5 + 4.0;

                  for (String var108 : (Iterable<String>)(Iterable)(var65)) {
                     textC(var1, var108, var12, var78, F_TXT);
                     var78 += 13.0;
                  }

                  if (this.hasAttached(var2)) rakeIcon(var1, var4 + var8 * 0.80, var6 + var10 * 0.70);
                  this.hit(var2, var53);
                  return;
               case "Package":
               case "Model":
                  if (this.dia.kind.contains("Use Case")) {
                     java.awt.geom.Rectangle2D.Double var52 = new java.awt.geom.Rectangle2D.Double(var4, var6, var8, var10);
                     this.fillGrad(var1, var52, PKG1, PKG2, true);
                     this.outline(var1, var52, var2, PKG_S);
                     var1.setColor(Color.BLACK);
                     textC(var1, var14, var12, var6 + 16.0, F_PKG);
                     this.hit(var2, new java.awt.geom.Rectangle2D.Double(var4, var6, var8, 22.0));
                     return;
                  }

                  var1.setFont(F_B);
                  double var51 = Math.min((double)Math.max(var1.getFontMetrics().stringWidth(var14) + 16, 50), var8);
                  java.awt.geom.Path2D.Double var77 = new java.awt.geom.Path2D.Double();
                  var77.moveTo(var4, var6);
                  var77.lineTo(var4 + var51, var6);
                  var77.lineTo(var4 + var51, var6 + 16.0);
                  var77.lineTo(var4 + var8, var6 + 16.0);
                  var77.lineTo(var4 + var8, var6 + var10);
                  var77.lineTo(var4, var6 + var10);
                  var77.closePath();
                  this.fillGrad(var1, var77, PKG1, PKG2, true);
                  this.outline(var1, var77, var2, PKG_S);
                  var1.draw(new java.awt.geom.Line2D.Double(var4, var6 + 16.0, var4 + var51, var6 + 16.0));
                  var1.setColor(Color.BLACK);
                  textL(var1, var14, var4 + 8.0, var6 + 12.0, F_B);
                  this.hit(var2, new java.awt.geom.Rectangle2D.Double(var4, var6, var51, 16.0));
                  return;
               case "State":
                  java.awt.geom.RoundRectangle2D.Double var50 = new java.awt.geom.RoundRectangle2D.Double(var4, var6, var8, var10, 18.0, 18.0);
                  this.fillGrad(var1, var50, ST1, ST2, true);
                  this.outline(var1, var50, var2, ST_S);
                  var1.setColor(Color.BLACK);
                  if (var2.hasRegions) {
                     textC(var1, var14, var12, var6 + 13.0, F_B);
                     var1.setColor(LINE);
                     var1.setStroke(new BasicStroke(1.0F));
                     var1.draw(new java.awt.geom.Line2D.Double(var4, var6 + 18.0, var4 + var8, var6 + 18.0));
                     this.hit(var2, new java.awt.geom.Rectangle2D.Double(var4, var6, var8, 18.0));
                  } else if (!ArchDraw.stateActs(var3, var2.ref).isEmpty()) {
                     List<String> varIa = ArchDraw.stateActs(var3, var2.ref);
                     textC(var1, fit(var1, var14, var8 - 8.0), var12, var6 + 15.0, F_B);
                     var1.setColor(ST_S);
                     var1.setStroke(new BasicStroke(1.0F));
                     var1.draw(new java.awt.geom.Line2D.Double(var4, var6 + 21.0, var4 + var8, var6 + 21.0));
                     var1.setColor(Color.BLACK);
                     for (int varI = 0; varI < varIa.size(); varI++) {
                        textL(var1, fit(var1, varIa.get(varI), var8 - 10.0), var4 + 6.0, var6 + 35.0 + varI * 14.0, F_SM);
                     }
                     this.hit(var2, var50);
                  } else {
                     List var64 = wrap(var1, var14, var8 - 10.0, F_B);
                     double var76 = var6 + var10 / 2.0 - (double)(var64.size() - 1) * 6.5 + 4.0;

                     for (String var107 : (Iterable<String>)(Iterable)(var64)) {
                        textC(var1, var107, var12, var76, F_B);
                        var76 += 13.0;
                     }

                     this.hit(var2, var50);
                  }

                  return;
               case "FinalState":
                  double var49 = Math.min(var8, var10) / 2.0;
                  java.awt.geom.Ellipse2D.Double var75 = new java.awt.geom.Ellipse2D.Double(var12 - var49, var6 + var10 / 2.0 - var49, 2.0 * var49, 2.0 * var49);
                  var1.setColor(Color.WHITE);
                  var1.fill(var75);
                  var1.setColor(Color.BLACK);
                  var1.draw(var75);
                  double var85 = var49 * 0.6;
                  var1.fill(new java.awt.geom.Ellipse2D.Double(var12 - var85, var6 + var10 / 2.0 - var85, 2.0 * var85, 2.0 * var85));
                  this.hit(var2, var75);
                  return;
               case "PseudoState":
               case "Pseudostate":
                  sixtm.Model.El var48 = var3.byId.get(var2.ref);
                  String var63 = var48 != null && !var48.el.getAttribute("kind").isEmpty() ? var48.el.getAttribute("kind") : "initial";
                  double var74 = Math.min(var8, var10) / 2.0;
                  double var97 = var6 + var10 / 2.0;
                  java.awt.geom.Ellipse2D.Double var24 = new java.awt.geom.Ellipse2D.Double(var12 - var74, var97 - var74, 2.0 * var74, 2.0 * var74);
                  var1.setStroke(new BasicStroke(1.0F));
                  switch (var63) {
                     case "shallowHistory":
                     case "deepHistory":
                        var1.setColor(Color.WHITE);
                        var1.fill(var24);
                        var1.setColor(Color.BLACK);
                        var1.draw(var24);
                        textC(var1, var63.equals("deepHistory") ? "H*" : "H", var12, var97 + 4.0, F_B);
                        break;
                     case "choice":
                        Path2D var129 = diamond(var4, var6, var8, var10);
                        var1.setColor(Color.WHITE);
                        var1.fill(var129);
                        var1.setColor(Color.BLACK);
                        var1.draw(var129);
                        break;
                     case "entryPoint":
                        var1.setColor(Color.WHITE);
                        var1.fill(var24);
                        var1.setColor(Color.BLACK);
                        var1.draw(var24);
                        break;
                     case "terminate":
                     case "exitPoint":
                        var1.setColor(Color.WHITE);
                        var1.fill(var24);
                        var1.setColor(Color.BLACK);
                        var1.draw(var24);
                        double var128 = var74 * 0.7;
                        var1.draw(new java.awt.geom.Line2D.Double(var12 - var128, var97 - var128, var12 + var128, var97 + var128));
                        var1.draw(new java.awt.geom.Line2D.Double(var12 + var128, var97 - var128, var12 - var128, var97 + var128));
                        break;
                     case "finalState":
                        var1.setColor(Color.WHITE);
                        var1.fill(var24);
                        var1.setColor(Color.BLACK);
                        var1.draw(var24);
                        double var27 = var74 * 0.6;
                        var1.fill(new java.awt.geom.Ellipse2D.Double(var12 - var27, var97 - var27, 2.0 * var27, 2.0 * var27));
                        break;
                     default:
                        var1.setColor(Color.BLACK);
                        var1.fill(var24);
                  }

                  this.hit(var2, var24);
                  return;
               case "Decision":
                  Path2D var47 = diamond(var4, var6, var8, var10);
                  this.fillGrad(var1, var47, ST1, ST2, false);
                  this.outline(var1, var47, var2, ST_S);
                  this.hit(var2, var47);
                  return;
               case "Split":
                  var1.setColor(LINE);
                  var1.setStroke(dash(1.0F));
                  var1.draw(new java.awt.geom.Line2D.Double(var4, var6, var4 + var8, var6 + var10));
                  return;
               case "Region":
                  return;
               case "Comment":
                  ArrayList var46 = new ArrayList();

                  for (String var72 : (Iterable<String>)(Iterable)(var15)) {
                     var46.add("«" + var72 + "»");
                  }

                  List var62 = wrap(var1, var14, var8 - 16.0, F_NOTE);
                  double var73 = Math.max(var10, (double)(15 + (var46.isEmpty() ? 0 : 12 * var46.size() + 4) + 13 * var62.size()));
                  Shape var96 = note(var4, var6, var8, var73);
                  this.fillGrad(var1, var96, NOTE1, NOTE2, true);
                  this.outline(var1, var96, var2, NOTE_S);
                  var1.draw(fold(var4, var6, var8));
                  var1.setColor(Color.BLACK);
                  double var106 = var6 + 15.0;

                  for (String var122 : (Iterable<String>)(Iterable)(var46)) {
                     textC(var1, var122, var12, var106 + 2.0, F_ST);
                     var106 += 12.0;
                  }

                  if (!var46.isEmpty()) {
                     var106 += 4.0;
                  }

                  for (int var119 = 0; var119 < var62.size(); var119++) {
                     textL(var1, (String)var62.get(var119), var4 + 6.0, var106 + (double)(var119 * 13), F_NOTE);
                  }

                  if (var15.contains("rationale")) {
                     rationaleIcon(var1, var4 + var8 - 17.0, var6 + 16.0);
                  }

                  this.hit(var2, var96);
                  return;
               case "SequenceLifeline":
                  sixtm.Model.El var45 = var3.byId.get(var2.ref);
                  String var60 = null;
                  sixtm.Model.El var71 = null;
                  if (var45 != null) {
                     sixtm.Model.El var83 = var3.byId.get(var45.el.getAttribute("represents"));
                     if (var83 != null) {
                        var60 = var83.el.getAttribute("type");
                        var71 = var3.byId.get(var60);
                     }
                  }

                  ArrayList var84 = new ArrayList();
                  if (var60 != null) {
                     for (String var23 : var3.stereoNames(var60)) {
                        var84.add("«" + var23 + "»");
                     }
                  }

                  List var95 = wrap(var1, var14, Math.max(var8 - 24.0, 60.0), F_B);
                  double var105 = Math.max(var10, (double)(10 + var84.size() * 12 + var95.size() * 13));
                  var2.drawnH = var105;
                  java.awt.geom.Rectangle2D.Double var25 = new java.awt.geom.Rectangle2D.Double(var4, var6, var8, var105);
                  this.fillGrad(var1, var25, SD1, SD2, true);
                  this.outline(var1, var25, var2, SD_S);
                  double var26 = var6 + (var105 - (double)(var84.size() * 12 + var95.size() * 13)) / 2.0 + 10.0;
                  double var28 = var71 != null ? var12 - 7.0 : var12;
                  var1.setColor(Color.BLACK);

                  for (String var31 : (Iterable<String>)(Iterable)(var84)) {
                     textC(var1, var31, var28, var26, F_ST);
                     var26 += 12.0;
                  }

                  for (String var140 : (Iterable<String>)(Iterable)(var95)) {
                     textC(var1, var140, var28, var26, F_B);
                     var26 += 13.0;
                  }

                  if (var71 != null) {
                     double var137 = var4 + var8 - 16.0;
                     double var32 = var6 + 5.0;
                     var1.setColor(SD_ICO);
                     var1.setStroke(new BasicStroke(1.0F));
                     if (var71.type.equals("uml:Actor")) {
                        var1.draw(new java.awt.geom.Ellipse2D.Double(var137 + 2.5, var32, 5.0, 5.0));
                        java.awt.geom.Path2D.Double var34 = new java.awt.geom.Path2D.Double();
                        var34.moveTo(var137 + 5.0, var32 + 5.0);
                        var34.lineTo(var137 + 5.0, var32 + 10.0);
                        var34.moveTo(var137, var32 + 7.0);
                        var34.lineTo(var137 + 10.0, var32 + 7.0);
                        var34.moveTo(var137 + 5.0, var32 + 10.0);
                        var34.lineTo(var137 + 1.0, var32 + 14.0);
                        var34.moveTo(var137 + 5.0, var32 + 10.0);
                        var34.lineTo(var137 + 9.0, var32 + 14.0);
                        var1.draw(var34);
                     } else if (var3.hasSt(var60, "Block")) {
                        var1.draw(new java.awt.geom.Rectangle2D.Double(var137, var32, 11.0, 10.0));
                        var1.draw(new java.awt.geom.Line2D.Double(var137, var32 + 3.5, var137 + 11.0, var32 + 3.5));
                        var1.draw(new java.awt.geom.Line2D.Double(var137, var32 + 6.5, var137 + 11.0, var32 + 6.5));
                     }
                  }

                  this.hit(var2, var25);
                  return;
               case "LifeLineLine":
                  var1.setColor(SD_S);
                  var1.setStroke(new BasicStroke(1.0F, 0, 0, 10.0F, new float[]{6.0F, 5.0F}, 0.0F));
                  var1.draw(new java.awt.geom.Line2D.Double(var4, var6, var4, var6 + var10));
                  return;
               case "Activation":
                  java.awt.geom.Rectangle2D.Double var44 = new java.awt.geom.Rectangle2D.Double(var4, var6, var8, var10);
                  var1.setColor(ACT);
                  var1.fill(var44);
                  var1.setColor(SD_S);
                  var1.setStroke(new BasicStroke(1.0F));
                  var1.draw(var44);
                  return;
               case "InteractionUse":
                  sixtm.Model.El var43 = var3.byId.get(var2.ref);
                  String var59 = var43 == null ? "" : var43.el.getAttribute("refersTo");
                  String var70 = var59.isEmpty() ? var14 : var3.label(var59);
                  java.awt.geom.Rectangle2D.Double var82 = new java.awt.geom.Rectangle2D.Double(var4, var6, var8, var10);
                  var1.setColor(Color.BLACK);
                  var1.setStroke(new BasicStroke(1.0F));
                  var1.draw(var82);
                  java.awt.geom.Path2D.Double var93 = new java.awt.geom.Path2D.Double();
                  var93.moveTo(var4, var6);
                  var93.lineTo(var4 + 30.0, var6);
                  var93.lineTo(var4 + 30.0, var6 + 10.0);
                  var93.lineTo(var4 + 24.0, var6 + 16.0);
                  var93.lineTo(var4, var6 + 16.0);
                  var93.closePath();
                  var1.setColor(Color.WHITE);
                  var1.fill(var93);
                  var1.setColor(Color.BLACK);
                  var1.draw(var93);
                  textL(var1, "ref", var4 + 6.0, var6 + 12.0, F_B);
                  textC(var1, var70, var12, var6 + var10 / 2.0 + 4.0, F_TXT);
                  this.hit(var2, new java.awt.geom.Rectangle2D.Double(var4, var6, var8, 16.0));
                  return;
               case "CombinedFragment":
                  sixtm.Model.El var42 = var3.byId.get(var2.ref);
                  String var58 = var42 != null && !var42.el.getAttribute("interactionOperator").isEmpty()
                     ? var42.el.getAttribute("interactionOperator")
                     : "seq";
                  var1.setColor(Color.BLACK);
                  var1.setStroke(new BasicStroke(1.0F));
                  var1.draw(new java.awt.geom.Rectangle2D.Double(var4, var6, var8, var10));
                  var1.setFont(F_B);
                  double var20 = (double)(var1.getFontMetrics().stringWidth(var58) + 18);
                  java.awt.geom.Path2D.Double var92 = new java.awt.geom.Path2D.Double();
                  var92.moveTo(var4, var6);
                  var92.lineTo(var4 + var20, var6);
                  var92.lineTo(var4 + var20, var6 + 10.0);
                  var92.lineTo(var4 + var20 - 6.0, var6 + 16.0);
                  var92.lineTo(var4, var6 + 16.0);
                  var92.closePath();
                  var1.setColor(Color.WHITE);
                  var1.fill(var92);
                  var1.setColor(Color.BLACK);
                  var1.draw(var92);
                  textL(var1, var58, var4 + 6.0, var6 + 12.0, F_B);
                  this.hit(var2, new java.awt.geom.Rectangle2D.Double(var4, var6, var20, 16.0));
                  return;
               case "InteractionOperand":
                  if (var2.parent != null && var2.y > var2.parent.y + 24.0) {
                     var1.setColor(LINE);
                     var1.setStroke(dash(1.0F));
                     var1.draw(new java.awt.geom.Line2D.Double(var4, var6, var4 + var8, var6));
                  }

                  if (var2.text != null) {
                     var1.setColor(Color.BLACK);
                     textL(var1, var2.text, var4 + 8.0, var6 + 14.0, F_TXT);
                  }

                  return;
               default:
                  if (!(var8 <= 0.0) && !(var10 <= 0.0)) {
                     java.awt.geom.Rectangle2D.Double var18 = new java.awt.geom.Rectangle2D.Double(var4, var6, var8, var10);
                     this.fillGrad(var1, var18, BLK1, BLK2, true);
                     this.outline(var1, var18, var2, BLK_S);
                     var1.setColor(Color.BLACK);
                     double var19 = var6 + 14.0;

                     for (String var22 : (Iterable<String>)(Iterable)(var15)) {
                        textC(var1, "«" + var22 + "»", var12, var19, F_ST);
                        var19 += 12.0;
                     }

                     for (String var91 : wrap(var1, var14, var8 - 10.0, F_TXT)) {
                        textC(var1, var91, var12, var19 + 2.0, F_TXT);
                        var19 += 13.0;
                     }

                     this.hit(var2, var18);
                  }
            }
         }
      }
   }

    static void rationaleIcon(Graphics2D graphics2D, double d, double d2) {
        graphics2D.setStroke(new BasicStroke(0.9f));
        graphics2D.setColor(Color.WHITE);
        graphics2D.fill(new Rectangle2D.Double(d, d2, 9.0, 11.0));
        graphics2D.setColor(Util.hex("#6b6b6b"));
        graphics2D.draw(new Rectangle2D.Double(d, d2, 9.0, 11.0));
        int n = 0;
        while (true) {
            if (n >= 3) {
                graphics2D.setFont(new Font(FONT, 1, 7));
                graphics2D.drawString("R", (float)(d + 6.0), (float)(d2 + 13.0));
                graphics2D.setStroke(new BasicStroke(1.0f));
                return;
            }
            graphics2D.draw(new Line2D.Double(d + 2.0, d2 + 3.0 + (double)n * 2.2, d + 7.0, d2 + 3.0 + (double)n * 2.2));
            ++n;
        }
    }

    static Shape note(double d, double d2, double d3, double d4) {
        Path2D.Double double_ = new Path2D.Double();
        ((Path2D)double_).moveTo(d, d2);
        ((Path2D)double_).lineTo(d + d3 - 12.0, d2);
        ((Path2D)double_).lineTo(d + d3, d2 + 12.0);
        ((Path2D)double_).lineTo(d + d3, d2 + d4);
        ((Path2D)double_).lineTo(d, d2 + d4);
        double_.closePath();
        return double_;
    }

    static Shape fold(double d, double d2, double d3) {
        Path2D.Double double_ = new Path2D.Double();
        ((Path2D)double_).moveTo(d + d3 - 12.0, d2);
        ((Path2D)double_).lineTo(d + d3 - 12.0, d2 + 12.0);
        ((Path2D)double_).lineTo(d + d3, d2 + 12.0);
        return double_;
    }

    static Path2D diamond(double d, double d2, double d3, double d4) {
        Path2D.Double double_ = new Path2D.Double();
        ((Path2D)double_).moveTo(d + d3 / 2.0, d2);
        ((Path2D)double_).lineTo(d + d3, d2 + d4 / 2.0);
        ((Path2D)double_).lineTo(d + d3 / 2.0, d2 + d4);
        ((Path2D)double_).lineTo(d, d2 + d4 / 2.0);
        double_.closePath();
        return double_;
    }

    static BasicStroke dash(float f) {
        return new BasicStroke(f, 0, 0, 10.0f, new float[]{6.0f, 4.0f}, 0.0f);
    }

    void drawLink(Graphics2D graphics2D, DiagramData.View view) {
        Color color;
        DiagramData.View view2;
        Object object;
        Object object2;
        Object object4;
        Object object5;
        Model model = this.app.model;
        Model.El el = view.ref == null ? null : model.byId.get(view.ref);
        String string = el == null ? "" : el.st();
        boolean bl = false;
        String string2 = null;
        String string3 = null;
        if (Set.of("Dependency", "Abstraction", "Usage", "Realization").contains(view.cls) || Set.of("Abstraction", "Dependency", "Usage", "Include", "Extend").contains(string)) {
            bl = true;
            string2 = "open";
        } else if (Set.of("Transition", "ControlFlow", "ObjectFlow").contains(view.cls)) {
            string2 = "open";
        } else if (view.cls.equals("SeqMessage") || view.cls.equals("SeqSelfMessage")) {
            Object object3 = object5 = el == null ? "" : el.el.getAttribute("messageSort");
            if (((String)object5).equals("reply")) {
                bl = true;
                string2 = "open";
            } else {
                string2 = ((String)object5).startsWith("asynch") ? "open" : "fill";
            }
        } else if (view.cls.equals("Generalization") || string.equals("Generalization")) {
            string2 = "tri";
        } else if (view.cls.equals("NoteAnchor") || view.cls.equals("Anchor")) {
            bl = true;
        }
        object5 = null;
        if (view.cls.equals("Association") && el != null && (object4 = model.relById.get(view.ref)) != null && ((Model.Rel)object4).ends != null) {
            for (String object32 : ((Model.Rel)object4).ends) {
                String string4;
                object2 = model.byId.get(object32);
                if (object2 == null || !(string4 = ((Model.El)object2).el.getAttribute("aggregation")).equals("composite") && !string4.equals("shared")) continue;
                object = ((Model.El)object2).el.getAttribute("type");
                view2 = this.dd.byVid.get(view.l1);
                DiagramData.View view3 = this.dd.byVid.get(view.l2);
                if (view3 != null && ((String)object).equals(view3.ref)) {
                    object5 = "first" + string4;
                    string3 = "open";
                    continue;
                }
                if (view2 == null || !((String)object).equals(view2.ref)) continue;
                object5 = "last" + string4;
                string2 = "open";
            }
        }
        if (object5 == null && view.cls.equals("Association") && el != null && (object4 = model.relById.get(view.ref)) != null && !((Model.Rel)object4).undirected) {
            String string5 = ((Model.Rel)object4).t();
            DiagramData.View view4 = this.dd.byVid.get(view.l1);
            object2 = this.dd.byVid.get(view.l2);
            if (object2 != null && Objects.equals(((DiagramData.View)object2).ref, string5) && (view4 == null || !Objects.equals(view4.ref, string5))) {
                string3 = "open";
            } else if (view4 != null && Objects.equals(view4.ref, string5)) {
                string2 = "open";
            }
        }
        object4 = new Path2D.Double();
        ((Path2D)object4).moveTo(view.pts[0][0], view.pts[0][1]);
        for (int i = 1; i < view.pts.length; ++i) {
            ((Path2D)object4).lineTo(view.pts[i][0], view.pts[i][1]);
        }
        Color color2 = color = rhapsody ? R_LINK : LINE;
        if (capella && (view.cls.equals("Dependency") || view.cls.equals("Abstraction") || view.cls.equals("NoteAnchor"))) {
            color = Util.hex("#6b6b6b");
        }
        if (rhapsody && view.cls.equals("SeqSelfMessage")) {
            string2 = "fill";
        } else if (rhapsody && view.cls.equals("SeqMessage") && "fill".equals(string2)) {
            string2 = "open";
        }
        Color color3 = this.strokeFor(view, color);
        float f = color3 == color || color3 == view.pen ? 1.0f : 2.4f;
        graphics2D.setColor(color3);
        graphics2D.setStroke(bl ? DiagramCanvas.dash(f) : new BasicStroke(f));
        graphics2D.draw((Shape)object4);
        graphics2D.setStroke(new BasicStroke(f));
        int n = view.pts.length;
        if (string2 != null && n >= 2) {
            DiagramCanvas.arrow(graphics2D, view.pts[1], view.pts[0], string2, color3);
        }
        if (view.cls.equals("NoteAnchor") && n >= 2) {
            boolean bl2;
            object = this.dd.byVid.get(view.l1);
            view2 = this.dd.byVid.get(view.l2);
            boolean bl3 = object != null && ((DiagramData.View)object).cls.equals("Note");
            boolean bl4 = bl2 = view2 != null && view2.cls.equals("Note");
            if (bl2 && object != null && !((DiagramData.View)object).cls.equals("Note") && !((DiagramData.View)object).cls.equals("Comment")) {
                DiagramCanvas.dot(graphics2D, view.pts[0], color3);
            }
            if (bl3 && view2 != null && !view2.cls.equals("Note") && !view2.cls.equals("Comment")) {
                DiagramCanvas.dot(graphics2D, view.pts[n - 1], color3);
            }
        }
        if (string3 != null && n >= 2) {
            DiagramCanvas.arrow(graphics2D, view.pts[n - 2], view.pts[n - 1], string3, color3);
        }
        if (object5 != null && n >= 2) {
            boolean bl5 = ((String)object5).endsWith("composite");
            if (((String)object5).startsWith("first")) {
                DiagramCanvas.diamond(graphics2D, view.pts[1], view.pts[0], color3, bl5);
            } else {
                DiagramCanvas.diamond(graphics2D, view.pts[n - 2], view.pts[n - 1], color3, bl5);
            }
        }
        if (view.ref == null) return;
        if (!model.byId.containsKey(view.ref)) return;
        this.hits.add(new Object[]{view, new BasicStroke(8.0f).createStrokedShape((Shape)object4)});
    }

    static void dot(Graphics2D graphics2D, double[] dArray, Color color) {
        graphics2D.setColor(color);
        graphics2D.fill(new Ellipse2D.Double(dArray[0] - 3.0, dArray[1] - 3.0, 6.0, 6.0));
    }

    static void arrow(Graphics2D graphics2D, double[] dArray, double[] dArray2, String string, Color color) {
        double d = Math.atan2(dArray2[1] - dArray[1], dArray2[0] - dArray[0]);
        double d2 = string.equals("tri") ? 14.0 : 10.0;
        double d3 = Math.toRadians(string.equals("tri") ? 28.0 : 26.0);
        double d4 = dArray2[0] - d2 * Math.cos(d - d3);
        double d5 = dArray2[1] - d2 * Math.sin(d - d3);
        double d6 = dArray2[0] - d2 * Math.cos(d + d3);
        double d7 = dArray2[1] - d2 * Math.sin(d + d3);
        Path2D.Double double_ = new Path2D.Double();
        if (string.equals("open")) {
            ((Path2D)double_).moveTo(d4, d5);
            ((Path2D)double_).lineTo(dArray2[0], dArray2[1]);
            ((Path2D)double_).lineTo(d6, d7);
            graphics2D.setColor(color);
            graphics2D.draw(double_);
            return;
        }
        ((Path2D)double_).moveTo(d4, d5);
        ((Path2D)double_).lineTo(dArray2[0], dArray2[1]);
        ((Path2D)double_).lineTo(d6, d7);
        double_.closePath();
        graphics2D.setColor(string.equals("fill") ? color : Color.WHITE);
        graphics2D.fill(double_);
        graphics2D.setColor(color);
        graphics2D.draw(double_);
    }

    static String liveText(Model model, DiagramData.View view) {
        String string = view.text == null ? "" : view.text;
        if (view.roleMult != null || view.roleName != null) {
            Model.El p = model.byId.get(view.roleMult != null ? view.roleMult : view.roleName);
            if (p == null) return string;
            if (view.roleName != null) return p.name;
            String m = ArchDraw.multiplicity(p.el).trim();
            return m.isEmpty() ? "" : m.substring(1, m.length() - 1);
        }
        if (view.parent == null) return string;
        if (!view.parent.isLink()) return string;
        if (view.parent.ref == null) {
            return string;
        }
        Model.El el = model.byId.get(view.parent.ref);
        if (el == null) {
            return string;
        }
        switch (el.st()) {
            case "Transition": {
                return model.transLabel(el);
            }
            case "Message": {
                String string2;
                String string3;
                Matcher matcher = Pattern.compile("^(\\d+(?:\\.\\d+)*\\s*:\\s*)").matcher(string);
                String string4 = string3 = string.contains("(") && !el.name.contains("(") ? string.substring(string.indexOf(40)) : "";
                if (matcher.find()) {
                    string2 = matcher.group(1);
                    return string2 + el.name + string3;
                }
                string2 = msgNumbers && view.parent.msgNo > 0 ? view.parent.msgNo + ": " : "";
                return string2 + el.name + string3;
            }
            case "Abstraction": 
            case "Dependency": 
            case "Usage": 
            case "Realization": {
                String string5;
                Model.Rel rel = model.relById.get(el.id);
                if (string.startsWith("\u00ab") && rel != null) {
                    Object object;
                    String string6 = Model.stereoTxt(rel.kind);
                    char c = Character.toLowerCase(string6.charAt(0));
                    String string7 = string6.substring(1);
                    if (el.name.isEmpty()) {
                        object = "";
                        return "\u00ab" + c + string7 + "\u00bb" + (String)object;
                    }
                    object = "\n" + el.name;
                    return "\u00ab" + c + string7 + "\u00bb" + (String)object;
                }
                if (el.name.isEmpty()) {
                    string5 = string;
                    return string5;
                }
                string5 = el.name;
                return string5;
            }
            case "Association": 
            case "Include": 
            case "Extend": {
                String string8;
                if (string.startsWith("\u00ab")) {
                    string8 = string;
                    return string8;
                }
                string8 = el.name;
                return string8;
            }
        }
        return string;
    }

   void drawText(Graphics2D var1, sixtm.DiagramData.View var2) {
      String var3 = liveText(this.app.model, var2);
      Font var4 = F_TXT;
      Color var5 = Color.BLACK;
      if (capella) {
         var4 = C_F;
      }

      if (rhapsody) {
         var4 = R_F;
         String var6 = var2.parent != null ? var2.parent.cls : "";
         if (var3.startsWith("«")) {
            var5 = R_ST;
         } else if (var6.equals("SeqMessage") || var6.equals("SeqSelfMessage")) {
            var5 = R_NAVY;
            if (!var3.isEmpty() && !var3.endsWith(")")) {
               var3 = var3 + "()";
            }
         } else if (var6.equals("Transition")) {
            var5 = R_NAVY;
         }
      }

      List var8 = wrap(var1, var3, Math.max(var2.w + 20.0, 40.0), var4);
      java.awt.Color own = var2.textColor != null ? var2.textColor : var2.parent != null && var2.parent.isLink() ? var2.parent.textColor : null;
      if (own != null && !isDefaultPen(own)) {
         var5 = own;
      }
      var1.setColor(var5);

      for (int var7 = 0; var7 < var8.size(); var7++) {
         textL(var1, (String)var8.get(var7), var2.x, var2.y + 10.0 + (double)(var7 * 12), var4);
      }
   }

    BufferedImage render(double d) {
        if (this.dd == null) {
            return null;
        }
        BufferedImage bufferedImage = new BufferedImage(1, 1, 1);
        Graphics2D graphics2D = bufferedImage.createGraphics();
        DiagramCanvas.hints(graphics2D);
        this.exporting = true;
        this.paintDiagram(graphics2D);
        graphics2D.dispose();
        this.dd.bounds();
        double d2 = 10.0;
        int n = (int)Math.ceil((this.dd.bw + 2.0 * d2) * d);
        int n2 = (int)Math.ceil((this.dd.bh + 2.0 * d2) * d);
        BufferedImage bufferedImage2 = new BufferedImage(n, n2, 1);
        Graphics2D graphics2D2 = bufferedImage2.createGraphics();
        DiagramCanvas.hints(graphics2D2);
        graphics2D2.setColor(Color.WHITE);
        graphics2D2.fillRect(0, 0, n, n2);
        graphics2D2.scale(d, d);
        graphics2D2.translate(-(this.dd.bx - d2), -(this.dd.by - d2));
        this.paintDiagram(graphics2D2);
        this.exporting = false;
        graphics2D2.dispose();
        this.repaint();
        return bufferedImage2;
    }


}
