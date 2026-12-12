package sixtm;

import java.awt.Point;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.prefs.Preferences;
import javax.swing.JOptionPane;

/** Actions d'édition des diagrammes : presse-papiers, alignement, rangement, éléments liés, tables. */
final class EditorActions {
    private EditorActions() {}

    static Edits4.Clip clip;
    static int pasteRun;

    static String key(App a) { return a.project == null ? "" : a.project.fileName + "#" + System.identityHashCode(a.project); }

    static boolean onCanvas(App a) {
        return a.project != null && a.curDia != null && a.curData != null && a.curMatrix == null && a.curTable == null && a.tabs.getSelectedIndex() == 0;
    }

    static boolean editable(App a) {
        if (!onCanvas(a)) return false;
        if (!a.diaEditable()) { a.flash("Ce diagramme ne peut pas être modifié ici.", true); return false; }
        if (!a.editMode) a.setEditMode(true);
        return true;
    }

    // ------------------------------------------------------------------ presse-papiers

    static void copy(App a, boolean cut) {
        if (!onCanvas(a)) { a.flash("Ouvre un diagramme et sélectionne des formes à copier.", true); return; }
        List<String> sel = a.canvas.selection();
        if (sel.isEmpty()) { a.flash("Sélectionne d'abord une ou plusieurs formes (Ctrl+clic ou cadre de sélection).", true); return; }
        Edits4.Clip c;
        try {
            c = Edits4.copy(a.project.state, a.model, a.curDia, a.curData, sel, key(a));
        } catch (Edits.EditError e) {
            a.flash(e.getMessage(), true);
            return;
        }
        if (c.items.isEmpty()) { a.flash("Rien à copier : seules les formes liées à un élément du modèle se copient.", true); return; }
        clip = c;
        pasteRun = 0;
        if (cut) {
            if (!editable(a)) return;
            Model.Dia d = a.curDia;
            List<String> vids = new ArrayList<>(sel);
            if (a.applyDia(st -> Edits4.removeMany(st, a.model, d, vids), c.items.size() + " forme(s) coupée(s) de « " + d.name + " »")) {
                a.canvas.clearSelection();
                a.flash(c.items.size() + " forme(s) coupée(s). Ctrl+V pour les afficher sur un autre diagramme.", false);
            }
            return;
        }
        a.flash(c.items.size() + " forme(s) copiée(s). Ctrl+V : coller ici ou sur un autre diagramme · Ctrl+Maj+V : coller comme nouveaux éléments.", false);
    }

    static void paste(App a, boolean asNew) {
        if (clip == null || clip.items.isEmpty()) { a.flash("Le presse-papiers est vide : copie d'abord des formes (Ctrl+C).", true); return; }
        if (!clip.project.equals(key(a))) { a.flash("Ces formes viennent d'un autre projet : on ne peut les coller qu'à l'intérieur du même projet.", true); return; }
        if (!onCanvas(a)) { a.flash("Ouvre le diagramme où coller.", true); return; }
        if (!Edits4.copyable(a.curDia)) { a.flash("Coller marche sur les diagrammes de blocs, d'exigences, de cas d'utilisation et de paquetages.", true); return; }
        if (!editable(a)) return;
        Model.Dia d = a.curDia;
        DiagramData dd = a.curData;
        double dx, dy;
        Point mp = a.canvas.getMousePosition();
        if (mp != null) {
            Point2D p = a.canvas.toModel(mp);
            dx = Math.round(p.getX() - clip.minX);
            dy = Math.round(p.getY() - clip.minY);
        } else if (d.id.equals(clip.diaId)) {
            pasteRun++;
            dx = dy = 30 * pasteRun;
        } else {
            dx = dy = 0;
        }
        if (DiagramCanvas.grid) {
            dx = Math.round((clip.minX + dx) / DiagramCanvas.GRID) * DiagramCanvas.GRID - clip.minX;
            dy = Math.round((clip.minY + dy) / DiagramCanvas.GRID) * DiagramCanvas.GRID - clip.minY;
        }
        List<String> out = new ArrayList<>();
        int[] stats = new int[2];
        final double fx = dx, fy = dy;
        Edits4.Clip c = clip;
        if (a.applyDia(st -> Edits4.paste(st, a.model, d, dd, c, fx, fy, asNew, out, stats), "Collé sur « " + d.name + " »")) {
            a.canvas.setSelection(out);
            String msg = stats[0] > 0 && stats[1] > 0 ? stats[0] + " élément(s) affiché(s) et " + stats[1] + " copie(s) créée(s)"
                : stats[1] > 0 ? stats[1] + " copie(s) créée(s) dans le modèle (« … (copie) »)" : stats[0] + " élément(s) affiché(s) sur « " + d.name + " »";
            a.flash(msg + ". Ctrl+Z pour annuler.", false);
        }
    }

