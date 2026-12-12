package sixtm;

import java.awt.Component;
import java.awt.KeyboardFocusManager;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.InputMap;
import javax.swing.JOptionPane;
import javax.swing.JRootPane;
import javax.swing.JTree;
import javax.swing.KeyStroke;
import javax.swing.text.JTextComponent;
import org.w3c.dom.Element;

final class Shortcuts {
   private Shortcuts() {
   }

   static void install(final sixtm.App var0) {
      int var1 = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
      JRootPane var2 = var0.getRootPane();
      InputMap var3 = var2.getInputMap(2);
      ActionMap var4 = var2.getActionMap();
      bind(var3, var4, KeyStroke.getKeyStroke(83, var1), "save", true, var0, () -> {
         if (var0.project != null && var0.project.savable()) {
            var0.save();
         } else {
            var0.flash(var0.project == null ? "Aucun projet ouvert." : "Aucune modification à enregistrer.", false);
         }
      });
      bind(var3, var4, KeyStroke.getKeyStroke(79, var1), "open", true, var0, var0::openDialog);
      bind(var3, var4, KeyStroke.getKeyStroke(90, var1), "undo", false, var0, var0::undo);
      bind(var3, var4, KeyStroke.getKeyStroke(89, var1), "redo", false, var0, var0::redo);
      bind(var3, var4, KeyStroke.getKeyStroke(90, var1 | 64), "redo2", false, var0, var0::redo);
      bind(var3, var4, KeyStroke.getKeyStroke(70, var1), "find", true, var0, var0.tree::focusFilter);
      bind(var3, var4, KeyStroke.getKeyStroke(69, var1), "export", false, var0, var0::exportPng);
      bind(var3, var4, KeyStroke.getKeyStroke(48, var1), "fit", false, var0, var0.canvas::fit);
      bind(var3, var4, KeyStroke.getKeyStroke(96, var1), "fit2", false, var0, var0.canvas::fit);
      bind(var3, var4, KeyStroke.getKeyStroke('+'), "zin", false, var0, () -> var0.canvas.zoom(1.25));
      bind(var3, var4, KeyStroke.getKeyStroke(107, 0), "zin2", false, var0, () -> var0.canvas.zoom(1.25));
      bind(var3, var4, KeyStroke.getKeyStroke('-'), "zout", false, var0, () -> var0.canvas.zoom(0.8));
      bind(var3, var4, KeyStroke.getKeyStroke(109, 0), "zout2", false, var0, () -> var0.canvas.zoom(0.8));
      bind(var3, var4, KeyStroke.getKeyStroke(68, var1), "delModel", false, var0, () -> {
         if (var0.selRef != null) {
            deleteFromModel(var0, var0.selRef, true);
         } else {
            var0.flash("Sélectionne d'abord un élément.", true);
         }
      });
      bind(var3, var4, KeyStroke.getKeyStroke(127, 0), "del", false, var0, () -> delete(var0));
      bind(var3, var4, KeyStroke.getKeyStroke(67, var1), "copy", false, var0, () -> { if (canvasKeys(var0)) sixtm.EditorActions.copy(var0, false); });
      bind(var3, var4, KeyStroke.getKeyStroke(88, var1), "cut", false, var0, () -> { if (canvasKeys(var0)) sixtm.EditorActions.copy(var0, true); });
      bind(var3, var4, KeyStroke.getKeyStroke(86, var1), "paste", false, var0, () -> { if (canvasKeys(var0)) sixtm.EditorActions.paste(var0, false); });
      bind(var3, var4, KeyStroke.getKeyStroke(86, var1 | 64), "pasteNew", false, var0, () -> { if (canvasKeys(var0)) sixtm.EditorActions.paste(var0, true); });
      bind(var3, var4, KeyStroke.getKeyStroke(68, var1 | 64), "dup", false, var0, () -> { if (canvasKeys(var0)) sixtm.EditorActions.duplicate(var0); });
      bind(var3, var4, KeyStroke.getKeyStroke(65, var1), "selAll", false, var0, () -> { if (canvasKeys(var0)) sixtm.EditorActions.selectAll(var0); });
      bind(var3, var4, KeyStroke.getKeyStroke(76, var1), "layout", false, var0, () -> sixtm.EditorActions.autoLayout(var0));
      bind(var3, var4, KeyStroke.getKeyStroke(71, var1), "grid", false, var0, () -> sixtm.EditorActions.toggleGrid(var0));
      bind(var3, var4, KeyStroke.getKeyStroke(113, 0), "rename", false, var0, () -> rename(var0));
      bind(var3, var4, KeyStroke.getKeyStroke(27, 0), "esc", true, var0, () -> {
         if (var0.tool != null) {
            var0.setTool(null);
         } else {
            if (var0.propsVisible()) {
               var0.setPropsVisible(false);
            }
         }
      });

      for (final int[] var8 : new int[][]{{37, -1, 0}, {39, 1, 0}, {38, 0, -1}, {40, 0, 1}}) {
         for (final int var12 : new int[]{0, 64}) {
            final int var13 = var12 == 0 ? 5 : 20;
            KeyStroke var14 = KeyStroke.getKeyStroke(var8[0], var12);
            String var15 = "nudge" + var8[0] + "_" + var12;
            var3.put(var14, var15);
            var4.put(
               var15,
               new AbstractAction() {
                  @Override
                  public void actionPerformed(ActionEvent var1) {
                     if (!sixtm.Shortcuts.editingText()
                        && var0.editMode
                        && var0.selView != null
                        && var0.tabs.getSelectedIndex() == 0
                        && !var0.tree.tree.isFocusOwner()) {
                        double step = sixtm.DiagramCanvas.grid ? (var12 == 0 ? sixtm.DiagramCanvas.GRID : 5 * sixtm.DiagramCanvas.GRID) : var13;
                        if (var0.canvas.multi.size() > 1) {
                           sixtm.Model.Dia md = var0.curDia;
                           sixtm.DiagramData mdd = var0.curData;
                           java.util.List<String> keep = new java.util.ArrayList<>(var0.canvas.multi);
                           if (var0.applyDia(st -> sixtm.Edits4.moveMany(st, md, mdd, keep, var8[1] * step, var8[2] * step), keep.size() + " formes déplacées")) var0.canvas.setSelection(keep);
                           return;
                        }
                        sixtm.DiagramData.View var2 = var0.curData.byVid.get(var0.selView);
                        if (var2 != null && !var2.isLink() && var0.canvas.movable(var2)) {
                           sixtm.Model.Dia var3 = var0.curDia;
                           sixtm.DiagramData var4 = var0.curData;
                           var0.applyDia(
                              var5 -> sixtm.Edits.moveView(var5, var3, var4, var2, var8[1] * step, var8[2] * step),
                              "« " + var0.model.label(var2.ref) + " » déplacé"
                           );
                        }
                     } else {
                        sixtm.Shortcuts.passArrow(var8[0], var12);
                     }
                  }
               }
            );
         }
      }
   }

