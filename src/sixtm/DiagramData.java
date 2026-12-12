package sixtm;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.InputSource;

final class DiagramData {
   static final Set<String> TEXT_CLASSES = Set.of("TextBox", "TextBoxWithIcon", "MessageSignature", "AssociationTextBox", "TextArea", "Label");
   static final Set<String> SKIP = Set.of("Role", "BooleanProperty", "ChoiceProperty", "ColorProperty", "FontProperty");
   static final Set<String> NOT_PLACE = Set.of("DiagramFrame", "LifeLineLine", "Activation", "InteractionOperand");
   final List<sixtm.DiagramData.View> shapes = new ArrayList<>();
   final List<sixtm.DiagramData.View> links = new ArrayList<>();
   final List<sixtm.DiagramData.View> texts = new ArrayList<>();
   final Map<String, sixtm.DiagramData.View> byVid = new LinkedHashMap<>();
   final Map<String, sixtm.DiagramData.View> views = new LinkedHashMap<>();
   double bx;
   double by;
   double bw;
   double bh;

   DiagramData(String var1) throws Exception {
      DocumentBuilderFactory var2 = DocumentBuilderFactory.newInstance();
      var2.setNamespaceAware(false);
      Document var3 = var2.newDocumentBuilder().parse(new InputSource(new StringReader(var1)));
      this.walk(var3.getDocumentElement(), 0, null);
      // numéros des messages (ordre vertical), comme Cameo quand « afficher les numéros » est actif
      List<sixtm.DiagramData.View> msgs = new ArrayList<>();
      for (sixtm.DiagramData.View lv : this.links) if ((lv.cls.equals("SeqMessage") || lv.cls.equals("SeqSelfMessage")) && lv.pts != null && lv.pts.length > 0) msgs.add(lv);
      msgs.sort((p1, p2) -> Double.compare(p1.pts[0][1], p2.pts[0][1]));
      for (int mi = 0; mi < msgs.size(); mi++) msgs.get(mi).msgNo = mi + 1;

      // multiplicités de rôle : placées contre le bout du trait le plus proche, comme Cameo les affiche
      for (sixtm.DiagramData.View tv : this.texts) {
         if (tv.roleMult == null || tv.parent == null || tv.parent.pts == null || tv.parent.pts.length < 2) continue;
         if (placed().contains(tv.vid)) continue; // déplacé à la main dans 6TM : on garde sa position
         double[][] pp = tv.parent.pts;
         int n = pp.length;
         tv.ox = tv.x; tv.oy = tv.y;
         double cx = tv.x + 4, cy = tv.y + 6;
         double d0 = Math.hypot(pp[0][0] - cx, pp[0][1] - cy), d1 = Math.hypot(pp[n - 1][0] - cx, pp[n - 1][1] - cy);
         double[] e = d0 <= d1 ? pp[0] : pp[n - 1], q = d0 <= d1 ? pp[1] : pp[n - 2];
         double dx = e[0] - q[0], dy = e[1] - q[1];
         double tw = 7 * (tv.text == null ? 1 : tv.text.length());
         if (Math.abs(dx) >= Math.abs(dy)) { tv.x = dx > 0 ? Math.max(q[0] + 3, e[0] - tw - 6) : Math.min(q[0] - tw - 3, e[0] + 6); tv.y = e[1] - 15; }
         else { tv.x = e[0] - tw - 5; tv.y = dy > 0 ? e[1] - 18 : e[1] + 4; }
      }

      for (sixtm.DiagramData.View var5 : this.shapes) {
         for (sixtm.DiagramData.View var7 : this.shapes) {
            if (var7.parent == var5) {
               var5.hasKids = true;
               break;
            }
         }
      }

      for (sixtm.DiagramData.View var10 : this.shapes) {
         if (var10.ref != null && var10.w >= 0.0 && !NOT_PLACE.contains(var10.cls) && !this.views.containsKey(var10.ref)) {
            this.views.put(var10.ref, var10);
         }
      }

      for (sixtm.DiagramData.View var11 : this.links) {
         for (sixtm.DiagramData.View var13 : this.byVid.values()) {
            if (var13.parent == var11) {
               var11.kids.add(var13);
            }
         }
      }

      this.bounds();
   }

   private static Element child(Element var0, String var1) {
      for (Node var2 = var0.getFirstChild(); var2 != null; var2 = var2.getNextSibling()) {
         if (var2 instanceof Element && ((Element)var2).getTagName().equals(var1)) {
            return (Element)var2;
         }
      }

      return null;
   }

   private static String ref(Element var0, String var1) {
      Element var2 = child(var0, var1);
      return var2 == null ? null : var2.getAttribute("xmi:idref");
   }