    static void duplicate(App a) {
        if (!onCanvas(a)) return;
        List<String> sel = a.canvas.selection();
        if (sel.isEmpty()) { a.flash("Sélectionne d'abord la ou les formes à dupliquer.", true); return; }
        if (!Edits4.copyable(a.curDia)) { a.flash("Dupliquer marche sur les diagrammes de blocs, d'exigences, de cas d'utilisation et de paquetages.", true); return; }
        if (!editable(a)) return;
        Model.Dia d = a.curDia;
        DiagramData dd = a.curData;
        Edits4.Clip c;
        try {
            c = Edits4.copy(a.project.state, a.model, d, dd, sel, key(a));
        } catch (Edits.EditError e) {
            a.flash(e.getMessage(), true);
            return;
        }
        if (c.items.isEmpty()) { a.flash("Rien à dupliquer.", true); return; }
        List<String> out = new ArrayList<>();
        int[] stats = new int[2];
        if (a.applyDia(st -> Edits4.paste(st, a.model, d, dd, c, 30, 30, true, out, stats), c.items.size() + " élément(s) dupliqué(s)")) {
            a.canvas.setSelection(out);
            if (out.size() == 1) {
                DiagramData.View v = a.curData == null ? null : a.curData.byVid.get(out.get(0));
                if (v != null) javax.swing.SwingUtilities.invokeLater(() -> a.canvas.startInplace(v));
            }
        }
    }

    static void selectAll(App a) {
        if (!onCanvas(a)) return;
        if (!a.editMode) {
            if (!a.layoutEditable()) return;
            a.setEditMode(true);
        }
        List<String> all = new ArrayList<>();
        for (DiagramData.View v : a.curData.shapes) if (Edits4.topLevel(v, a.model)) all.add(v.vid);
        a.canvas.setSelection(all);
        a.flash(all.size() + " forme(s) sélectionnée(s).", false);
    }

    // ------------------------------------------------------------------ disposition

    static void align(App a, String mode) {
        if (!onCanvas(a) || !a.layoutEditable()) return;
        if (!a.editMode) a.setEditMode(true);
        List<String> sel = a.canvas.selection();
        int need = mode.startsWith("dist") ? 3 : mode.equals("grid") ? 1 : 2;
        if (Edits4.topsOf(a.curData, sel).size() < need) {
            a.flash(need == 3 ? "Sélectionne au moins trois formes (Ctrl+clic ou cadre) pour les répartir." : need == 2 ? "Sélectionne au moins deux formes (Ctrl+clic ou cadre) pour les aligner." : "Sélectionne d'abord des formes.", true);
            return;
        }
        Map<String, double[]> boxes = Edits4.align(a.curData, sel, mode, DiagramCanvas.GRID);
        String label = mode;
        for (String[] x : Edits4.ALIGN) if (x[0].equals(mode)) label = x[1];
        Model.Dia d = a.curDia;
        DiagramData dd = a.curData;
        List<String> keep = new ArrayList<>(sel);
        if (a.applyDia(st -> Edits4.setBoxes(st, d, dd, boxes, false), label + " (" + boxes.size() + " formes)")) a.canvas.setSelection(keep);
    }

    static void autoLayout(App a) {
        if (!onCanvas(a) || !a.layoutEditable()) { a.flash("Ouvre d'abord un diagramme.", true); return; }
        if (!Edits4.layoutable(a.curDia)) { a.flash("Le rangement automatique marche sur les diagrammes de blocs, d'exigences, de cas d'utilisation, de paquetages et de blocs internes.", true); return; }
        Map<String, double[]> boxes = Edits4.layout(a.model, a.curDia, a.curData);
        if (boxes.isEmpty()) { a.flash("Rien à ranger.", false); return; }
        if (!a.editMode) a.setEditMode(true);
        Model.Dia d = a.curDia;
        DiagramData dd = a.curData;
        boolean route = !d.kind.contains("Use Case");
        if (a.applyDia(st -> Edits4.setBoxes(st, d, dd, boxes, route), "Diagramme « " + d.name + " » rangé automatiquement")) {
            a.canvas.fit();
            a.flash("Diagramme rangé" + (route ? ", traits à angles droits" : "") + ". Ctrl+Z pour revenir à l'ancienne disposition.", false);
        }
    }

    static void routeAll(App a) {
        if (!onCanvas(a) || !a.layoutEditable()) return;
        if (!a.editMode) a.setEditMode(true);
        Model.Dia d = a.curDia;
        DiagramData dd = a.curData;
        List<String> sel = a.canvas.selection();
        boolean onlySel = sel.size() > 1;
        int[] n = {0};
        a.applyDia(st -> {
            for (DiagramData.View l : dd.links) {
                if (l.cls.startsWith("Seq")) continue;
                DiagramData.View e1 = dd.byVid.get(l.l1), e2 = dd.byVid.get(l.l2);
                if (e1 == null || e2 == null || e1.w <= 0 || e2.w <= 0 || l.l1.equals(l.l2)) continue;
                if (onlySel && !(sel.contains(l.vid) || inSel(dd, sel, e1) || inSel(dd, sel, e2))) continue;
                int[][] pts = Edits4.ortho(e1, e2);
                double[][] dp = new double[pts.length][];
                for (int i = 0; i < pts.length; i++) dp[i] = new double[]{pts[i][0], pts[i][1]};
                st = Edits2.setLinkPoints(st, d, l, dp);
                n[0]++;
            }
            if (n[0] == 0) throw new Edits.EditError("Aucun trait à redresser.");
            return st;
        }, "Traits à angles droits sur « " + d.name + " »");
    }