   /** Raccourcis du diagramme : seulement quand la zone des diagrammes a la main (pas l'arborescence ni une table). */
   static boolean canvasKeys(sixtm.App a) {
      if (a.tabs.getSelectedIndex() != 0 || a.tree.tree.isFocusOwner()) return false;
      if (a.curTable != null) return false;
      return true;
   }

   private static void passArrow(int var0, int var1) {
      if (KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner() instanceof JTree var3) {
         int var4 = var3.getLeadSelectionRow();
         if (var0 == 38 && var4 > 0) {
            var3.setSelectionRow(var4 - 1);
         } else if (var0 == 40 && var4 < var3.getRowCount() - 1) {
            var3.setSelectionRow(var4 + 1);
         } else if (var0 == 39 && var4 >= 0) {
            var3.expandRow(var4);
         } else if (var0 == 37 && var4 >= 0) {
            var3.collapseRow(var4);
         }
      }
   }

   static boolean editingText() {
      Component var0 = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
      return var0 instanceof JTextComponent && ((JTextComponent)var0).isEditable();
   }

   private static void bind(InputMap var0, ActionMap var1, KeyStroke var2, final String var3, final boolean var4, final sixtm.App var5, final Runnable var6) {
      var0.put(var2, var3);
      var1.put(var3, new AbstractAction() {
         @Override
         public void actionPerformed(ActionEvent var1) {
            if (var4 || !sixtm.Shortcuts.editingText()) {
               if (var5.project != null || var3.equals("open") || var3.equals("esc")) {
                  var6.run();
               }
            }
         }
      });
   }