   private static java.util.Set<String> placedCache;

   /** Multiplicités déplacées à la main : leur position enregistrée est respectée (sinon 6TM les recale contre le bout du trait). */
   static synchronized java.util.Set<String> placed() {
      if (placedCache == null) {
         placedCache = new java.util.LinkedHashSet<>();
         try {
            String s = java.util.prefs.Preferences.userNodeForPackage(App.class).get("placedLabels", "");
            for (String x : s.split(" ")) if (!x.isEmpty()) placedCache.add(x);
         } catch (Exception e) {
         }
      }
      return placedCache;
   }

   static synchronized void markPlaced(String vid) {
      java.util.Set<String> s = placed();
      s.remove(vid);
      s.add(vid);
      while (s.size() > 3000) s.remove(s.iterator().next());
      String v = String.join(" ", s);
      try {
         if (v.length() > 7000) v = v.substring(v.length() - 7000);
         java.util.prefs.Preferences.userNodeForPackage(App.class).put("placedLabels", v.substring(v.indexOf(' ') >= 0 && v.length() == 7000 ? v.indexOf(' ') + 1 : 0));
      } catch (Exception e) {
      }
   }

   /** Bouts d'association (Role) : vue -> {propriété, x, y}. Cameo y affiche la multiplicité. */
   final java.util.Map<String, Object[]> roles = new java.util.HashMap<>();