    static boolean inSel(DiagramData dd, List<String> sel, DiagramData.View v) {
        for (DiagramData.View p = v; p != null; p = p.parent) if (sel.contains(p.vid)) return true;
        return false;
    }

    static void toggleGrid(App a) {
        DiagramCanvas.grid = !DiagramCanvas.grid;
        Preferences.userNodeForPackage(App.class).putBoolean("grid", DiagramCanvas.grid);
        if (a.gridItem != null) a.gridItem.setSelected(DiagramCanvas.grid);
        a.canvas.repaint();
        a.flash(DiagramCanvas.grid ? "Grille magnétique activée : les formes se calent tous les " + DiagramCanvas.GRID + " points (Alt pour s'en affranchir)." : "Grille magnétique désactivée.", false);
    }

    // ------------------------------------------------------------------ éléments liés

    static void showRelated(App a, String ref, String group) {
        if (!onCanvas(a)) return;
        if (!Edits4.copyable(a.curDia)) { a.flash("Disponible sur les diagrammes de blocs, d'exigences, de cas d'utilisation et de paquetages.", true); return; }
        List<Edits4.Related> rel = new ArrayList<>();
        for (Edits4.Related r : Edits4.related(a.model, a.curData, ref)) if (group == null || r.group.equals(group)) rel.add(r);
        if (rel.isEmpty()) {
            int miss = Edits.missingRels(a.model, a.curData.views, Edits.drawnRels(a.curData), ref).size();
            a.flash(miss > 0 ? "Les éléments liés sont déjà sur le diagramme : clic droit → « Liens non tracés » pour tracer les " + miss + " lien(s) manquant(s)." : "Aucun autre élément lié à « " + a.model.label(ref) + " ».", false);
            return;
        }
        if (!editable(a)) return;
        Model.Dia d = a.curDia;
        DiagramData dd = a.curData;
        if (a.applyDia(st -> Edits4.showRelated(st, a.model, d, dd, ref, rel), rel.size() + " élément(s) lié(s) à « " + a.model.label(ref) + " » affiché(s)")) {
            List<String> sel = new ArrayList<>();
            for (Edits4.Related r : rel) { DiagramData.View v = a.curData.views.get(r.id); if (v != null) sel.add(v.vid); }
            DiagramData.View me = a.curData.views.get(ref);
            if (me != null) sel.add(0, me.vid);
            a.canvas.setSelection(sel);
        }
    }

    static Map<String, Integer> relatedGroups(App a, String ref) {
        Map<String, Integer> g = new LinkedHashMap<>();
        if (a.curData == null) return g;
        for (Edits4.Related r : Edits4.related(a.model, a.curData, ref)) g.merge(r.group, 1, Integer::sum);
        return g;
    }

    // ------------------------------------------------------------------ tables

    static void newReqTable(App a) {
        if (a.project == null || !a.project.isZip) { a.flash("Ouvre d'abord un projet Cameo (.mdzip).", true); return; }
        Model m = a.model;
        String sel = a.selRef;
        String pkg = null;
        if (sel != null && m.byId.containsKey(sel)) {
            Model.El e = m.byId.get(sel);
            pkg = e.type.equals("uml:Package") || e.type.equals("uml:Model") ? sel : m.ownerPackageId(sel);
        }
        if (pkg == null) {
            // à défaut : le paquet qui contient le plus d'exigences
            Map<String, Integer> count = new LinkedHashMap<>();
            for (Model.Req r : m.reqs) { String o = m.ownerPackageId(r.id); if (o != null) count.merge(o, 1, Integer::sum); }
            int best = -1;
            for (Map.Entry<String, Integer> e : count.entrySet()) if (e.getValue() > best) { best = e.getValue(); pkg = e.getKey(); }
        }
        if (pkg == null) { a.flash("Sélectionne dans l'arborescence le paquet qui contient les exigences.", true); return; }
        String name = JOptionPane.showInputDialog(a, "Nom de la table (portée : « " + m.label(pkg) + " » et ses sous-paquets) :", "Table des exigences");
        if (name == null || name.trim().isEmpty()) return;
        String p = pkg, n = name.trim();
        if (a.apply(t -> Edits4.createReqTable(t, p, p, n), "Table « " + n + " » créée")) {
            Model.Dia d = a.model.dia(Edits.lastNew);
            if (d != null) a.showTable(d);
        }
    }
}