   static void delete(sixtm.App var0) {
      if (var0.project != null && var0.project.isZip) {
         if (var0.editMode && var0.selView != null && var0.curData != null && var0.tabs.getSelectedIndex() == 0) {
            var0.removeSelectedView();
         } else if (var0.focusDia && !var0.editMode && var0.selRef != null && var0.tabs.getSelectedIndex() == 0) {
            var0.flash("Passe en « Modifier le diagramme » pour retirer une forme, ou Ctrl+D pour supprimer l'élément du modèle.", false);
         } else {
            if (var0.selRef != null) {
               deleteFromModel(var0, var0.selRef, true);
            }
         }
      }
   }

   static void rename(sixtm.App var0) {
      if (var0.focusDia && var0.tabs.getSelectedIndex() == 0 && var0.curData != null && var0.project != null && var0.project.isZip && var0.canvas.renameSelected()) {
         return;
      }
      if (var0.selRef != null && var0.project != null && var0.project.isZip && var0.model.byId.containsKey(var0.selRef)) {
         var0.editText(var0.selRef);
      }
   }

   static void deleteFromModel(sixtm.App var0, String var1, boolean var2) {
      sixtm.Model var3 = var0.model;
      sixtm.Model.El var4 = var3.byId.get(var1);
      if (var4 != null) {
         String var5 = var4.st();
         sixtm.Model.Req var6 = var3.reqById.get(var1);
         java.util.Collection<String> var7;
         if (var6 != null) {
            var7 = new ArrayList<String>();

            for (sixtm.Model.Rel var9 : var3.rels) {
               if (var9.from.contains(var1) || var9.to.contains(var1)) {
                  var7.add(var9.id);
                  if (var9.ends != null) {
                     var7.addAll(var9.ends);
                  }
               }
            }

            var7.add(var1);
         } else {
            if (!Set.of("Actor", "UseCase", "Class", "Association").contains(var5)
               && (!var3.relById.containsKey(var1) || !sixtm.Model.TRACE_KINDS.contains(var3.relById.get(var1).kind))
               && !Set.of("Abstraction", "Include", "Extend").contains(var5)) {
               var0.flash("Ce type d'élément se supprime dans Cameo.", true);
               return;
            }

            var7 = sixtm.Edits.cascadeFor(var3, var1);
         }

         if (var6 != null) {
            Iterator var13 = nestedTyped(var4).iterator();
            if (var13.hasNext()) {
               sixtm.Shortcuts.Element0 var18 = (sixtm.Shortcuts.Element0)var13.next();
               var0.flash("« " + var3.label(var1) + " » contient d'autres éléments : supprime-le dans Cameo.", true);
               return;
            }
         }

         LinkedHashSet var14 = new LinkedHashSet();

         for (String var10 : var7) {
            for (sixtm.Model.Dia var12 : var3.elemDiagrams.getOrDefault(var10, List.of())) {
               var14.add(var12.name);
            }
         }

         if (!var14.isEmpty()) {
            var0.flash(
               "« "
                  + var3.label(var1)
                  + " » est dessiné dans « "
                  + String.join(" », « ", var14)
                  + " ». Retire-le d'abord du diagramme (Suppr), puis supprime-le du modèle.",
               true
            );
         } else {
            if (var2) {
               int var16 = var7.size() - 1;
               int var19 = JOptionPane.showConfirmDialog(
                  var0,
                  "Supprimer « "
                     + var3.label(var1)
                     + " » du modèle"
                     + (
                        var16 > 0 && !var5.equals("Association") && var6 == null
                           ? " avec ses liens"
                           : (var6 != null && var16 > 0 ? " et ses " + var16 + " lien(s)" : "")
                     )
                     + " ?",
                  "Supprimer",
                  2,
                  2
               );
               if (var19 != 0) {
                  return;
               }
            }

            String var17 = var3.label(var1);
            var0.selRef = null;
            var0.apply(var1x -> sixtm.Edits.deleteIds(var1x, var7), var5 + " « " + var17 + " » supprimé");
         }
      }
   }

   private static List<sixtm.Shortcuts.Element0> nestedTyped(sixtm.Model.El var0) {
      ArrayList var1 = new ArrayList();
      if (!var0.type.equals("uml:Class")) {
         return var1;
      } else {
         for (Element var3 : sixtm.Model.children(var0.el)) {
            if (!var3.getAttribute("xmi:type").isEmpty() && !var3.getAttribute("xmi:id").isEmpty() && !var3.getTagName().equals("ownedComment")) {
               var1.add(new sixtm.Shortcuts.Element0(var3.getAttribute("xmi:id")));
            }
         }

         return var1;
      }
   }

   private static record Element0(String id) {
   }
}