   private void walk(Element var1, int var2, sixtm.DiagramData.View var3) {
      for (Node var4 = var1.getFirstChild(); var4 != null; var4 = var4.getNextSibling()) {
         if (var4 instanceof Element) {
            Element var5 = (Element)var4;
            if (var5.getTagName().equals("mdElement") && "Role".equals(var5.getAttribute("elementClass"))) {
               Element rg = child(var5, "geometry");
               double rx = 0, ry = 0;
               if (rg != null) {
                  String[] gp = rg.getTextContent().trim().split(",");
                  try { rx = Double.parseDouble(gp[0].trim()) + 5; ry = Double.parseDouble(gp[1].trim()) + 5; } catch (Exception ex) { }
               }
               String prop = ref(var5, "elementID");
               this.roles.put(var5.getAttribute("xmi:id"), new Object[]{prop, rx, ry});
               // étiquettes du bout d'association (multiplicité, nom de rôle) placées par Cameo
               Element ov = child(var5, "mdOwnedViews");
               if (ov != null && var3 != null) {
                  this.walk(ov, var2 + 1, var3);
                  sixtm.DiagramData.View mv = this.byVid.get(ref(var5, "roleMultiplicityID"));
                  if (mv != null) mv.roleMult = prop;
                  sixtm.DiagramData.View nv = this.byVid.get(ref(var5, "roleNameID"));
                  if (nv != null) {
                     nv.roleName = prop;
                     // nom de rôle : affiché seulement si SHOW_ROLE_NAME vaut « true » sur ce bout
                     boolean show = false;
                     Element rp = child(var5, "properties");
                     if (rp != null) {
                        for (Node pn = rp.getFirstChild(); pn != null; pn = pn.getNextSibling()) {
                           if (!(pn instanceof Element) || child((Element)pn, "propertyID") == null) continue;
                           if (!"SHOW_ROLE_NAME".equals(child((Element)pn, "propertyID").getTextContent().trim())) continue;
                           Element val = child((Element)pn, "value");
                           show = val != null && "true".equals(val.getAttribute("xmi:value"));
                        }
                     }
                     if (!show) this.texts.remove(nv);
                  }
               }
               continue;
            }
            if (var5.getTagName().equals("mdElement")) {
               String var6 = var5.getAttribute("elementClass");
               if (!SKIP.contains(var6)) {
                  sixtm.DiagramData.View var7 = new sixtm.DiagramData.View();
                  var7.cls = var6;
                  var7.vid = var5.getAttribute("xmi:id");
                  var7.ref = ref(var5, "elementID");
                  var7.l1 = ref(var5, "linkFirstEndID");
                  var7.l2 = ref(var5, "linkSecondEndID");
                  var7.r1 = ref(var5, "associationFirstEndID");
                  var7.r2 = ref(var5, "associationSecondEndID");
                  Element var8 = child(var5, "text");
                  var7.text = var8 == null ? null : var8.getTextContent();
                  var7.depth = var2;
                  var7.parent = var3;
                  var7.hasRegions = child(var5, "regions") != null;
                  Element props = child(var5, "properties");
                  if (props != null) {
                     for (Node pn = props.getFirstChild(); pn != null; pn = pn.getNextSibling()) {
                        if (!(pn instanceof Element) || !"ColorProperty".equals(((Element)pn).getAttribute("elementClass"))) continue;
                        String pid = child((Element)pn, "propertyID") == null ? "" : child((Element)pn, "propertyID").getTextContent().trim();
                        Element val = child((Element)pn, "value");
                        if (val == null || val.getAttribute("xmi:value").isEmpty()) continue;
                        try {
                           java.awt.Color c = new java.awt.Color(Integer.parseInt(val.getAttribute("xmi:value").trim()), false);
                           if (pid.equals("PEN_COLOR")) var7.pen = c;
                           else if (pid.equals("TEXT_COLOR")) var7.textColor = c;
                        } catch (NumberFormatException e) {
                        }
                     }
                  }
                  this.byVid.put(var7.vid, var7);
                  Element var9 = child(var5, "geometry");
                  if (var9 != null) {
                     String var10 = var9.getTextContent().trim();
                     if (var10.contains(";")) {
                        ArrayList<double[]> var11 = new ArrayList();

                        for (String var15 : var10.split(";")) {
                           var15 = var15.trim();
                           if (!var15.isEmpty()) {
                              String[] var16 = var15.split(",");
                              var11.add(new double[]{Double.parseDouble(var16[0].trim()), Double.parseDouble(var16[1].trim())});
                           }
                        }

                        var7.pts = var11.toArray(new double[0][]);
                        this.links.add(var7);
                     } else {
                        String[] var18 = var10.split(",");
                        if (var18.length >= 4) {
                           var7.x = Double.parseDouble(var18[0].trim());
                           var7.y = Double.parseDouble(var18[1].trim());
                           var7.w = Double.parseDouble(var18[2].trim());
                           var7.h = Double.parseDouble(var18[3].trim());
                           if (TEXT_CLASSES.contains(var6)) {
                              if (var7.text != null) {
                                 this.texts.add(var7);
                              }
                           } else {
                              this.shapes.add(var7);
                           }
                        }
                     }
                  }

                  for (Node var17 = var5.getFirstChild(); var17 != null; var17 = var17.getNextSibling()) {
                     if (var17 instanceof Element) {
                        String var19 = ((Element)var17).getTagName();
                        if (var19.equals("mdOwnedViews") || var19.equals("parts") || var19.equals("regions") || var19.equals("operands")) {
                           this.walk((Element)var17, var2 + 1, var7);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   void bounds() {
      double var1 = 1.0E9;
      double var3 = 1.0E9;
      double var5 = -1.0E9;
      double var7 = -1.0E9;

      for (sixtm.DiagramData.View var10 : this.shapes) {
         if (!var10.cls.equals("LifeLineLine") || !(var10.h > 4000.0)) {
            var1 = Math.min(var1, var10.x);
            var3 = Math.min(var3, var10.y);
            var5 = Math.max(var5, var10.x + var10.w);
            var7 = Math.max(var7, var10.bottom());
         }
      }

      for (sixtm.DiagramData.View var17 : this.links) {
         for (double[] var14 : var17.pts) {
            var1 = Math.min(var1, var14[0]);
            var3 = Math.min(var3, var14[1]);
            var5 = Math.max(var5, var14[0]);
            var7 = Math.max(var7, var14[1]);
         }
      }

      for (sixtm.DiagramData.View var18 : this.texts) {
         var1 = Math.min(var1, var18.x);
         var3 = Math.min(var3, var18.y);
         var5 = Math.max(var5, var18.x + var18.w);
         var7 = Math.max(var7, var18.y + var18.h);
      }

      if (var1 > var5) {
         var1 = 0.0;
         var3 = 0.0;
         var5 = 400.0;
         var7 = 300.0;
      }

      this.bx = var1 - 20.0;
      this.by = var3 - 20.0;
      this.bw = var5 - var1 + 40.0;
      this.bh = var7 - var3 + 40.0;
   }

   static final class View {
      String cls;
      String vid;
      String ref;
      String l1;
      String l2;
      String r1;
      String r2;
      String text;
      sixtm.DiagramData.View parent;
      int depth;
      boolean hasRegions;
      java.awt.Color pen, textColor;
      int msgNo;
      String roleMult, roleName;
      double ox = Double.NaN, oy = Double.NaN;
      boolean hasKids;
      double x;
      double y;
      double w = -1.0;
      double h = -1.0;
      double[][] pts;
      double drawnH = -1.0;
      final List<sixtm.DiagramData.View> kids = new ArrayList<>();

      boolean isLink() {
         return this.pts != null;
      }

      boolean isShape() {
         return this.pts == null && this.w >= 0.0;
      }

      double bottom() {
         return this.y + Math.max(this.h, this.drawnH);
      }
   }
}
